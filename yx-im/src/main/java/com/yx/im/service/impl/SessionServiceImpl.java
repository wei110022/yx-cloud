package com.yx.im.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.yx.im.common.exception.BusinessException;
import com.yx.im.domain.dto.*;
import com.yx.im.domain.vo.MemberVO;
import com.yx.im.domain.vo.SessionDetailVO;
import com.yx.im.domain.vo.SessionVO;
import com.yx.im.entity.ImMessage;
import com.yx.im.entity.ImSession;
import com.yx.im.entity.ImSessionMember;
import com.yx.im.mapper.ImMessageMapper;
import com.yx.im.mapper.ImSessionMapper;
import com.yx.im.mapper.ImSessionMemberMapper;
import com.yx.im.service.SessionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 会话服务实现
 *
 * @author Yx
 */
@Service
public class SessionServiceImpl implements SessionService
{
    private static final Logger log = LoggerFactory.getLogger(SessionServiceImpl.class);

    private final ImSessionMapper sessionMapper;
    private final ImSessionMemberMapper memberMapper;
    private final ImMessageMapper messageMapper;

    public SessionServiceImpl(ImSessionMapper sessionMapper,
                              ImSessionMemberMapper memberMapper,
                              ImMessageMapper messageMapper)
    {
        this.sessionMapper = sessionMapper;
        this.memberMapper = memberMapper;
        this.messageMapper = messageMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ImSession createSingleSession(Long currentUserId, String currentUserName, Long tenantId,
                                         CreateSingleSessionDTO dto)
    {
        Long existSessionId = memberMapper.findSingleSessionId(currentUserId, dto.getTargetUserId(), tenantId);
        if (existSessionId != null)
        {
            return sessionMapper.selectById(existSessionId);
        }

        ImSession session = new ImSession();
        session.setSessionType("single");
        session.setOwnerId(currentUserId);
        session.setTenantId(tenantId);
        session.setCreateTime(LocalDateTime.now());
        session.setUpdateTime(LocalDateTime.now());
        sessionMapper.insert(session);

        addMemberRecord(session.getId(), currentUserId, currentUserName, "owner", tenantId);
        addMemberRecord(session.getId(), dto.getTargetUserId(), dto.getTargetUserName(), "member", tenantId);

        return session;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ImSession createGroupSession(Long currentUserId, String currentUserName, Long tenantId,
                                        CreateGroupSessionDTO dto)
    {
        ImSession session = new ImSession();
        session.setSessionType("group");
        session.setName(dto.getName());
        session.setOwnerId(currentUserId);
        session.setTenantId(tenantId);
        session.setCreateTime(LocalDateTime.now());
        session.setUpdateTime(LocalDateTime.now());
        sessionMapper.insert(session);

        addMemberRecord(session.getId(), currentUserId, currentUserName, "owner", tenantId);

        for (CreateGroupSessionDTO.MemberInfo memberInfo : dto.getMembers())
        {
            if (!memberInfo.getUserId().equals(currentUserId))
            {
                addMemberRecord(session.getId(), memberInfo.getUserId(), memberInfo.getUserName(), "member", tenantId);
            }
        }

        return session;
    }

    @Override
    public List<SessionVO> listMySessions(Long currentUserId, Long tenantId)
    {
        LambdaQueryWrapper<ImSessionMember> memberQuery = new LambdaQueryWrapper<>();
        memberQuery.eq(ImSessionMember::getMemberId, currentUserId)
                   .eq(ImSessionMember::getTenantId, tenantId);
        List<ImSessionMember> myMemberships = memberMapper.selectList(memberQuery);

        if (myMemberships.isEmpty())
        {
            return new ArrayList<>();
        }

        List<SessionVO> result = new ArrayList<>(myMemberships.size());
        for (ImSessionMember membership : myMemberships)
        {
            ImSession session = sessionMapper.selectById(membership.getSessionId());
            if (session == null)
            {
                continue;
            }

            SessionVO vo = new SessionVO();
            vo.setId(session.getId());
            vo.setSessionType(session.getSessionType());
            vo.setName(session.getName());
            vo.setAvatar(session.getAvatar());
            vo.setOwnerId(session.getOwnerId());

            if ("single".equals(session.getSessionType()) && (session.getName() == null || session.getName().isEmpty()))
            {
                LambdaQueryWrapper<ImSessionMember> otherQuery = new LambdaQueryWrapper<>();
                otherQuery.eq(ImSessionMember::getSessionId, session.getId())
                          .eq(ImSessionMember::getTenantId, tenantId)
                          .ne(ImSessionMember::getMemberId, currentUserId)
                          .last("LIMIT 1");
                ImSessionMember other = memberMapper.selectOne(otherQuery);
                if (other != null)
                {
                    vo.setName(other.getMemberName());
                }
            }
            vo.setCreateTime(session.getCreateTime());
            vo.setUpdateTime(session.getUpdateTime());

            LambdaQueryWrapper<ImMessage> msgQuery = new LambdaQueryWrapper<>();
            msgQuery.eq(ImMessage::getSessionId, session.getId())
                    .eq(ImMessage::getTenantId, tenantId)
                    .orderByDesc(ImMessage::getId)
                    .last("LIMIT 1");
            ImMessage lastMsg = messageMapper.selectOne(msgQuery);
            if (lastMsg != null)
            {
                vo.setLastMessage(lastMsg.getContent());
                vo.setLastMessageTime(lastMsg.getCreateTime());
                vo.setLastContentType(lastMsg.getContentType());
            }

            Long lastReadMsgId = membership.getLastReadMsgId() != null ? membership.getLastReadMsgId() : 0L;
            Long unreadCount = messageMapper.countUnread(session.getId(), tenantId, lastReadMsgId);
            vo.setUnreadCount(unreadCount);

            LambdaQueryWrapper<ImSessionMember> memberCountQuery = new LambdaQueryWrapper<>();
            memberCountQuery.eq(ImSessionMember::getSessionId, session.getId())
                            .eq(ImSessionMember::getTenantId, tenantId);
            vo.setMemberCount(Math.toIntExact(memberMapper.selectCount(memberCountQuery)));

            result.add(vo);
        }

        result.sort((a, b) ->
        {
            LocalDateTime timeA = a.getLastMessageTime();
            LocalDateTime timeB = b.getLastMessageTime();
            if (timeA == null && timeB == null) { return 0; }
            if (timeA == null) { return 1; }
            if (timeB == null) { return -1; }
            return timeB.compareTo(timeA);
        });

        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addMembers(Long sessionId, Long currentUserId, Long tenantId, AddMemberDTO dto)
    {
        checkAdminOrOwner(sessionId, currentUserId, tenantId);

        for (CreateGroupSessionDTO.MemberInfo member : dto.getMembers())
        {
            LambdaQueryWrapper<ImSessionMember> checkQuery = new LambdaQueryWrapper<>();
            checkQuery.eq(ImSessionMember::getSessionId, sessionId)
                      .eq(ImSessionMember::getMemberId, member.getUserId())
                      .eq(ImSessionMember::getTenantId, tenantId);
            if (memberMapper.selectCount(checkQuery) == 0)
            {
                addMemberRecord(sessionId, member.getUserId(), member.getUserName(), "member", tenantId);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeMember(Long sessionId, Long memberId, Long currentUserId, Long tenantId)
    {
        checkAdminOrOwner(sessionId, currentUserId, tenantId);

        ImSession session = getSessionInTenant(sessionId, tenantId);
        if (session == null)
        {
            throw new BusinessException("会话不存在");
        }
        if (memberId.equals(session.getOwnerId()))
        {
            throw new BusinessException("不能移除群主");
        }

        LambdaQueryWrapper<ImSessionMember> query = new LambdaQueryWrapper<>();
        query.eq(ImSessionMember::getSessionId, sessionId)
             .eq(ImSessionMember::getMemberId, memberId)
             .eq(ImSessionMember::getTenantId, tenantId);
        memberMapper.delete(query);
    }

    @Override
    public SessionDetailVO getSessionDetail(Long sessionId, Long currentUserId, Long tenantId)
    {
        ImSession session = getSessionInTenant(sessionId, tenantId);
        if (session == null)
        {
            return null;
        }
        checkMember(sessionId, currentUserId, tenantId);

        SessionDetailVO vo = new SessionDetailVO();
        vo.setId(session.getId());
        vo.setSessionType(session.getSessionType());
        vo.setName(session.getName());
        vo.setAvatar(session.getAvatar());
        vo.setNotice(session.getNotice());
        vo.setOwnerId(session.getOwnerId());
        vo.setCreateTime(session.getCreateTime());
        vo.setUpdateTime(session.getUpdateTime());

        List<MemberVO> members = listMembers(sessionId, tenantId);
        vo.setMembers(members);
        vo.setMemberCount(members.size());

        for (MemberVO m : members)
        {
            if ("owner".equals(m.getRole()))
            {
                vo.setOwnerName(m.getMemberName());
                break;
            }
        }

        return vo;
    }

    @Override
    public List<MemberVO> getMembers(Long sessionId, Long currentUserId, Long tenantId)
    {
        checkMember(sessionId, currentUserId, tenantId);
        return listMembers(sessionId, tenantId);
    }

    private List<MemberVO> listMembers(Long sessionId, Long tenantId)
    {
        LambdaQueryWrapper<ImSessionMember> query = new LambdaQueryWrapper<>();
        query.eq(ImSessionMember::getSessionId, sessionId)
             .eq(ImSessionMember::getTenantId, tenantId)
             .orderByAsc(ImSessionMember::getJoinTime);
        List<ImSessionMember> memberList = memberMapper.selectList(query);

        List<MemberVO> result = new ArrayList<>(memberList.size());
        for (ImSessionMember m : memberList)
        {
            MemberVO vo = new MemberVO();
            vo.setId(m.getId());
            vo.setMemberId(m.getMemberId());
            vo.setMemberName(m.getMemberName());
            vo.setMemberType(m.getMemberType());
            vo.setRole(m.getRole());
            vo.setMuteUntil(m.getMuteUntil());
            vo.setJoinTime(m.getJoinTime());
            result.add(vo);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateGroupName(Long sessionId, Long currentUserId, Long tenantId, UpdateGroupNameDTO dto)
    {
        checkAdminOrOwner(sessionId, currentUserId, tenantId);

        LambdaUpdateWrapper<ImSession> update = new LambdaUpdateWrapper<>();
        update.eq(ImSession::getId, sessionId)
              .eq(ImSession::getTenantId, tenantId)
              .set(ImSession::getName, dto.getName())
              .set(ImSession::getUpdateTime, LocalDateTime.now());
        sessionMapper.update(null, update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateNotice(Long sessionId, Long currentUserId, Long tenantId, UpdateNoticeDTO dto)
    {
        checkAdminOrOwner(sessionId, currentUserId, tenantId);

        LambdaUpdateWrapper<ImSession> update = new LambdaUpdateWrapper<>();
        update.eq(ImSession::getId, sessionId)
              .eq(ImSession::getTenantId, tenantId)
              .set(ImSession::getNotice, dto.getNotice())
              .set(ImSession::getUpdateTime, LocalDateTime.now());
        sessionMapper.update(null, update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void quitGroup(Long sessionId, Long currentUserId, Long tenantId)
    {
        ImSession session = getSessionInTenant(sessionId, tenantId);
        if (session == null)
        {
            throw new BusinessException("会话不存在");
        }
        if (currentUserId.equals(session.getOwnerId()))
        {
            throw new BusinessException("群主不能退出群聊，请先转让群主或解散群聊");
        }

        LambdaQueryWrapper<ImSessionMember> query = new LambdaQueryWrapper<>();
        query.eq(ImSessionMember::getSessionId, sessionId)
             .eq(ImSessionMember::getMemberId, currentUserId)
             .eq(ImSessionMember::getTenantId, tenantId);
        memberMapper.delete(query);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void dissolveGroup(Long sessionId, Long currentUserId, Long tenantId)
    {
        ImSession session = getSessionInTenant(sessionId, tenantId);
        if (session == null)
        {
            throw new BusinessException("会话不存在");
        }
        if (!currentUserId.equals(session.getOwnerId()))
        {
            throw new BusinessException("仅群主可以解散群聊");
        }

        LambdaQueryWrapper<ImSessionMember> memberQuery = new LambdaQueryWrapper<>();
        memberQuery.eq(ImSessionMember::getSessionId, sessionId)
                   .eq(ImSessionMember::getTenantId, tenantId);
        memberMapper.delete(memberQuery);

        LambdaQueryWrapper<ImSession> sessionDel = new LambdaQueryWrapper<>();
        sessionDel.eq(ImSession::getId, sessionId)
                  .eq(ImSession::getTenantId, tenantId);
        sessionMapper.delete(sessionDel);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void transferOwner(Long sessionId, Long currentUserId, Long tenantId, TransferOwnerDTO dto)
    {
        ImSession session = getSessionInTenant(sessionId, tenantId);
        if (session == null)
        {
            throw new BusinessException("会话不存在");
        }
        if (!currentUserId.equals(session.getOwnerId()))
        {
            throw new BusinessException("仅群主可以转让群主");
        }

        LambdaQueryWrapper<ImSessionMember> targetQuery = new LambdaQueryWrapper<>();
        targetQuery.eq(ImSessionMember::getSessionId, sessionId)
                   .eq(ImSessionMember::getMemberId, dto.getTargetUserId())
                   .eq(ImSessionMember::getTenantId, tenantId);
        ImSessionMember targetMember = memberMapper.selectOne(targetQuery);
        if (targetMember == null)
        {
            throw new BusinessException("目标用户不是群成员");
        }

        LambdaUpdateWrapper<ImSessionMember> ownerUpdate = new LambdaUpdateWrapper<>();
        ownerUpdate.eq(ImSessionMember::getSessionId, sessionId)
                   .eq(ImSessionMember::getMemberId, currentUserId)
                   .eq(ImSessionMember::getTenantId, tenantId)
                   .set(ImSessionMember::getRole, "member");
        memberMapper.update(null, ownerUpdate);

        LambdaUpdateWrapper<ImSessionMember> targetUpdate = new LambdaUpdateWrapper<>();
        targetUpdate.eq(ImSessionMember::getSessionId, sessionId)
                    .eq(ImSessionMember::getMemberId, dto.getTargetUserId())
                    .eq(ImSessionMember::getTenantId, tenantId)
                    .set(ImSessionMember::getRole, "owner");
        memberMapper.update(null, targetUpdate);

        LambdaUpdateWrapper<ImSession> sessionUpdate = new LambdaUpdateWrapper<>();
        sessionUpdate.eq(ImSession::getId, sessionId)
                     .eq(ImSession::getTenantId, tenantId)
                     .set(ImSession::getOwnerId, dto.getTargetUserId())
                     .set(ImSession::getUpdateTime, LocalDateTime.now());
        sessionMapper.update(null, sessionUpdate);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMemberRole(Long sessionId, Long memberId, Long currentUserId, Long tenantId,
                                 UpdateMemberRoleDTO dto)
    {
        ImSession session = getSessionInTenant(sessionId, tenantId);
        if (session == null)
        {
            throw new BusinessException("会话不存在");
        }
        if (!currentUserId.equals(session.getOwnerId()))
        {
            throw new BusinessException("仅群主可以设置管理员");
        }
        if (!"admin".equals(dto.getRole()) && !"member".equals(dto.getRole()))
        {
            throw new BusinessException("角色只能是 admin 或 member");
        }

        LambdaUpdateWrapper<ImSessionMember> update = new LambdaUpdateWrapper<>();
        update.eq(ImSessionMember::getSessionId, sessionId)
              .eq(ImSessionMember::getMemberId, memberId)
              .eq(ImSessionMember::getTenantId, tenantId)
              .set(ImSessionMember::getRole, dto.getRole());
        memberMapper.update(null, update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void muteMember(Long sessionId, Long currentUserId, Long tenantId, MuteMemberDTO dto)
    {
        checkAdminOrOwner(sessionId, currentUserId, tenantId);

        LocalDateTime muteUntil = null;
        if (dto.getDuration() != null && dto.getDuration() > 0)
        {
            muteUntil = LocalDateTime.now().plusMinutes(dto.getDuration());
        }

        LambdaUpdateWrapper<ImSessionMember> update = new LambdaUpdateWrapper<>();
        update.eq(ImSessionMember::getSessionId, sessionId)
              .eq(ImSessionMember::getMemberId, dto.getMemberId())
              .eq(ImSessionMember::getTenantId, tenantId)
              .set(ImSessionMember::getMuteUntil, muteUntil);
        memberMapper.update(null, update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMemberNickname(Long sessionId, Long currentUserId, Long tenantId, UpdateMemberNicknameDTO dto)
    {
        checkMember(sessionId, currentUserId, tenantId);

        LambdaUpdateWrapper<ImSessionMember> update = new LambdaUpdateWrapper<>();
        update.eq(ImSessionMember::getSessionId, sessionId)
              .eq(ImSessionMember::getMemberId, currentUserId)
              .eq(ImSessionMember::getTenantId, tenantId)
              .set(ImSessionMember::getMemberName, dto.getNickname());
        memberMapper.update(null, update);
    }

    private ImSession getSessionInTenant(Long sessionId, Long tenantId)
    {
        LambdaQueryWrapper<ImSession> query = new LambdaQueryWrapper<>();
        query.eq(ImSession::getId, sessionId)
             .eq(ImSession::getTenantId, tenantId);
        return sessionMapper.selectOne(query);
    }

    private void checkMember(Long sessionId, Long currentUserId, Long tenantId)
    {
        LambdaQueryWrapper<ImSessionMember> query = new LambdaQueryWrapper<>();
        query.eq(ImSessionMember::getSessionId, sessionId)
             .eq(ImSessionMember::getMemberId, currentUserId)
             .eq(ImSessionMember::getTenantId, tenantId);
        if (memberMapper.selectCount(query) == 0)
        {
            throw new BusinessException("您不是该会话成员，无权访问");
        }
    }

    private void checkAdminOrOwner(Long sessionId, Long currentUserId, Long tenantId)
    {
        LambdaQueryWrapper<ImSessionMember> query = new LambdaQueryWrapper<>();
        query.eq(ImSessionMember::getSessionId, sessionId)
             .eq(ImSessionMember::getMemberId, currentUserId)
             .eq(ImSessionMember::getTenantId, tenantId);
        ImSessionMember member = memberMapper.selectOne(query);
        if (member == null)
        {
            throw new BusinessException("您不是该群成员");
        }
        if (!"owner".equals(member.getRole()) && !"admin".equals(member.getRole()))
        {
            throw new BusinessException("仅群主或管理员可执行此操作");
        }
    }

    private void addMemberRecord(Long sessionId, Long userId, String userName, String role, Long tenantId)
    {
        ImSessionMember member = new ImSessionMember();
        member.setSessionId(sessionId);
        member.setMemberType("user");
        member.setMemberId(userId);
        member.setMemberName(userName);
        member.setRole(role);
        member.setLastReadMsgId(0L);
        member.setJoinTime(LocalDateTime.now());
        member.setTenantId(tenantId);
        memberMapper.insert(member);
    }
}