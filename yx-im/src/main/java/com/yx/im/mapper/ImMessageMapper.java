package com.yx.im.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yx.im.entity.ImMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 消息 Mapper
 *
 * @author Yx
 */
@Mapper
public interface ImMessageMapper extends BaseMapper<ImMessage>
{
    /**
     * 获取会话最新一条消息ID
     */
    @Select("SELECT MAX(id) FROM im_message WHERE session_id = #{sessionId} AND tenant_id = #{tenantId}")
    Long getMaxMessageId(@Param("sessionId") Long sessionId, @Param("tenantId") Long tenantId);

    /**
     * 获取会话中某个位置之后的消息数（未读数）
     */
    @Select("SELECT COUNT(*) FROM im_message WHERE session_id = #{sessionId} " +
            "AND tenant_id = #{tenantId} AND id > #{lastReadMsgId}")
    Long countUnread(@Param("sessionId") Long sessionId,
                     @Param("tenantId") Long tenantId,
                     @Param("lastReadMsgId") Long lastReadMsgId);
}
