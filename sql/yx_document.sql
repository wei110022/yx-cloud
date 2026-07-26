-- ----------------------------
-- 云文档数据库 yx_document
-- ----------------------------
CREATE DATABASE IF NOT EXISTS `yx_document` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE `yx_document`;

-- ----------------------------
-- 文件夹表
-- ----------------------------
DROP TABLE IF EXISTS `doc_folder`;
CREATE TABLE `doc_folder` (
    `id`            bigint       NOT NULL AUTO_INCREMENT COMMENT '文件夹ID',
    `name`          varchar(128) NOT NULL COMMENT '文件夹名称',
    `parent_id`     bigint       NOT NULL DEFAULT 0 COMMENT '父级文件夹ID，0=顶级',
    `sort_order`    int          NOT NULL DEFAULT 0 COMMENT '排序号',
    `creator_id`    bigint       NOT NULL COMMENT '创建者ID',
    `creator_name`  varchar(64)  NOT NULL DEFAULT '' COMMENT '创建者姓名',
    `is_deleted`    tinyint(1)   NOT NULL DEFAULT 0 COMMENT '是否删除：0=否 1=是',
    `scope`         varchar(20)  NOT NULL DEFAULT 'public' COMMENT '可见范围：public=公开 personal=个人 dept=部门',
    `dept_id`       bigint       DEFAULT NULL COMMENT '所属部门ID（scope=dept时使用）',
    `tenant_id`     bigint       DEFAULT NULL COMMENT '租户ID',
    `create_time`   datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_parent_id` (`parent_id`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档文件夹表';

-- ----------------------------
-- 文档表
-- ----------------------------
DROP TABLE IF EXISTS `doc_document`;
CREATE TABLE `doc_document` (
    `id`            bigint       NOT NULL AUTO_INCREMENT COMMENT '文档ID',
    `title`         varchar(255) NOT NULL DEFAULT '无标题文档' COMMENT '文档标题',
    `doc_type`      tinyint      NOT NULL COMMENT '文档类型：1=文档 2=表格 3=演示',
    `folder_id`     bigint       NOT NULL DEFAULT 0 COMMENT '所属文件夹ID，0=根目录',
    `content_key`   varchar(256) DEFAULT NULL COMMENT 'MinIO中文档JSON存储key',
    `file_size`     bigint       NOT NULL DEFAULT 0 COMMENT '文件大小（字节）',
    `creator_id`    bigint       NOT NULL COMMENT '创建者ID',
    `creator_name`  varchar(64)  NOT NULL DEFAULT '' COMMENT '创建者姓名',
    `updater_id`    bigint       DEFAULT NULL COMMENT '最后修改者ID',
    `updater_name`  varchar(64)  DEFAULT '' COMMENT '最后修改者姓名',
    `is_star`       tinyint(1)   NOT NULL DEFAULT 0 COMMENT '是否收藏：0=否 1=是',
    `is_deleted`    tinyint(1)   NOT NULL DEFAULT 0 COMMENT '是否删除：0=否 1=是',
    `tenant_id`     bigint       DEFAULT NULL COMMENT '租户ID',
    `create_time`   datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_folder_id` (`folder_id`),
    KEY `idx_creator_id` (`creator_id`),
    KEY `idx_update_time` (`update_time`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='云文档表';

-- ----------------------------
-- 文档分享表
-- ----------------------------
DROP TABLE IF EXISTS `doc_share`;
CREATE TABLE `doc_share` (
    `id`            bigint       NOT NULL AUTO_INCREMENT COMMENT '分享ID',
    `document_id`   bigint       NOT NULL COMMENT '文档ID',
    `user_id`       bigint       NOT NULL COMMENT '被分享用户ID',
    `user_name`     varchar(64)  NOT NULL DEFAULT '' COMMENT '被分享用户姓名',
    `permission`    tinyint      NOT NULL DEFAULT 1 COMMENT '权限：1=只读 2=可编辑',
    `sharer_id`     bigint       NOT NULL COMMENT '分享者ID',
    `sharer_name`   varchar(64)  NOT NULL DEFAULT '' COMMENT '分享者姓名',
    `create_time`   datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_doc_user` (`document_id`, `user_id`),
    KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档分享记录表';

-- ----------------------------
-- 初始化默认文件夹
-- ----------------------------
INSERT INTO `doc_folder` (`id`, `name`, `parent_id`, `sort_order`, `creator_id`, `creator_name`, `scope`) VALUES
(1, '云文档', 0, 1, 1, '管理员', 'public'),
(2, '知识库', 0, 2, 1, '管理员', 'public'),
(3, '团队空间', 0, 3, 1, '管理员', 'public'),
(4, '归档', 0, 4, 1, '管理员', 'public'),
(5, '工作文档', 1, 1, 1, '管理员', 'public'),
(6, '项目报表', 1, 2, 1, '管理员', 'public'),
(7, '会议纪要', 1, 3, 1, '管理员', 'public'),
(8, '技术文档', 2, 1, 1, '管理员', 'public'),
(9, '产品手册', 2, 2, 1, '管理员', 'public'),
(10, '培训资料', 2, 3, 1, '管理员', 'public');
