-- ======================================================================
-- 多租户（spec 36）完整建表 + 权限与基础数据脚本
-- 执行库：yx-cloud（system 主库）
-- 执行顺序：先建 sys_tenant 表 → ALTER 各业务表加 tenant_id → 菜单/权限数据
-- ======================================================================

SET NAMES utf8mb4;

-- ---------------------------------------------------------------
-- 1. sys_tenant 租户信息表
-- ---------------------------------------------------------------
DROP TABLE IF EXISTS `sys_tenant`;
CREATE TABLE `sys_tenant` (
  `tenant_id`      bigint       NOT NULL AUTO_INCREMENT COMMENT '租户ID',
  `tenant_name`    varchar(64)  NOT NULL                COMMENT '租户名称',
  `domain`         varchar(128) NULL DEFAULT NULL       COMMENT '绑定域名（唯一）',
  `status`         char(1)      NOT NULL DEFAULT '0'    COMMENT '状态（0正常 1禁用）',
  `expire_time`    datetime     NULL DEFAULT NULL       COMMENT '到期时间（NULL=永不过期）',
  `contact_name`   varchar(64)  NULL DEFAULT ''         COMMENT '联系人姓名',
  `contact_phone`  varchar(20)  NULL DEFAULT ''         COMMENT '联系人电话',
  `create_by`      varchar(64)  NULL DEFAULT ''         COMMENT '创建者',
  `create_time`    datetime     NULL DEFAULT NULL       COMMENT '创建时间',
  `update_by`      varchar(64)  NULL DEFAULT ''         COMMENT '更新者',
  `update_time`    datetime     NULL DEFAULT NULL       COMMENT '更新时间',
  `remark`         varchar(500) NULL DEFAULT NULL       COMMENT '备注',
  PRIMARY KEY (`tenant_id`),
  UNIQUE KEY `uk_domain` (`domain`)
) ENGINE = InnoDB AUTO_INCREMENT = 100 COMMENT = '租户信息表' CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- 插入超管租户（tenant_id=0）
INSERT INTO `sys_tenant` (`tenant_id`, `tenant_name`, `domain`, `status`, `create_by`, `create_time`, `remark`)
VALUES (0, '平台超管', NULL, '0', 'admin', sysdate(), '系统内置超管租户，不可删除');

-- ---------------------------------------------------------------
-- 2. 各业务表新增 tenant_id 字段
--    默认值 0 = 归属超管/存量数据，无需迁移
-- ---------------------------------------------------------------

-- 2.1 系统核心表（yx-cloud 库）
ALTER TABLE `sys_user`       ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID';
ALTER TABLE `sys_role`       ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID';
ALTER TABLE `sys_dept`       ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID';
ALTER TABLE `sys_post`       ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID';
ALTER TABLE `sys_config`     ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID';
ALTER TABLE `sys_notice`     ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID';
ALTER TABLE `sys_message`    ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID';
ALTER TABLE `sys_oper_log`   ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID';
ALTER TABLE `sys_logininfor` ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID';

-- 2.2 为 tenant_id 加索引（高频查询走索引）
ALTER TABLE `sys_user`       ADD INDEX `idx_tenant_id` (`tenant_id`);
ALTER TABLE `sys_role`       ADD INDEX `idx_tenant_id` (`tenant_id`);
ALTER TABLE `sys_dept`       ADD INDEX `idx_tenant_id` (`tenant_id`);
ALTER TABLE `sys_post`       ADD INDEX `idx_tenant_id` (`tenant_id`);
ALTER TABLE `sys_oper_log`   ADD INDEX `idx_tenant_id` (`tenant_id`);
ALTER TABLE `sys_logininfor` ADD INDEX `idx_tenant_id` (`tenant_id`);

-- ---------------------------------------------------------------
-- 3. 流程/表单业务表（yx-flowable 库、yx_form 库）
--    如果这些表在独立库，需要连接对应库执行
-- ---------------------------------------------------------------

-- 3.1 yx-flowable 库
-- ALTER TABLE `yx_flowable_cc`    ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID';
-- ALTER TABLE `process_category`  ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID';
-- ALTER TABLE `process_model_ext` ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID';
-- ALTER TABLE `node_config`       ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID';

-- 3.2 yx_form 库
-- ALTER TABLE `form_definition`    ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID';
-- ALTER TABLE `form_field_mapping` ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID';
-- ALTER TABLE `form_data`          ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID';

-- 3.3 yx_document 库
-- ALTER TABLE `doc_folder`   ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID';
-- ALTER TABLE `doc_document` ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID';
-- ALTER TABLE `doc_share`    ADD COLUMN `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户ID';

-- ---------------------------------------------------------------
-- 4. 租户管理菜单（挂在"系统管理"目录 parent_id=1 下）
-- ---------------------------------------------------------------
INSERT INTO `sys_menu` VALUES (130, '租户管理', 1, 10, 'tenant', 'system/tenant/index', '', '', 1, 0, 'C', '0', '0', 'system:tenant:list', 'peoples', 'admin', sysdate(), '', NULL, '租户管理菜单');
INSERT INTO `sys_menu` VALUES (1300, '租户查询', 130, 1, '', '', '', '', 1, 0, 'F', '0', '0', 'system:tenant:query', '#', 'admin', sysdate(), '', NULL, '');
INSERT INTO `sys_menu` VALUES (1301, '租户新增', 130, 2, '', '', '', '', 1, 0, 'F', '0', '0', 'system:tenant:add', '#', 'admin', sysdate(), '', NULL, '');
INSERT INTO `sys_menu` VALUES (1302, '租户修改', 130, 3, '', '', '', '', 1, 0, 'F', '0', '0', 'system:tenant:edit', '#', 'admin', sysdate(), '', NULL, '');

-- ---------------------------------------------------------------
-- 5. 超级管理员角色 & 用户设置 tenant_id = 0
-- ---------------------------------------------------------------
UPDATE `sys_role` SET `tenant_id` = 0 WHERE `role_id` = 1;
UPDATE `sys_user` SET `tenant_id` = 0 WHERE `user_id` = 1;

-- 给 admin 角色授予租户管理菜单权限
INSERT INTO `sys_role_menu` (role_id, menu_id) VALUES (1, 130);
INSERT INTO `sys_role_menu` (role_id, menu_id) VALUES (1, 1300);
INSERT INTO `sys_role_menu` (role_id, menu_id) VALUES (1, 1301);
INSERT INTO `sys_role_menu` (role_id, menu_id) VALUES (1, 1302);

-- ---------------------------------------------------------------
-- 6. 初始密码配置（TenantInitService 读取）
-- ---------------------------------------------------------------
INSERT INTO `sys_config` (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '租户初始密码', 'sys.user.initPassword', '123456', 'Y', 'admin', sysdate(), '新建租户初始管理员密码'
WHERE NOT EXISTS (SELECT 1 FROM `sys_config` WHERE `config_key` = 'sys.user.initPassword');
