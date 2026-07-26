-- ============================================================
-- yx-im 讨论圈（动态/朋友圈）扩展表
-- 数据库名：yx-im
-- ============================================================

USE `yx-im`;

-- -----------------------------------------------------------
-- 1. 动态表（讨论圈帖子）
-- -----------------------------------------------------------
CREATE TABLE IF NOT EXISTS im_moment (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id      BIGINT       NOT NULL COMMENT '发布者ID',
  user_name    VARCHAR(100) DEFAULT NULL COMMENT '发布者姓名',
  dept_id      BIGINT       DEFAULT NULL COMMENT '发布者部门ID',
  dept_name    VARCHAR(100) DEFAULT NULL COMMENT '发布者部门名称',
  content      TEXT         NOT NULL COMMENT '动态内容',
  images       JSON         DEFAULT NULL COMMENT '图片列表JSON数组',
  like_count   INT          DEFAULT 0 COMMENT '点赞数',
  comment_count INT         DEFAULT 0 COMMENT '评论数',
  tenant_id    BIGINT       NOT NULL DEFAULT 0 COMMENT '租户ID',
  create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_tenant_time (tenant_id, create_time DESC),
  INDEX idx_user_tenant (user_id, tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IM讨论圈动态表';

-- -----------------------------------------------------------
-- 2. 评论表
-- -----------------------------------------------------------
CREATE TABLE IF NOT EXISTS im_moment_comment (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  moment_id    BIGINT       NOT NULL COMMENT '动态ID',
  user_id      BIGINT       NOT NULL COMMENT '评论者ID',
  user_name    VARCHAR(100) DEFAULT NULL COMMENT '评论者姓名',
  reply_to_id  BIGINT       DEFAULT NULL COMMENT '回复的评论ID（NULL=直接评论）',
  reply_to_name VARCHAR(100) DEFAULT NULL COMMENT '被回复人姓名',
  content      TEXT         NOT NULL COMMENT '评论内容',
  tenant_id    BIGINT       NOT NULL DEFAULT 0 COMMENT '租户ID',
  create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_moment (moment_id),
  INDEX idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IM讨论圈评论表';

-- -----------------------------------------------------------
-- 3. 点赞表
-- -----------------------------------------------------------
CREATE TABLE IF NOT EXISTS im_moment_like (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  moment_id    BIGINT       NOT NULL COMMENT '动态ID',
  user_id      BIGINT       NOT NULL COMMENT '点赞者ID',
  user_name    VARCHAR(100) DEFAULT NULL COMMENT '点赞者姓名',
  tenant_id    BIGINT       NOT NULL DEFAULT 0 COMMENT '租户ID',
  create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_moment_user (moment_id, user_id, tenant_id),
  INDEX idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IM讨论圈点赞表';
