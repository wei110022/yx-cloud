-- ============================================================
-- yx-im 即时通讯模块 数据库初始化脚本
-- 数据库名：yx-im
-- ============================================================

CREATE DATABASE IF NOT EXISTS `yx-im` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE `yx-im`;

-- -----------------------------------------------------------
-- 1. 会话表
-- -----------------------------------------------------------
CREATE TABLE im_session (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  session_type VARCHAR(10)  NOT NULL COMMENT '会话类型：single/group/bot/cs',
  name         VARCHAR(200) DEFAULT NULL COMMENT '群名/会话名（单聊可空）',
  avatar       VARCHAR(500) DEFAULT NULL COMMENT '会话头像',
  owner_id     BIGINT       DEFAULT NULL COMMENT '创建者/群主ID',
  tenant_id    BIGINT       NOT NULL DEFAULT 0 COMMENT '租户ID',
  create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_tenant (tenant_id),
  INDEX idx_owner_tenant (owner_id, tenant_id),
  INDEX idx_update_time (tenant_id, update_time DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IM会话表';

-- -----------------------------------------------------------
-- 2. 会话成员表
-- -----------------------------------------------------------
CREATE TABLE im_session_member (
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  session_id       BIGINT      NOT NULL COMMENT '会话ID',
  member_type      VARCHAR(10) NOT NULL COMMENT '成员类型：user/bot/visitor',
  member_id        BIGINT      NOT NULL COMMENT '成员ID（用户ID/Bot ID/访客ID）',
  member_name      VARCHAR(100) DEFAULT NULL COMMENT '成员显示名',
  role             VARCHAR(20) DEFAULT 'member' COMMENT '角色：owner/admin/member',
  last_read_msg_id BIGINT      DEFAULT 0 COMMENT '已读消息位置',
  join_time        DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  tenant_id        BIGINT      NOT NULL DEFAULT 0 COMMENT '租户ID',
  INDEX idx_session (session_id),
  INDEX idx_member_tenant (member_id, tenant_id),
  UNIQUE KEY uk_session_member (session_id, member_type, member_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IM会话成员表';

-- -----------------------------------------------------------
-- 3. 消息表
-- -----------------------------------------------------------
CREATE TABLE im_message (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  session_id   BIGINT      NOT NULL COMMENT '会话ID',
  sender_type  VARCHAR(10) NOT NULL COMMENT '发送者类型：user/bot/visitor/system',
  sender_id    BIGINT      NOT NULL DEFAULT 0 COMMENT '发送者ID',
  sender_name  VARCHAR(100) DEFAULT NULL COMMENT '发送者显示名',
  content_type VARCHAR(10) NOT NULL COMMENT '内容类型：text/doc/system/meeting/bot/image',
  content      TEXT        DEFAULT NULL COMMENT '消息文本内容',
  extra        JSON        DEFAULT NULL COMMENT '扩展数据（文档卡片/会议信息等JSON）',
  create_time  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  tenant_id    BIGINT      NOT NULL DEFAULT 0 COMMENT '租户ID',
  INDEX idx_session_id (session_id, id),
  INDEX idx_tenant_session (tenant_id, session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IM消息表';

-- -----------------------------------------------------------
-- 4. 视频会议表（二期，先建表预留）
-- -----------------------------------------------------------
CREATE TABLE im_meeting (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  session_id   BIGINT      NOT NULL COMMENT '关联的IM会话ID',
  room_id      VARCHAR(64) NOT NULL COMMENT 'LiveKit Room ID',
  title        VARCHAR(200) DEFAULT NULL COMMENT '会议标题',
  status       TINYINT     DEFAULT 0 COMMENT '状态：0=进行中 1=已结束',
  creator_id   BIGINT      NOT NULL COMMENT '发起人ID',
  start_time   DATETIME    NOT NULL COMMENT '开始时间',
  end_time     DATETIME    DEFAULT NULL COMMENT '结束时间',
  tenant_id    BIGINT      NOT NULL DEFAULT 0 COMMENT '租户ID',
  INDEX idx_session (session_id),
  INDEX idx_tenant_status (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IM视频会议表';

-- -----------------------------------------------------------
-- 5. 会议参会人表（二期，先建表预留）
-- -----------------------------------------------------------
CREATE TABLE im_meeting_participant (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  meeting_id   BIGINT      NOT NULL COMMENT '会议ID',
  user_id      BIGINT      NOT NULL COMMENT '参会人用户ID',
  user_name    VARCHAR(100) DEFAULT NULL COMMENT '参会人姓名',
  role         VARCHAR(20) DEFAULT 'participant' COMMENT '角色：host/participant',
  join_time    DATETIME    DEFAULT NULL COMMENT '加入时间',
  leave_time   DATETIME    DEFAULT NULL COMMENT '离开时间',
  tenant_id    BIGINT      NOT NULL DEFAULT 0 COMMENT '租户ID',
  INDEX idx_meeting (meeting_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IM会议参会人表';

-- -----------------------------------------------------------
-- 6. AI Bot 配置表（二期，先建表预留）
-- -----------------------------------------------------------
CREATE TABLE im_bot_config (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  bot_name      VARCHAR(100) NOT NULL COMMENT 'Bot显示名称',
  avatar        VARCHAR(500) DEFAULT NULL COMMENT 'Bot头像',
  provider      VARCHAR(30)  NOT NULL COMMENT '大模型提供者：qwen/wenxin/spark/deepseek/zhipu',
  model         VARCHAR(50)  NOT NULL COMMENT '具体模型名：qwen-turbo/ernie-4.0-8k 等',
  api_key       VARCHAR(500) NOT NULL COMMENT 'API Key（加密存储）',
  system_prompt TEXT         DEFAULT NULL COMMENT '系统提示词（角色设定）',
  max_context   INT          DEFAULT 10 COMMENT '上下文消息数量',
  enabled       TINYINT      DEFAULT 1 COMMENT '是否启用：0=禁用 1=启用',
  tenant_id     BIGINT       NOT NULL DEFAULT 0 COMMENT '租户ID',
  create_time   DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_time   DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IM智能体Bot配置表';


-- -----------------------------------------------------------
-- 7. 群聊增强 - 群公告 + 禁言 + 引用 + @提醒
-- -----------------------------------------------------------

-- im_session 增加群公告字段
-- ALTER TABLE im_session ADD COLUMN notice VARCHAR(500) DEFAULT NULL COMMENT '群公告' AFTER avatar;

-- im_session_member 增加禁言截止时间
-- ALTER TABLE im_session_member ADD COLUMN mute_until DATETIME DEFAULT NULL COMMENT '禁言截止时间（null=未禁言）' AFTER role;

-- im_message 增加引用回复字段
-- ALTER TABLE im_message ADD COLUMN reply_msg_id BIGINT DEFAULT NULL COMMENT '引用的消息ID（回复消息）' AFTER extra;

-- @提醒表（含"需要回复"状态，类似钉钉 DING 功能）
CREATE TABLE IF NOT EXISTS im_message_at (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  message_id   BIGINT      NOT NULL COMMENT '消息ID',
  session_id   BIGINT      NOT NULL COMMENT '会话ID',
  at_user_id   BIGINT      NOT NULL COMMENT '被@的用户ID',
  at_user_name VARCHAR(100) DEFAULT NULL COMMENT '被@的用户名',
  at_type      VARCHAR(10) NOT NULL DEFAULT 'normal' COMMENT '@类型：normal=普通@, reply_required=需要回复',
  replied      TINYINT     NOT NULL DEFAULT 0 COMMENT '是否已回复：0=未回复 1=已回复',
  reply_msg_id BIGINT      DEFAULT NULL COMMENT '回复的消息ID（replied=1时填入）',
  create_time  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  tenant_id    BIGINT      NOT NULL DEFAULT 0 COMMENT '租户ID',
  INDEX idx_session_user (session_id, at_user_id),
  INDEX idx_message (message_id),
  INDEX idx_user_unreplied (at_user_id, tenant_id, replied, at_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IM消息@提醒表';
