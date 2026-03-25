-- 通用文件表
DROP TABLE IF EXISTS `sys_file`;
CREATE TABLE `sys_file` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '文件ID',
  `original_name` varchar(255) NOT NULL COMMENT '原始文件名',
  `stored_name` varchar(255) NOT NULL COMMENT '存储文件名（UUID）',
  `file_path` varchar(500) NOT NULL COMMENT '文件存储路径',
  `file_url` varchar(500) NOT NULL COMMENT '文件访问URL',
  `file_size` bigint NOT NULL COMMENT '文件大小（字节）',
  `file_type` varchar(100) NOT NULL COMMENT 'MIME类型',
  `file_ext` varchar(20) NOT NULL COMMENT '文件扩展名',
  `storage_type` varchar(20) NOT NULL DEFAULT 'LOCAL' COMMENT '存储类型：LOCAL/OSS',
  `upload_user` varchar(50) NULL DEFAULT NULL COMMENT '上传用户',
  `biz_type` varchar(50) NULL DEFAULT NULL COMMENT '业务类型（avatar/post/resource等）',
  `create_time` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
  PRIMARY KEY (`id`),
  INDEX `idx_biz_type` (`biz_type`),
  INDEX `idx_upload_user` (`upload_user`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '系统文件表';
