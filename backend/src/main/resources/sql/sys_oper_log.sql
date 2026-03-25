-- 操作日志表
DROP TABLE IF EXISTS `sys_oper_log`;
CREATE TABLE `sys_oper_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `module` varchar(50) NOT NULL COMMENT '操作模块',
  `description` varchar(200) NOT NULL COMMENT '操作描述',
  `method` varchar(200) NOT NULL COMMENT '请求方法',
  `request_method` varchar(10) NOT NULL COMMENT 'HTTP方法（GET/POST/PUT/DELETE）',
  `request_url` varchar(500) NOT NULL COMMENT '请求URL',
  `request_params` text NULL COMMENT '请求参数',
  `response_result` text NULL COMMENT '响应结果',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '操作状态（1成功 0失败）',
  `error_msg` varchar(2000) NULL DEFAULT NULL COMMENT '错误信息',
  `oper_user` varchar(50) NULL DEFAULT NULL COMMENT '操作用户',
  `oper_ip` varchar(50) NULL DEFAULT NULL COMMENT '操作IP',
  `cost_time` bigint NULL DEFAULT NULL COMMENT '耗时（毫秒）',
  `create_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (`id`),
  INDEX `idx_module` (`module`),
  INDEX `idx_oper_user` (`oper_user`),
  INDEX `idx_create_time` (`create_time`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '操作日志表';
