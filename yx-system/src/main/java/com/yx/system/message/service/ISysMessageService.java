package com.yx.system.message.service;

import java.util.List;
import com.yx.system.message.domain.SysMessage;

/**
 * 系统消息 服务层
 *
 * @author YX
 */
public interface ISysMessageService
{
    /**
     * 查询消息列表
     *
     * @param query 查询条件（receiverId 必填，msgType 和 isRead 可选）
     * @return 消息集合
     */
    public List<SysMessage> selectMessageList(SysMessage query);

    /**
     * 统计未读消息数量
     *
     * @param receiverId 接收人ID
     * @return 未读消息数量
     */
    public int countUnread(Long receiverId);

    /**
     * 标记单条消息已读
     *
     * @param id 消息ID
     * @param receiverId 接收人ID
     * @return 结果
     */
    public int markRead(Long id, Long receiverId);

    /**
     * 标记所有消息已读
     *
     * @param receiverId 接收人ID
     * @return 结果
     */
    public int markAllRead(Long receiverId);

    /**
     * 批量删除消息（仅限当前用户的消息）
     *
     * @param ids 消息ID数组
     * @param receiverId 接收人ID
     * @return 结果
     */
    public int deleteByIds(Long[] ids, Long receiverId);

    /**
     * 新增消息
     *
     * @param message 消息信息
     * @return 结果
     */
    public int insertMessage(SysMessage message);

    /**
     * 批量新增消息
     *
     * @param messages 消息列表
     * @return 结果
     */
    public int batchInsertMessage(List<SysMessage> messages);
}
