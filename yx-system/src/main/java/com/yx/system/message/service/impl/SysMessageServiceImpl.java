package com.yx.system.message.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.yx.system.message.domain.SysMessage;
import com.yx.system.message.mapper.SysMessageMapper;
import com.yx.system.message.service.ISysMessageService;

/**
 * 系统消息 服务层实现
 *
 * @author YX
 */
@Service
public class SysMessageServiceImpl implements ISysMessageService
{
    @Autowired
    private SysMessageMapper sysMessageMapper;

    /**
     * 查询消息列表
     *
     * @param query 查询条件（receiverId 必填，msgType 和 isRead 可选）
     * @return 消息集合
     */
    @Override
    public List<SysMessage> selectMessageList(SysMessage query)
    {
        return sysMessageMapper.selectMessageList(query);
    }

    /**
     * 统计未读消息数量
     *
     * @param receiverId 接收人ID
     * @return 未读消息数量
     */
    @Override
    public int countUnread(Long receiverId)
    {
        return sysMessageMapper.countUnread(receiverId);
    }

    /**
     * 标记单条消息已读
     *
     * @param id 消息ID
     * @param receiverId 接收人ID
     * @return 结果
     */
    @Override
    public int markRead(Long id, Long receiverId)
    {
        return sysMessageMapper.markRead(id, receiverId);
    }

    /**
     * 标记所有消息已读
     *
     * @param receiverId 接收人ID
     * @return 结果
     */
    @Override
    public int markAllRead(Long receiverId)
    {
        return sysMessageMapper.markAllRead(receiverId);
    }

    /**
     * 批量删除消息（仅限当前用户的消息）
     *
     * @param ids 消息ID数组
     * @param receiverId 接收人ID
     * @return 结果
     */
    @Override
    public int deleteByIds(Long[] ids, Long receiverId)
    {
        return sysMessageMapper.deleteByIds(ids, receiverId);
    }

    /**
     * 新增消息
     *
     * @param message 消息信息
     * @return 结果
     */
    @Override
    public int insertMessage(SysMessage message)
    {
        return sysMessageMapper.insertMessage(message);
    }

    /**
     * 批量新增消息
     *
     * @param messages 消息列表
     * @return 结果
     */
    @Override
    public int batchInsertMessage(List<SysMessage> messages)
    {
        return sysMessageMapper.batchInsertMessage(messages);
    }
}
