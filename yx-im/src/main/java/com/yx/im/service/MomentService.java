package com.yx.im.service;

import com.yx.im.domain.dto.MomentCommentDTO;
import com.yx.im.domain.dto.PublishMomentDTO;
import com.yx.im.domain.vo.MomentVO;
import com.yx.im.entity.ImMoment;
import com.yx.im.entity.ImMomentComment;
import java.util.List;

/**
 * 讨论圈服务
 *
 * @author Yx
 */
public interface MomentService
{
    /**
     * 发布动态
     */
    ImMoment publish(Long userId, String userName, Long deptId, String deptName, Long tenantId, PublishMomentDTO dto);

    /**
     * 动态列表（分页，租户隔离）
     */
    List<MomentVO> listMoments(Long tenantId, Long currentUserId, int pageNum, int pageSize);

    /**
     * 点赞/取消点赞
     */
    boolean toggleLike(Long momentId, Long userId, String userName, Long tenantId);

    /**
     * 评论
     */
    ImMomentComment addComment(Long userId, String userName, Long tenantId, MomentCommentDTO dto);

    /**
     * 获取动态的评论列表
     */
    List<ImMomentComment> listComments(Long momentId, Long tenantId);

    /**
     * 删除动态（仅本人）
     */
    void deleteMoment(Long momentId, Long userId, Long tenantId);
}
