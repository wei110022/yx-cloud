package com.yx.im.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yx.im.entity.ImSessionMember;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;

/**
 * 会话成员 Mapper
 *
 * @author Yx
 */
@Mapper
public interface ImSessionMemberMapper extends BaseMapper<ImSessionMember>
{
    /**
     * 查找两个用户之间已存在的单聊会话ID
     */
    @Select("SELECT sm1.session_id FROM im_session_member sm1 " +
            "INNER JOIN im_session_member sm2 ON sm1.session_id = sm2.session_id " +
            "INNER JOIN im_session s ON s.id = sm1.session_id " +
            "WHERE sm1.member_id = #{userId1} AND sm2.member_id = #{userId2} " +
            "AND sm1.tenant_id = #{tenantId} AND sm2.tenant_id = #{tenantId} " +
            "AND s.session_type = 'single' AND s.tenant_id = #{tenantId} " +
            "LIMIT 1")
    Long findSingleSessionId(@Param("userId1") Long userId1,
                             @Param("userId2") Long userId2,
                             @Param("tenantId") Long tenantId);
}
