package com.yx.im.controller;

import com.yx.im.common.web.controller.BaseController;
import com.yx.im.common.web.domain.AjaxResult;
import com.yx.im.domain.dto.*;
import com.yx.im.domain.vo.MemberVO;
import com.yx.im.domain.vo.SessionDetailVO;
import com.yx.im.domain.vo.SessionVO;
import com.yx.im.entity.ImSession;
import com.yx.im.feign.SystemFeignClient;
import com.yx.im.service.SessionService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/**
 * 会话管理
 *
 * @author Yx
 */
@RestController
@RequestMapping("/session")
public class SessionController extends BaseController
{
    private final SessionService sessionService;
    private final SystemFeignClient systemFeignClient;

    public SessionController(SessionService sessionService, SystemFeignClient systemFeignClient)
    {
        this.sessionService = sessionService;
        this.systemFeignClient = systemFeignClient;
    }

    /**
     * 创建/复用单聊会话
     */
    @PostMapping("/single")
    public AjaxResult createSingle(@Valid @RequestBody CreateSingleSessionDTO dto)
    {
        Long userId = getCurrentUserId();
        String username = getCurrentUsername();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        ImSession session = sessionService.createSingleSession(userId, username, tenantId, dto);
        return success(session);
    }

    /**
     * 创建群聊会话
     */
    @PostMapping("/group")
    public AjaxResult createGroup(@Valid @RequestBody CreateGroupSessionDTO dto)
    {
        Long userId = getCurrentUserId();
        String username = getCurrentUsername();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        ImSession session = sessionService.createGroupSession(userId, username, tenantId, dto);
        return success(session);
    }

    /**
     * 我的会话列表（按最近消息时间倒序，含未读数）
     */
    @GetMapping("/list")
    public AjaxResult list()
    {
        Long userId = getCurrentUserId();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        List<SessionVO> sessions = sessionService.listMySessions(userId, tenantId);
        return success(sessions);
    }

    /**
     * 群详情（含成员列表）
     */
    @GetMapping("/{id}/detail")
    public AjaxResult detail(@PathVariable Long id)
    {
        Long userId = getCurrentUserId();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        SessionDetailVO detail = sessionService.getSessionDetail(id, userId, tenantId);
        if (detail == null)
        {
            return error("会话不存在");
        }
        return success(detail);
    }

    /**
     * 群成员列表
     */
    @GetMapping("/{id}/members")
    public AjaxResult members(@PathVariable Long id)
    {
        Long userId = getCurrentUserId();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        List<MemberVO> members = sessionService.getMembers(id, userId, tenantId);
        return success(members);
    }

    /**
     * 添加成员
     */
    @PostMapping("/{id}/members")
    public AjaxResult addMembers(@PathVariable Long id, @Valid @RequestBody AddMemberDTO dto)
    {
        Long userId = getCurrentUserId();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        sessionService.addMembers(id, userId, tenantId, dto);
        return success();
    }

    /**
     * 移除成员
     */
    @DeleteMapping("/{id}/members/{memberId}")
    public AjaxResult removeMember(@PathVariable Long id, @PathVariable Long memberId)
    {
        Long userId = getCurrentUserId();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        sessionService.removeMember(id, memberId, userId, tenantId);
        return success();
    }

    /**
     * 修改群名
     */
    @PutMapping("/{id}/name")
    public AjaxResult updateName(@PathVariable Long id, @Valid @RequestBody UpdateGroupNameDTO dto)
    {
        Long userId = getCurrentUserId();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        sessionService.updateGroupName(id, userId, tenantId, dto);
        return success();
    }

    /**
     * 修改群公告
     */
    @PutMapping("/{id}/notice")
    public AjaxResult updateNotice(@PathVariable Long id, @Valid @RequestBody UpdateNoticeDTO dto)
    {
        Long userId = getCurrentUserId();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        sessionService.updateNotice(id, userId, tenantId, dto);
        return success();
    }

    /**
     * 退出群聊
     */
    @PostMapping("/{id}/quit")
    public AjaxResult quit(@PathVariable Long id)
    {
        Long userId = getCurrentUserId();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        sessionService.quitGroup(id, userId, tenantId);
        return success();
    }

    /**
     * 解散群聊
     */
    @DeleteMapping("/{id}")
    public AjaxResult dissolve(@PathVariable Long id)
    {
        Long userId = getCurrentUserId();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        sessionService.dissolveGroup(id, userId, tenantId);
        return success();
    }

    /**
     * 转让群主
     */
    @PutMapping("/{id}/transfer")
    public AjaxResult transfer(@PathVariable Long id, @Valid @RequestBody TransferOwnerDTO dto)
    {
        Long userId = getCurrentUserId();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        sessionService.transferOwner(id, userId, tenantId, dto);
        return success();
    }

    /**
     * 设置/取消管理员
     */
    @PutMapping("/{id}/members/{memberId}/role")
    public AjaxResult updateMemberRole(@PathVariable Long id, @PathVariable Long memberId,
                                       @Valid @RequestBody UpdateMemberRoleDTO dto)
    {
        Long userId = getCurrentUserId();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        sessionService.updateMemberRole(id, memberId, userId, tenantId, dto);
        return success();
    }

    /**
     * 禁言/解除禁言
     */
    @PostMapping("/{id}/mute")
    public AjaxResult mute(@PathVariable Long id, @Valid @RequestBody MuteMemberDTO dto)
    {
        Long userId = getCurrentUserId();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        sessionService.muteMember(id, userId, tenantId, dto);
        return success();
    }

    /**
     * 修改本人在该群内的昵称
     */
    @PutMapping("/{id}/nickname")
    public AjaxResult updateNickname(@PathVariable Long id, @Valid @RequestBody UpdateMemberNicknameDTO dto)
    {
        Long userId = getCurrentUserId();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        sessionService.updateMemberNickname(id, userId, tenantId, dto);
        return success();
    }

    // ==================== 组织架构选人（Feign 调 yx-system） ====================

    /**
     * 获取部门树（发起群聊时选人用）
     */
    @GetMapping("/org/deptTree")
    public AjaxResult deptTree()
    {
        return systemFeignClient.getDeptTree();
    }

    /**
     * 按部门获取用户列表（发起群聊时选人用）
     */
    @GetMapping("/org/users")
    public AjaxResult usersByDept(@RequestParam Long deptId)
    {
        return systemFeignClient.listUsersByDept(deptId);
    }
}
