package com.yx.im.service;

import com.yx.im.domain.dto.ReadMessageDTO;
import com.yx.im.domain.dto.SendMessageDTO;
import com.yx.im.domain.vo.AtMessageVO;
import com.yx.im.entity.ImMessage;
import java.util.List;

/**
 * 消息服务
 *
 * @author Yx
 */
public interface MessageService
{
    /**
     * 发送消息（持久化 + WebSocket 推送 + @提醒记录）
     */
    ImMessage sendMessage(Long senderId, String senderName, Long tenantId, SendMessageDTO dto);

    /**
     * 会话消息历史（游标翻页，按 id 向前）
     *
     * @param sessionId 会话ID
     * @param tenantId  租户ID
     * @param beforeId  游标：取这个id之前的消息（null表示最新）
     * @param size      每页大小
     * @return 消息列表
     */
    List<ImMessage> getHistory(Long sessionId, Long tenantId, Long beforeId, Integer size);

    /**
     * 标记已读
     */
    void markRead(Long userId, Long tenantId, ReadMessageDTO dto);

    /**
     * 查询我被@的消息列表
     *
     * @param userId   当前用户ID
     * @param tenantId 租户ID
     * @param onlyUnreplied 是否只返回未回复的 reply_required 类型
     * @return @消息列表
     */
    List<AtMessageVO> listMyAtMessages(Long userId, Long tenantId, boolean onlyUnreplied);

    /**
     * 查询某个会话中我被@的未读数
     */
    Long countSessionAtUnread(Long sessionId, Long userId, Long tenantId);

    /**
     * 撤回消息（2分钟内自己发的消息可撤回，撤回后广播通知所有会话成员）
     *
     * @param messageId 消息ID
     * @param userId    当前操作用户ID
     * @param tenantId  租户ID
     */
    void recallMessage(Long messageId, Long userId, Long tenantId);

    /**
     * 在会话内搜索聊天记录（仅文本内容，按关键字匹配，最多返回50条，按时间倒序）
     *
     * @param sessionId 会话ID
     * @param userId    当前用户ID（用于校验是否为会话成员）
     * @param tenantId  租户ID
     * @param keyword   搜索关键字
     * @return 匹配的消息列表
     */
    List<ImMessage> searchMessages(Long sessionId, Long userId, Long tenantId, String keyword);
}
