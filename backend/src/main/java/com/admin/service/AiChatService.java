package com.admin.service;

import com.admin.entity.AiConversation;
import com.admin.entity.AiMessage;
import com.admin.mapper.AiConversationMapper;
import com.admin.mapper.AiMessageMapper;
import com.admin.mapper.KbChunkMapper;
import com.admin.mapper.KbDocumentMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.StreamingResponseHandler;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.chat.StreamingChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingSearchResult;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.filter.MetadataFilterBuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import jakarta.annotation.PostConstruct;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiChatService {

    private final ChatLanguageModel chatModel;
    private final StreamingChatLanguageModel streamingChatModel;
    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> embeddingStore;
    private final AiConversationMapper conversationMapper;
    private final AiMessageMapper messageMapper;
    private final KbDocumentMapper documentMapper;
    private final KbChunkMapper chunkMapper;
    private final com.admin.mapper.AiPromptConfigMapper promptConfigMapper;
    private final com.admin.mapper.AiModelConfigMapper modelConfigMapper;
    private final SensitiveWordService sensitiveWordService;
    private final AiCallLogService aiCallLogService;

    private final Cache<String, String> hotQuestionCache = Caffeine.newBuilder()
            .maximumSize(500)
            .expireAfterWrite(30, TimeUnit.MINUTES)
            .build();

    private StreamingChatLanguageModel buildStreamingModel(com.admin.entity.AiModelConfig mc) {
        return dev.langchain4j.model.openai.OpenAiStreamingChatModel.builder()
                .baseUrl(mc.getBaseUrl()).apiKey(mc.getApiKey()).modelName(mc.getModelId())
                .temperature(mc.getTemperature()).build();
    }

    private com.admin.entity.AiModelConfig resolveModel(String modelKey) {
        if (modelKey != null && !modelKey.isEmpty()) {
            var mc = modelConfigMapper.findByKey(modelKey);
            if (mc != null && mc.getEnabled()) return mc;
        }
        return modelConfigMapper.findDefault();
    }

    @PostConstruct
    public void indexAllChunksAsync() {
        new Thread(() -> {
            try {
                log.info("开始异步构建知识库向量索引...");
                indexAllChunks();
            } catch (Exception e) {
                log.error("异步构建向量索引失败: {}", e.getMessage());
            }
        }, "kb-index-thread").start();
    }

    public void indexAllChunks() {
        var docs = documentMapper.findAllEnabled();
        int total = 0;
        int failed = 0;
        for (var doc : docs) {
            var chunks = chunkMapper.findByDocumentId(doc.getId());
            for (var chunk : chunks) {
                try {
                    dev.langchain4j.data.document.Metadata metadata = new dev.langchain4j.data.document.Metadata();
                    metadata.put("documentId", doc.getId().toString());
                    metadata.put("documentName", doc.getDocumentName());
                    TextSegment segment = TextSegment.from(chunk.getChunkText(), metadata);
                    Embedding embedding = embeddingModel.embed(segment).content();
                    embeddingStore.add(embedding, segment);
                    total++;
                } catch (Exception e) {
                    failed++;
                    log.warn("切片向量化失败 [doc={}, chunk={}]: {}", doc.getDocumentName(), chunk.getChunkIndex(), e.getMessage());
                }
            }
        }
        log.info("知识库向量索引完成: 成功={}, 失败={}", total, failed);
    }

    public void reindexDocument(Long documentId) {
        var doc = documentMapper.findById(documentId);
        if (doc == null || !Boolean.TRUE.equals(doc.getEnabled())) return;
        var chunks = chunkMapper.findByDocumentId(documentId);
        for (var chunk : chunks) {
            dev.langchain4j.data.document.Metadata metadata = new dev.langchain4j.data.document.Metadata();
            metadata.put("documentId", doc.getId().toString());
            metadata.put("documentName", doc.getDocumentName());
            TextSegment segment = TextSegment.from(chunk.getChunkText(), metadata);
            Embedding embedding = embeddingModel.embed(segment).content();
            embeddingStore.add(embedding, segment);
        }
        log.info("重新索引文档 {} ({} 个切片)", documentId, chunks.size());
    }

    public String chat(Long conversationId, String userQuestion) {
        String traceId = aiCallLogService.newTraceId();
        AiConversation conversation = conversationMapper.findById(conversationId);
        if (conversation == null) {
            throw new RuntimeException("会话不存在");
        }

        String filteredQ = sensitiveWordService.filter(userQuestion);

        String cached = hotQuestionCache.getIfPresent(filteredQ);
        if (cached != null) {
            log.info("[traceId={}] 命中热门问题缓存", traceId);
            AiMessage userMsg = new AiMessage();
            userMsg.setConversationId(conversationId);
            userMsg.setRole("USER");
            userMsg.setContent(filteredQ);
            messageMapper.insert(userMsg);
            AiMessage aiMsg = new AiMessage();
            aiMsg.setConversationId(conversationId);
            aiMsg.setRole("ASSISTANT");
            aiMsg.setContent(cached);
            aiMsg.setResponseMs(0);
            messageMapper.insert(aiMsg);
            return cached;
        }

        AiMessage userMsg = new AiMessage();
        userMsg.setConversationId(conversationId);
        userMsg.setRole("USER");
        userMsg.setContent(filteredQ);
        messageMapper.insert(userMsg);

        RetrievalResult rr = retrieveContext(filteredQ, traceId, conversationId);

        if (isKnowledgeMiss(rr)) {
            String aiAnswer = buildKnowledgeMissAnswer(filteredQ);
            hotQuestionCache.put(filteredQ, aiAnswer);

            AiMessage aiMsg = new AiMessage();
            aiMsg.setConversationId(conversationId);
            aiMsg.setRole("ASSISTANT");
            aiMsg.setContent(aiAnswer);
            aiMsg.setRetrievalScore(rr.topScore());
            aiMsg.setRetrievalHitCount(rr.hitCount());
            messageMapper.insert(aiMsg);
            return aiAnswer;
        }

        List<AiMessage> history = messageMapper.findByConversationId(conversationId);
        String historyText = history.stream()
                .limit(10)
                .map(m -> m.getRole() + ": " + m.getContent())
                .collect(Collectors.joining("\n"));

        String prompt = buildPrompt(filteredQ, rr.context(), historyText);

        String aiAnswer;
        long llmStart = System.currentTimeMillis();
        try {
            aiAnswer = chatModel.generate(prompt);
            int llmMs = (int)(System.currentTimeMillis() - llmStart);
            aiCallLogService.logStep(traceId, conversationId, "LLM_CALL", prompt.length(), aiAnswer.length(), llmMs, true, null);
        } catch (Exception e) {
            int llmMs = (int)(System.currentTimeMillis() - llmStart);
            aiCallLogService.logStep(traceId, conversationId, "LLM_CALL", prompt.length(), 0, llmMs, false, e.getMessage());
            log.error("调用 AI 模型失败", e);
            aiAnswer = "AI 模型调用失败：" + e.getMessage() + "。请检查 API Key 和网络配置。";
        }

        aiAnswer = sensitiveWordService.filter(aiAnswer);
        hotQuestionCache.put(filteredQ, aiAnswer);

        AiMessage aiMsg = new AiMessage();
        aiMsg.setConversationId(conversationId);
        aiMsg.setRole("ASSISTANT");
        aiMsg.setContent(aiAnswer);
        aiMsg.setReferenceContent(rr.context().isEmpty() ? null : rr.context());
        aiMsg.setRetrievalScore(rr.topScore());
        aiMsg.setRetrievalHitCount(rr.hitCount());
        messageMapper.insert(aiMsg);

        return aiAnswer;
    }

    public SseEmitter chatStream(Long conversationId, String userQuestion, String modelKey, Long documentId) {
        String traceId = aiCallLogService.newTraceId();
        SseEmitter emitter = new SseEmitter(120_000L);

        AiConversation conversation = conversationMapper.findById(conversationId);
        if (conversation == null) {
            try {
                emitter.send(SseEmitter.event().name("error").data("会话不存在"));
                emitter.complete();
            } catch (Exception ignored) {}
            return emitter;
        }

        String filteredQ = sensitiveWordService.filter(userQuestion);

        String cacheKey = documentId != null ? filteredQ + "##doc:" + documentId : filteredQ;
        String cached = hotQuestionCache.getIfPresent(cacheKey);
        if (cached != null) {
            log.info("[traceId={}] 流式命中热门问题缓存", traceId);
            AiMessage userMsg = new AiMessage();
            userMsg.setConversationId(conversationId);
            userMsg.setRole("USER");
            userMsg.setContent(filteredQ);
            messageMapper.insert(userMsg);
            AiMessage aiMsg = new AiMessage();
            aiMsg.setConversationId(conversationId);
            aiMsg.setRole("ASSISTANT");
            aiMsg.setContent(cached);
            aiMsg.setResponseMs(0);
            messageMapper.insert(aiMsg);
            try {
                emitter.send(SseEmitter.event().name("token").data(cached));
                emitter.send(SseEmitter.event().name("done").data("[DONE]"));
                emitter.complete();
            } catch (Exception ignored) {}
            return emitter;
        }

        AiMessage userMsg = new AiMessage();
        userMsg.setConversationId(conversationId);
        userMsg.setRole("USER");
        userMsg.setContent(filteredQ);
        messageMapper.insert(userMsg);

        RetrievalResult rr = retrieveContext(filteredQ, traceId, conversationId, documentId);

        if (isKnowledgeMiss(rr)) {
            String answer = buildKnowledgeMissAnswer(filteredQ);
            hotQuestionCache.put(cacheKey, answer);

            AiMessage aiMsg = new AiMessage();
            aiMsg.setConversationId(conversationId);
            aiMsg.setRole("ASSISTANT");
            aiMsg.setContent(answer);
            aiMsg.setRetrievalScore(rr.topScore());
            aiMsg.setRetrievalHitCount(rr.hitCount());
            messageMapper.insert(aiMsg);

            try {
                emitter.send(SseEmitter.event().name("token").data(answer));
                emitter.send(SseEmitter.event().name("done").data("[DONE]"));
                emitter.complete();
            } catch (Exception ignored) {}
            return emitter;
        }

        List<AiMessage> history = messageMapper.findByConversationId(conversationId);
        String historyText = history.stream()
                .limit(10)
                .map(m -> m.getRole() + ": " + m.getContent())
                .collect(Collectors.joining("\n"));

        String prompt = buildPrompt(filteredQ, rr.context(), historyText);

        StringBuilder fullAnswer = new StringBuilder();
        long startTime = System.currentTimeMillis();

        StreamingChatLanguageModel selectedModel = streamingChatModel;
        com.admin.entity.AiModelConfig mc = resolveModel(modelKey);
        String usedModelKey = mc != null ? mc.getModelKey() : "default";
        if (mc != null) {
            try { selectedModel = buildStreamingModel(mc); } catch (Exception e) { log.warn("动态模型构建失败，使用默认模型: {}", e.getMessage()); }
        }

        selectedModel.generate(prompt, new StreamingResponseHandler<dev.langchain4j.data.message.AiMessage>() {
            @Override
            public void onNext(String token) {
                fullAnswer.append(token);
                try {
                    emitter.send(SseEmitter.event().name("token").data(token));
                } catch (Exception e) {
                    log.warn("SSE send failed: {}", e.getMessage());
                }
            }

            @Override
            public void onComplete(Response<dev.langchain4j.data.message.AiMessage> response) {
                int elapsed = (int)(System.currentTimeMillis() - startTime);
                String answer = sensitiveWordService.filter(fullAnswer.toString());
                hotQuestionCache.put(cacheKey, answer);

                AiMessage aiMsg = new AiMessage();
                aiMsg.setConversationId(conversationId);
                aiMsg.setRole("ASSISTANT");
                aiMsg.setContent(answer);
                aiMsg.setReferenceContent(rr.context().isEmpty() ? null : rr.context());
                aiMsg.setResponseMs(elapsed);
                aiMsg.setRetrievalScore(rr.topScore());
                aiMsg.setRetrievalHitCount(rr.hitCount());
                messageMapper.insert(aiMsg);

                aiCallLogService.log(traceId, conversationId, aiMsg.getId(), "LLM_CALL", usedModelKey,
                        prompt.length(), answer.length(), elapsed, true, null, null);

                try {
                    emitter.send(SseEmitter.event().name("done").data("[DONE]"));
                    emitter.complete();
                } catch (Exception e) {
                    log.warn("SSE complete failed: {}", e.getMessage());
                }
            }

            @Override
            public void onError(Throwable error) {
                int elapsed = (int)(System.currentTimeMillis() - startTime);
                aiCallLogService.log(traceId, conversationId, null, "LLM_CALL", usedModelKey,
                        prompt.length(), 0, elapsed, false, error.getMessage(), null);
                log.error("流式生成失败", error);
                try {
                    emitter.send(SseEmitter.event().name("error").data(error.getMessage()));
                    emitter.complete();
                } catch (Exception e) {
                    emitter.completeWithError(e);
                }
            }
        });

        return emitter;
    }

    public void updateFeedback(Long messageId, String feedback) {
        messageMapper.updateFeedback(messageId, feedback);
    }

    private RetrievalResult retrieveContext(String question, String traceId, Long conversationId) {
        return retrieveContext(question, traceId, conversationId, null);
    }

    private RetrievalResult retrieveContext(String question, String traceId, Long conversationId, Long documentId) {
        long t0 = System.currentTimeMillis();
        try {
            long embedStart = System.currentTimeMillis();
            Embedding questionEmbedding = embeddingModel.embed(question).content();
            int embedMs = (int)(System.currentTimeMillis() - embedStart);
            aiCallLogService.logStep(traceId, conversationId, "EMBEDDING", question.length(), 0, embedMs, true, null);

            long searchStart = System.currentTimeMillis();
            var searchBuilder = EmbeddingSearchRequest.builder()
                    .queryEmbedding(questionEmbedding)
                    .maxResults(3)
                    .minScore(0.3);
            if (documentId != null) {
                searchBuilder.filter(MetadataFilterBuilder.metadataKey("documentId").isEqualTo(documentId.toString()));
            }
            EmbeddingSearchRequest searchRequest = searchBuilder.build();
            EmbeddingSearchResult<TextSegment> result = embeddingStore.search(searchRequest);
            List<EmbeddingMatch<TextSegment>> matches = result.matches();
            int searchMs = (int)(System.currentTimeMillis() - searchStart);

            double topScore = matches.isEmpty() ? 0 : matches.get(0).score();
            int hitCount = matches.size();
            String context = matches.stream().map(m -> m.embedded().text()).collect(Collectors.joining("\n---\n"));

            aiCallLogService.logStep(traceId, conversationId, "RETRIEVAL", question.length(), context.length(), searchMs, true, null);

            return new RetrievalResult(context, topScore, hitCount);
        } catch (Exception e) {
            int elapsed = (int)(System.currentTimeMillis() - t0);
            aiCallLogService.logStep(traceId, conversationId, "RETRIEVAL", question.length(), 0, elapsed, false, e.getMessage());
            log.warn("知识库检索失败: {}", e.getMessage());
            return new RetrievalResult("", 0, 0);
        }
    }

    record RetrievalResult(String context, double topScore, int hitCount) {}

    private boolean isKnowledgeMiss(RetrievalResult rr) {
        return rr == null || rr.hitCount() <= 0 || rr.context() == null || rr.context().isBlank();
    }

    private String buildKnowledgeMissAnswer(String question) {
        return "当前知识库中未检索到与“" + question + "”直接相关的内容，无法基于现有资料给出准确答复。\n\n"
                + "建议：\n"
                + "1. 补充相关知识库文档后再提问\n"
                + "2. 改问与当前系统内制度、流程、FAQ 更相关的问题\n"
                + "3. 如果你愿意，我可以先帮你整理这个问题需要哪些资料";
    }

    private String getPromptContent(String key, String fallback) {
        try {
            var config = promptConfigMapper.findByKey(key);
            if (config != null && config.getEnabled()) {
                return config.getContent();
            }
        } catch (Exception e) {
            log.warn("读取 Prompt 配置 {} 失败: {}", key, e.getMessage());
        }
        return fallback;
    }

    private String buildPrompt(String question, String context, String history) {
        StringBuilder sb = new StringBuilder();

        String systemPrompt = getPromptContent("SYSTEM_PROMPT",
                "你是「AI 知识工单平台」的智能助手，请直接、专业地回答用户问题。");
        sb.append(systemPrompt).append("\n");

        String formatPrompt = getPromptContent("FORMAT_PROMPT",
                "请使用 Markdown 格式输出回答。");
        sb.append(formatPrompt).append("\n\n");

        if (!context.isEmpty()) {
            String contextTpl = getPromptContent("CONTEXT_TEMPLATE", "【知识库参考内容】\n{context}");
            sb.append(contextTpl.replace("{context}", context)).append("\n\n");
        } else {
            String noHitPrompt = getPromptContent("NO_HIT_PROMPT",
                    "如果知识库没有命中相关内容，请明确说明当前知识库未检索到相关内容，不要编造公司内部制度、流程、规则或数据。");
            sb.append(noHitPrompt).append("\n\n");
        }

        if (!history.isEmpty()) {
            String historyTpl = getPromptContent("HISTORY_TEMPLATE", "【对话历史】\n{history}");
            sb.append(historyTpl.replace("{history}", history)).append("\n\n");
        }

        String questionTpl = getPromptContent("QUESTION_TEMPLATE", "【用户问题】\n{question}\n\n请用中文回答：");
        sb.append(questionTpl.replace("{question}", question));

        return sb.toString();
    }
}
