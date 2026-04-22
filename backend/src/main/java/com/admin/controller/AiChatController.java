package com.admin.controller;

import com.admin.dto.AiChatRequest;
import com.admin.dto.AiChatResponse;
import com.admin.dto.Result;
import com.admin.entity.AiMessage;
import com.admin.mapper.AiMessageMapper;
import com.admin.service.AiChatService;
import com.admin.service.AiToolService;
import com.admin.service.PersistentChatMemoryStore;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.agent.tool.ToolSpecifications;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.chat.StreamingChatLanguageModel;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.model.StreamingResponseHandler;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

@Slf4j
@RestController
@RequestMapping("/api/ai/chat")
@RequiredArgsConstructor
public class AiChatController {

    private final AiChatService aiChatService;
    private final AiMessageMapper messageMapper;
    private final ChatLanguageModel chatLanguageModel;
    private final StreamingChatLanguageModel streamingChatLanguageModel;
    private final AiToolService aiToolService;
    private final PersistentChatMemoryStore chatMemoryStore;

    private final Cache<String, String> agentCache = Caffeine.newBuilder()
            .maximumSize(500)
            .expireAfterWrite(30, TimeUnit.MINUTES)
            .build();

    @PostMapping
    public Result<AiChatResponse> chat(@RequestBody AiChatRequest request) {
        String answer = aiChatService.chat(request.getConversationId(), request.getQuestion());
        return Result.success(new AiChatResponse(answer, null));
    }

    @PostMapping(value = "/agent/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter agentChatStream(@RequestBody AiChatRequest request) {
        SseEmitter emitter = new SseEmitter(120_000L);
        Long convId = request.getConversationId();
        String question = request.getQuestion();

        AiMessage userMsg = new AiMessage();
        userMsg.setConversationId(convId);
        userMsg.setRole("USER");
        userMsg.setContent(question);
        messageMapper.insert(userMsg);

        String cached = agentCache.getIfPresent(question);
        if (cached != null) {
            log.info("[Agent] 命中缓存: {}", question);
            AiMessage aiMsg = new AiMessage();
            aiMsg.setConversationId(convId);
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

        var memoryKey = new PersistentChatMemoryStore.MemoryKey(0L, convId);

        new Thread(() -> {
            long startTime = System.currentTimeMillis();
            try {
                List<ChatMessage> history = new ArrayList<>(chatMemoryStore.getMessages(memoryKey));

                // Phase 1: 同步工具调用，只收集工具结果文本
                List<ChatMessage> toolLoop = new ArrayList<>(history);
                toolLoop.add(UserMessage.from(question));
                List<ToolSpecification> toolSpecs = ToolSpecifications.toolSpecificationsFrom(aiToolService);
                StringBuilder toolContext = new StringBuilder();

                for (int i = 0; i < 3; i++) {
                    Response<dev.langchain4j.data.message.AiMessage> resp = chatLanguageModel.generate(toolLoop, toolSpecs);
                    dev.langchain4j.data.message.AiMessage aiResp = resp.content();
                    if (!aiResp.hasToolExecutionRequests()) break;
                    toolLoop.add(aiResp);
                    for (var toolReq : aiResp.toolExecutionRequests()) {
                        log.info("[Agent] 调用工具: {} args={}", toolReq.name(), toolReq.arguments());
                        String result = aiToolService.executeTool(toolReq.name(), toolReq.arguments());
                        toolLoop.add(ToolExecutionResultMessage.from(toolReq, result));
                        toolContext.append("[").append(toolReq.name()).append("]: ").append(result).append("\n");
                    }
                }

                // Phase 2: 构建干净消息列表 → 真正流式生成
                List<ChatMessage> streamMsgs = new ArrayList<>(history);
                if (toolContext.length() > 0) {
                    streamMsgs.add(dev.langchain4j.data.message.SystemMessage.from(
                            "以下是通过工具查询获得的参考信息，请据此回答用户问题：\n" + toolContext));
                }
                streamMsgs.add(UserMessage.from(question));

                StringBuilder fullAnswer = new StringBuilder();
                CountDownLatch latch = new CountDownLatch(1);

                streamingChatLanguageModel.generate(streamMsgs,
                        new StreamingResponseHandler<dev.langchain4j.data.message.AiMessage>() {
                    @Override
                    public void onNext(String token) {
                        fullAnswer.append(token);
                        try { emitter.send(SseEmitter.event().name("token").data(token)); } catch (Exception ignored) {}
                    }
                    @Override
                    public void onComplete(Response<dev.langchain4j.data.message.AiMessage> response) {
                        int elapsed = (int)(System.currentTimeMillis() - startTime);
                        String answer = fullAnswer.toString();
                        agentCache.put(question, answer);
                        // 只保存干净的 USER + ASSISTANT 到记忆
                        history.add(UserMessage.from(question));
                        history.add(dev.langchain4j.data.message.AiMessage.from(answer));
                        chatMemoryStore.updateMessages(memoryKey, history);

                        AiMessage aiMsg = new AiMessage();
                        aiMsg.setConversationId(convId);
                        aiMsg.setRole("ASSISTANT");
                        aiMsg.setContent(answer);
                        aiMsg.setResponseMs(elapsed);
                        messageMapper.insert(aiMsg);
                        try { emitter.send(SseEmitter.event().name("done").data("[DONE]")); emitter.complete(); } catch (Exception ignored) {}
                        latch.countDown();
                    }
                    @Override
                    public void onError(Throwable error) {
                        log.error("[Agent] streaming error", error);
                        try { emitter.send(SseEmitter.event().name("error").data(error.getMessage())); emitter.complete(); } catch (Exception ex) { emitter.completeWithError(ex); }
                        latch.countDown();
                    }
                });
                latch.await();
            } catch (Exception e) {
                log.error("[Agent] error", e);
                try { emitter.send(SseEmitter.event().name("error").data(e.getMessage())); emitter.complete(); } catch (Exception ex) { emitter.completeWithError(ex); }
            }
        }).start();

        return emitter;
    }

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatStream(@RequestBody AiChatRequest request) {
        return aiChatService.chatStream(request.getConversationId(), request.getQuestion(), request.getModelKey(), request.getDocumentId());
    }

    @PostMapping("/index")
    public Result<String> indexKnowledge() {
        aiChatService.indexAllChunks();
        return Result.success("知识库索引完成");
    }

    @PutMapping("/message/{id}/feedback")
    public Result<Void> feedback(@PathVariable Long id, @RequestBody java.util.Map<String, String> body) {
        String feedback = body.get("feedback");
        aiChatService.updateFeedback(id, feedback);
        return Result.success();
    }
}
