package com.yx.im.service;

import com.yx.im.domain.dto.*;
import com.yx.im.domain.vo.MemberVO;
import com.yx.im.domain.vo.SessionDetailVO;
import com.yx.im.domain.vo.SessionVO;
import com.yx.im.entity.ImSession;
import java.util.List;

/**
 * 会话服务
 *
 * @author Yx
 */
public interface SessionService
{
    /**
     * 创建/复用单聊会话
     */
    ImSession createSingleSession(Long currentUserId, String currentUserName, Long tenantId,
                                  CreateSingleSessionDTO dto);

    /**
     * 创建群聊会话
     */
    ImSession createGroupSession(Long currentUserId, String currentUserName, Long tenantId,
                                 CreateGroupSessionDTO dto);

    /**
     * 我的会话列表（按最近消息时间倒序，含未读数）
     */
    List<SessionVO> listMySessions(Long currentUserId, Long tenantId);

    /**
     * 添加成员（仅群主/管理员）
     */
    void addMembers(Long sessionId, Long currentUserId, Long tenantId, AddMemberDTO dto);

    /**
     * 移除成员（仅群主/管理员）
     */
    void removeMember(Long sessionId, Long memberId, Long currentUserId, Long tenantId);

    /**
     * 获取群详情（含成员列表，仅群成员可查）
     */
    SessionDetailVO getSessionDetail(Long sessionId, Long currentUserId, Long tenantId);

    /**
     * 获取群成员列表（仅群成员可查）
     */
    List<MemberVO> getMembers(Long sessionId, Long currentUserId, Long tenantId);

    /**
     * 修改群名
     */
    void updateGroupName(Long sessionId, Long currentUserId, Long tenantId, UpdateGroupNameDTO dto);

    /**
     * 修改群公告
     */
    void updateNotice(Long sessionId, Long currentUserId, Long tenantId, UpdateNoticeDTO dto);

    /**
     * 退出群聊
     */
    void quitGroup(Long sessionId, Long currentUserId, Long tenantId);

    /**
     * 解散群聊
     */
    void dissolveGroup(Long sessionId, Long currentUserId, Long tenantId);

    /**
     * 转让群主
     */
    void transferOwner(Long sessionId, Long currentUserId, Long tenantId, TransferOwnerDTO dto);

    /**
     * 设置/取消管理员
     */
    void updateMemberRole(Long sessionId, Long memberId, Long currentUserId, Long tenantId, UpdateMemberRoleDTO dto);

    /**
     * 禁言/解除禁言
     */
    void muteMember(Long sessionId, Long currentUserId, Long tenantId, MuteMemberDTO dto);

    /**
     * 修改本人在该群内的昵称
     */
    void updateMemberNickname(Long sessionId, Long currentUserId, Long tenantId, UpdateMemberNicknameDTO dto);
}
