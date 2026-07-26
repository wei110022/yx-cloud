package com.yx.system.message.mapper;

import java.util.List;
import com.yx.system.message.domain.SysMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 系统消息 数据层
 *
 * @author YX
 */
@Mapper
public interface SysMessageMapper
{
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
     * @param list 消息列表
     * @return 结果
     */
    public int batchInsertMessage(@Param("list") List<SysMessage> list);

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
    public int countUnread(@Param("receiverId") Long receiverId);

    /**
     * 标记单条消息已读
     *
     * @param id 消息ID
     * @param receiverId 接收人ID
     * @return 结果
     */
    public int markRead(@Param("id") Long id, @Param("receiverId") Long receiverId);

    /**
     * 标记所有消息已读
     *
     * @param receiverId 接收人ID
     * @return 结果
     */
    public int markAllRead(@Param("receiverId") Long receiverId);

    /**
     * 批量删除消息
     *
     * @param ids 消息ID数组
     * @param receiverId 接收人ID
     * @return 结果
     */
    public int deleteByIds(@Param("ids") Long[] ids, @Param("receiverId") Long receiverId);
}
