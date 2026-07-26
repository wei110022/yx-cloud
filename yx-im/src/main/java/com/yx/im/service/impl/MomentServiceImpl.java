package com.yx.im.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yx.im.domain.dto.MomentCommentDTO;
import com.yx.im.domain.dto.PublishMomentDTO;
import com.yx.im.domain.vo.MomentVO;
import com.yx.im.entity.ImMoment;
import com.yx.im.entity.ImMomentComment;
import com.yx.im.entity.ImMomentLike;
import com.yx.im.mapper.ImMomentCommentMapper;
import com.yx.im.mapper.ImMomentLikeMapper;
import com.yx.im.mapper.ImMomentMapper;
import com.yx.im.service.MomentService;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 讨论圈服务实现
 *
 * @author Yx
 */
@Service
public class MomentServiceImpl implements MomentService
{
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final ImMomentMapper momentMapper;
    private final ImMomentCommentMapper commentMapper;
    private final ImMomentLikeMapper likeMapper;

    public MomentServiceImpl(ImMomentMapper momentMapper,
                             ImMomentCommentMapper commentMapper,
                             ImMomentLikeMapper likeMapper)
    {
        this.momentMapper = momentMapper;
        this.commentMapper = commentMapper;
        this.likeMapper = likeMapper;
    }

    @Override
    public ImMoment publish(Long userId, String userName, Long deptId,
                            String deptName, Long tenantId, PublishMomentDTO dto)
    {
        ImMoment moment = new ImMoment();
        moment.setUserId(userId);
        moment.setUserName(userName);
        moment.setDeptId(deptId);
        moment.setDeptName(deptName);
        moment.setContent(dto.getContent());
        moment.setTenantId(tenantId);
        moment.setLikeCount(0);
        moment.setCommentCount(0);
        if (dto.getImages() != null && !dto.getImages().isEmpty())
        {
            try
            {
                moment.setImages(MAPPER.writeValueAsString(dto.getImages()));
            }
            catch (Exception e)
            {
                moment.setImages("[]");
            }
        }
        momentMapper.insert(moment);
        return moment;
    }

    @Override
    public List<MomentVO> listMoments(Long tenantId, Long currentUserId, int pageNum, int pageSize)
    {
        int offset = (pageNum - 1) * pageSize;
        LambdaQueryWrapper<ImMoment> qw = new LambdaQueryWrapper<>();
        qw.eq(ImMoment::getTenantId, tenantId)
          .orderByDesc(ImMoment::getCreateTime)
          .last("LIMIT " + offset + "," + pageSize);

        List<ImMoment> moments = momentMapper.selectList(qw);
        if (moments.isEmpty())
        {
            return Collections.emptyList();
        }

        List<MomentVO> result = new ArrayList<>(moments.size());
        for (ImMoment m : moments)
        {
            MomentVO vo = new MomentVO();
            vo.setId(m.getId());
            vo.setUserId(m.getUserId());
            vo.setUserName(m.getUserName());
            vo.setDeptId(m.getDeptId());
            vo.setDeptName(m.getDeptName());
            vo.setContent(m.getContent());
            vo.setLikeCount(m.getLikeCount());
            vo.setCommentCount(m.getCommentCount());
            vo.setCreateTime(m.getCreateTime());

            // 解析图片
            if (m.getImages() != null)
            {
                try
                {
                    vo.setImages(MAPPER.readValue(m.getImages(), new TypeReference<List<String>>() {}));
                }
                catch (Exception e)
                {
                    vo.setImages(Collections.emptyList());
                }
            }
            else
            {
                vo.setImages(Collections.emptyList());
            }

            // 当前用户是否已点赞
            Long likeExists = likeMapper.selectCount(
                new LambdaQueryWrapper<ImMomentLike>()
                    .eq(ImMomentLike::getMomentId, m.getId())
                    .eq(ImMomentLike::getUserId, currentUserId)
                    .eq(ImMomentLike::getTenantId, tenantId)
            );
            vo.setLiked(likeExists > 0);

            // 点赞用户列表（最近5个）
            List<ImMomentLike> likes = likeMapper.selectList(
                new LambdaQueryWrapper<ImMomentLike>()
                    .eq(ImMomentLike::getMomentId, m.getId())
                    .eq(ImMomentLike::getTenantId, tenantId)
                    .orderByDesc(ImMomentLike::getCreateTime)
                    .last("LIMIT 5")
            );
            vo.setLikeUsers(likes.stream().map(ImMomentLike::getUserName).collect(Collectors.toList()));

            // 评论列表（最近10条）
            List<ImMomentComment> comments = commentMapper.selectList(
                new LambdaQueryWrapper<ImMomentComment>()
                    .eq(ImMomentComment::getMomentId, m.getId())
                    .eq(ImMomentComment::getTenantId, tenantId)
                    .orderByAsc(ImMomentComment::getCreateTime)
                    .last("LIMIT 10")
            );
            vo.setComments(comments);

            result.add(vo);
        }
        return result;
    }

