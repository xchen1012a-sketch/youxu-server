-- 仅用于已有 MySQL 8 库，空库使用 youxu.sql。
ALTER TABLE system_notify_message MODIFY COLUMN `template_content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '模版内容';

CREATE TABLE IF NOT EXISTS system_workspace_preference (
  tenant_id bigint NOT NULL,
  user_id bigint NOT NULL,
  favorites json DEFAULT NULL,
  recent json DEFAULT NULL,
  stars json DEFAULT NULL,
  update_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (tenant_id, user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='移动工作台偏好';

-- 仅在没有有效主存储时补齐本机配置，部署前改为客户端可达的域名。
INSERT INTO infra_file_config (name, storage, master, config)
SELECT '本地文件', 10, 1, JSON_OBJECT(
  '@class', 'com.youxu.module.infra.framework.file.core.client.local.LocalFileClientConfig',
  'basePath', '.youxu/uploads', 'domain', 'http://localhost:48080')
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM infra_file_config WHERE master = 1 AND deleted = 0);
