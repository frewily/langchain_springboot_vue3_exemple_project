DROP TABLE IF EXISTS `kb_document`;
CREATE TABLE `kb_document` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '文档ID',
  `file_id` bigint DEFAULT NULL COMMENT '关联文件ID',
  `document_name` varchar(255) NOT NULL COMMENT '文档名称',
  `source_type` varchar(50) NOT NULL DEFAULT 'MANUAL' COMMENT '来源类型',
  `category` varchar(100) DEFAULT NULL COMMENT '文档分类',
  `tags` varchar(255) DEFAULT NULL COMMENT '标签',
  `content_type` varchar(50) DEFAULT NULL COMMENT '内容类型',
  `parse_status` varchar(30) NOT NULL DEFAULT 'PENDING' COMMENT '解析状态',
  `embedding_status` varchar(30) NOT NULL DEFAULT 'PENDING' COMMENT '向量化状态',
  `chunk_count` int NOT NULL DEFAULT 0 COMMENT '切片数量',
  `summary` varchar(500) DEFAULT NULL COMMENT '文档摘要',
  `uploaded_by` varchar(50) DEFAULT NULL COMMENT '上传人',
  `create_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  INDEX `idx_file_id` (`file_id`),
  INDEX `idx_category` (`category`),
  INDEX `idx_parse_status` (`parse_status`),
  INDEX `idx_embedding_status` (`embedding_status`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '知识库文档表';

DROP TABLE IF EXISTS `kb_chunk`;
CREATE TABLE `kb_chunk` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '切片ID',
  `document_id` bigint NOT NULL COMMENT '文档ID',
  `chunk_index` int NOT NULL COMMENT '切片序号',
  `chunk_text` longtext NOT NULL COMMENT '切片内容',
  `char_count` int NOT NULL DEFAULT 0 COMMENT '字符数',
  `vector_status` varchar(30) NOT NULL DEFAULT 'PENDING' COMMENT '向量状态',
  `create_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  INDEX `idx_document_id` (`document_id`),
  INDEX `idx_vector_status` (`vector_status`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '知识库切片表';

DROP TABLE IF EXISTS `ai_conversation`;
CREATE TABLE `ai_conversation` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '会话ID',
  `conversation_no` varchar(64) NOT NULL COMMENT '会话编号',
  `title` varchar(255) DEFAULT NULL COMMENT '会话标题',
  `business_type` varchar(50) NOT NULL DEFAULT 'QA' COMMENT '业务场景',
  `user_id` bigint DEFAULT NULL COMMENT '发起用户ID',
  `model_name` varchar(100) DEFAULT NULL COMMENT '模型名称',
  `status` varchar(30) NOT NULL DEFAULT 'ACTIVE' COMMENT '会话状态',
  `create_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_conversation_no` (`conversation_no`),
  INDEX `idx_user_id` (`user_id`),
  INDEX `idx_business_type` (`business_type`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI 会话表';

DROP TABLE IF EXISTS `ai_message`;
CREATE TABLE `ai_message` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '消息ID',
  `conversation_id` bigint NOT NULL COMMENT '会话ID',
  `role` varchar(30) NOT NULL COMMENT '消息角色',
  `content` longtext NOT NULL COMMENT '消息内容',
  `reference_content` longtext DEFAULT NULL COMMENT '引用内容',
  `token_usage` int DEFAULT NULL COMMENT 'Token 使用量',
  `feedback` varchar(20) DEFAULT NULL COMMENT '用户反馈: LIKE / DISLIKE',
  `response_ms` int DEFAULT NULL COMMENT '响应耗时(毫秒)',
  `create_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  INDEX `idx_conversation_id` (`conversation_id`),
  INDEX `idx_role` (`role`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI 消息表';

DROP TABLE IF EXISTS `ai_prompt_config`;
CREATE TABLE `ai_prompt_config` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '配置ID',
  `config_key` varchar(100) NOT NULL COMMENT '配置键: SYSTEM_PROMPT / FORMAT_PROMPT 等',
  `config_name` varchar(100) NOT NULL COMMENT '配置名称',
  `content` text NOT NULL COMMENT '提示词内容',
  `description` varchar(500) DEFAULT NULL COMMENT '配置说明',
  `enabled` tinyint NOT NULL DEFAULT 1 COMMENT '是否启用',
  `sort_order` int NOT NULL DEFAULT 0 COMMENT '排序',
  `create_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_config_key` (`config_key`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI 提示词配置表';

INSERT INTO `ai_prompt_config` (`config_key`, `config_name`, `content`, `description`, `sort_order`) VALUES
('SYSTEM_PROMPT', '系统角色提示词', '你是「AI 知识工单平台」的智能助手，系统已通过 LangChain4j 成功接入大语言模型，你现在完全可用。\n请直接、专业地回答用户问题。如果下方提供了知识库参考内容，请优先基于这些内容回答；如果没有提供参考内容，请根据你自身知识尽力回答。\n不要说自己尚未接入或不可用，你已经在线并正常工作。', '定义 AI 助手的角色和行为规范', 1),
('FORMAT_PROMPT', '输出格式提示词', '【输出格式要求】请使用 Markdown 格式输出回答：\n- 用 ## 或 ### 作为小标题\n- 用有序列表（1. 2. 3.）或无序列表（- ）组织要点\n- 关键信息用 **加粗** 强调\n- 不同段落之间保留空行', '控制 AI 回答的输出格式', 2),
('CONTEXT_TEMPLATE', '知识库上下文模板', '【知识库参考内容】\n{context}', '知识库检索结果的包装模板，{context} 为占位符', 3),
('HISTORY_TEMPLATE', '对话历史模板', '【对话历史】\n{history}', '历史对话的包装模板，{history} 为占位符', 4),
('QUESTION_TEMPLATE', '用户问题模板', '【用户问题】\n{question}\n\n请用中文回答：', '用户问题的包装模板，{question} 为占位符', 5);

DROP TABLE IF EXISTS `ticket`;
CREATE TABLE `ticket` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '工单ID',
  `ticket_no` varchar(64) NOT NULL COMMENT '工单编号',
  `title` varchar(255) NOT NULL COMMENT '工单标题',
  `content` text NOT NULL COMMENT '工单内容',
  `customer_name` varchar(100) DEFAULT NULL COMMENT '客户名称',
  `category` varchar(100) DEFAULT NULL COMMENT '问题分类',
  `priority` varchar(30) NOT NULL DEFAULT 'MEDIUM' COMMENT '优先级',
  `ticket_status` varchar(30) NOT NULL DEFAULT 'OPEN' COMMENT '工单状态',
  `ai_summary` varchar(1000) DEFAULT NULL COMMENT 'AI 摘要',
  `ai_reply` text DEFAULT NULL COMMENT 'AI 回复建议',
  `ai_suggestion` text DEFAULT NULL COMMENT 'AI 处理建议',
  `assignee` varchar(50) DEFAULT NULL COMMENT '处理人',
  `create_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_ticket_no` (`ticket_no`),
  INDEX `idx_category` (`category`),
  INDEX `idx_priority` (`priority`),
  INDEX `idx_ticket_status` (`ticket_status`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '工单表';

DROP TABLE IF EXISTS `ai_model_config`;
CREATE TABLE `ai_model_config` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '配置ID',
  `model_key` varchar(50) NOT NULL COMMENT '模型标识',
  `model_name` varchar(100) NOT NULL COMMENT '模型显示名',
  `provider` varchar(50) NOT NULL DEFAULT 'OPENAI' COMMENT '提供商',
  `base_url` varchar(255) NOT NULL COMMENT 'API 地址',
  `api_key` varchar(255) NOT NULL COMMENT 'API Key',
  `model_id` varchar(100) NOT NULL COMMENT '模型ID',
  `temperature` double DEFAULT 0.7,
  `max_tokens` int DEFAULT 2048,
  `enabled` tinyint NOT NULL DEFAULT 1,
  `is_default` tinyint NOT NULL DEFAULT 0 COMMENT '是否默认模型',
  `sort_order` int DEFAULT 0,
  `create_time` timestamp DEFAULT CURRENT_TIMESTAMP,
  `update_time` timestamp DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_model_key` (`model_key`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI 模型配置表';

DROP TABLE IF EXISTS `sensitive_word`;
CREATE TABLE `sensitive_word` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `word` varchar(100) NOT NULL COMMENT '敏感词',
  `category` varchar(50) DEFAULT 'DEFAULT' COMMENT '分类',
  `replacement` varchar(100) DEFAULT '***' COMMENT '替换文本',
  `enabled` tinyint NOT NULL DEFAULT 1,
  `create_time` timestamp DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_word` (`word`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '敏感词表';

DROP TABLE IF EXISTS `kb_category`;
CREATE TABLE `kb_category` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(100) NOT NULL COMMENT '分类名称',
  `description` varchar(255) DEFAULT NULL COMMENT '分类描述',
  `sort_order` int DEFAULT 0,
  `create_time` timestamp DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_name` (`name`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '知识库分类表';

INSERT INTO `kb_category` (`name`, `description`, `sort_order`) VALUES
('公司制度', '公司规章制度与管理办法', 1),
('技术文档', '技术方案与开发文档', 2),
('产品手册', '产品使用说明与操作指南', 3),
('培训资料', '员工培训与学习材料', 4),
('常见问题', 'FAQ 常见问题解答', 5);

DROP TABLE IF EXISTS `ai_call_log`;
CREATE TABLE `ai_call_log` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `trace_id` varchar(64) NOT NULL COMMENT '链路追踪ID',
  `conversation_id` bigint DEFAULT NULL,
  `message_id` bigint DEFAULT NULL,
  `step_name` varchar(50) NOT NULL COMMENT '步骤名: EMBEDDING / RETRIEVAL / LLM_CALL / FILTER',
  `model_key` varchar(50) DEFAULT NULL COMMENT '模型标识',
  `input_length` int DEFAULT NULL COMMENT '输入字符数',
  `output_length` int DEFAULT NULL COMMENT '输出字符数',
  `duration_ms` int NOT NULL COMMENT '耗时(毫秒)',
  `success` tinyint NOT NULL DEFAULT 1,
  `error_msg` varchar(500) DEFAULT NULL,
  `extra` text DEFAULT NULL COMMENT '扩展JSON',
  `create_time` timestamp DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  INDEX `idx_trace_id` (`trace_id`),
  INDEX `idx_conversation_id` (`conversation_id`),
  INDEX `idx_step_name` (`step_name`),
  INDEX `idx_create_time` (`create_time`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI调用链日志表';

ALTER TABLE `ai_message` ADD COLUMN `retrieval_score` double DEFAULT NULL COMMENT '最高检索分数' AFTER `response_ms`;
ALTER TABLE `ai_message` ADD COLUMN `retrieval_hit_count` int DEFAULT NULL COMMENT '检索命中数' AFTER `retrieval_score`;

-- ========== 文档版本管理 + 失效下线 ==========
ALTER TABLE `kb_document` ADD COLUMN `enabled` tinyint NOT NULL DEFAULT 1 COMMENT '是否启用(参与检索)' AFTER `chunk_count`;
ALTER TABLE `kb_document` ADD COLUMN `version` int NOT NULL DEFAULT 1 COMMENT '当前版本号' AFTER `enabled`;

DROP TABLE IF EXISTS `kb_document_version`;
CREATE TABLE `kb_document_version` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `document_id` bigint NOT NULL COMMENT '文档ID',
  `version` int NOT NULL COMMENT '版本号',
  `document_name` varchar(255) DEFAULT NULL,
  `category` varchar(100) DEFAULT NULL,
  `tags` varchar(255) DEFAULT NULL,
  `summary` text DEFAULT NULL,
  `content_snapshot` longtext DEFAULT NULL COMMENT '全文快照',
  `created_by` varchar(50) DEFAULT NULL,
  `create_time` timestamp DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  INDEX `idx_doc_version` (`document_id`, `version`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '知识库文档版本历史';

-- ========== 用户级记忆持久化 ==========
DROP TABLE IF EXISTS `ai_chat_memory`;
CREATE TABLE `ai_chat_memory` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `conversation_id` bigint NOT NULL COMMENT '会话ID',
  `role` varchar(20) NOT NULL COMMENT 'USER / ASSISTANT / SYSTEM',
  `content` text NOT NULL,
  `seq` int NOT NULL COMMENT '消息序号',
  `create_time` timestamp DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  INDEX `idx_conv_seq` (`conversation_id`, `seq`),
  INDEX `idx_user_id` (`user_id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户级对话记忆';