    @Override
    public boolean toggleLike(Long momentId, Long userId, String userName, Long tenantId)
    {
        LambdaQueryWrapper<ImMomentLike> qw = new LambdaQueryWrapper<>();
        qw.eq(ImMomentLike::getMomentId, momentId)
          .eq(ImMomentLike::getUserId, userId)
          .eq(ImMomentLike::getTenantId, tenantId);

        ImMomentLike existing = likeMapper.selectOne(qw);
        if (existing != null)
        {
            likeMapper.deleteById(existing.getId());
            // 减少点赞数
            ImMoment moment = momentMapper.selectById(momentId);
            if (moment != null && moment.getLikeCount() > 0)
            {
                moment.setLikeCount(moment.getLikeCount() - 1);
                momentMapper.updateById(moment);
            }
            return false; // 取消点赞
        }
        else
        {
            ImMomentLike like = new ImMomentLike();
            like.setMomentId(momentId);
            like.setUserId(userId);
            like.setUserName(userName);
            like.setTenantId(tenantId);
            likeMapper.insert(like);
            // 增加点赞数
            ImMoment moment = momentMapper.selectById(momentId);
            if (moment != null)
            {
                moment.setLikeCount(moment.getLikeCount() + 1);
                momentMapper.updateById(moment);
            }
            return true; // 点赞成功
        }
    }

    @Override
    public ImMomentComment addComment(Long userId, String userName, Long tenantId, MomentCommentDTO dto)
    {
        ImMomentComment comment = new ImMomentComment();
        comment.setMomentId(dto.getMomentId());
        comment.setUserId(userId);
        comment.setUserName(userName);
        comment.setContent(dto.getContent());
        comment.setReplyToId(dto.getReplyToId());
        comment.setReplyToName(dto.getReplyToName());
        comment.setTenantId(tenantId);
        commentMapper.insert(comment);

        // 增加评论数
        ImMoment moment = momentMapper.selectById(dto.getMomentId());
        if (moment != null)
        {
            moment.setCommentCount(moment.getCommentCount() + 1);
            momentMapper.updateById(moment);
        }
        return comment;
    }

    @Override
    public List<ImMomentComment> listComments(Long momentId, Long tenantId)
    {
        return commentMapper.selectList(
            new LambdaQueryWrapper<ImMomentComment>()
                .eq(ImMomentComment::getMomentId, momentId)
                .eq(ImMomentComment::getTenantId, tenantId)
                .orderByAsc(ImMomentComment::getCreateTime)
        );
    }

    @Override
    public void deleteMoment(Long momentId, Long userId, Long tenantId)
    {
        ImMoment moment = momentMapper.selectById(momentId);
        if (moment != null && moment.getUserId().equals(userId) && moment.getTenantId().equals(tenantId))
        {
            momentMapper.deleteById(momentId);
            // 级联删除评论和点赞
            commentMapper.delete(
                new LambdaQueryWrapper<ImMomentComment>()
                    .eq(ImMomentComment::getMomentId, momentId)
                    .eq(ImMomentComment::getTenantId, tenantId)
            );
            likeMapper.delete(
                new LambdaQueryWrapper<ImMomentLike>()
                    .eq(ImMomentLike::getMomentId, momentId)
                    .eq(ImMomentLike::getTenantId, tenantId)
            );
        }
    }
}
