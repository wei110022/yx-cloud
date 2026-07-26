package com.yx.im.controller;

import com.yx.im.common.web.controller.BaseController;
import com.yx.im.common.web.domain.AjaxResult;
import com.yx.im.domain.dto.MomentCommentDTO;
import com.yx.im.domain.dto.PublishMomentDTO;
import com.yx.im.domain.vo.MomentVO;
import com.yx.im.entity.ImMoment;
import com.yx.im.entity.ImMomentComment;
import com.yx.im.service.MomentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/**
 * 讨论圈
 *
 * @author Yx
 */
@RestController
@RequestMapping("/moment")
public class MomentController extends BaseController
{
    private final MomentService momentService;

    public MomentController(MomentService momentService)
    {
        this.momentService = momentService;
    }

    /**
     * 发布动态
     */
    @PostMapping("/publish")
    public AjaxResult publish(@Valid @RequestBody PublishMomentDTO dto)
    {
        Long userId = getCurrentUserId();
        String userName = getCurrentUsername();
        Long deptId = getCurrentDeptId();
        String deptName = getCurrentDeptName();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        ImMoment moment = momentService.publish(userId, userName, deptId, deptName, tenantId, dto);
        return success(moment);
    }

    /**
     * 动态列表（分页）
     */
    @GetMapping("/list")
    public AjaxResult list(@RequestParam(defaultValue = "1") Integer pageNum,
                           @RequestParam(defaultValue = "10") Integer pageSize)
    {
        Long userId = getCurrentUserId();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        List<MomentVO> moments = momentService.listMoments(tenantId, userId, pageNum, pageSize);
        return success(moments);
    }

    /**
     * 点赞/取消点赞
     */
    @PostMapping("/{id}/like")
    public AjaxResult like(@PathVariable Long id)
    {
        Long userId = getCurrentUserId();
        String userName = getCurrentUsername();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        boolean liked = momentService.toggleLike(id, userId, userName, tenantId);
        return success(liked);
    }

    /**
     * 评论
     */
    @PostMapping("/comment")
    public AjaxResult comment(@Valid @RequestBody MomentCommentDTO dto)
    {
        Long userId = getCurrentUserId();
        String userName = getCurrentUsername();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        ImMomentComment comment = momentService.addComment(userId, userName, tenantId, dto);
        return success(comment);
    }

    /**
     * 获取动态评论列表
     */
    @GetMapping("/{id}/comments")
    public AjaxResult comments(@PathVariable Long id)
    {
        Long tenantId = getCurrentTenantId();
        List<ImMomentComment> comments = momentService.listComments(id, tenantId);
        return success(comments);
    }

    /**
     * 删除动态（仅本人可删）
     */
    @DeleteMapping("/{id}")
    public AjaxResult delete(@PathVariable Long id)
    {
        Long userId = getCurrentUserId();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        momentService.deleteMoment(id, userId, tenantId);
        return success();
    }
}
