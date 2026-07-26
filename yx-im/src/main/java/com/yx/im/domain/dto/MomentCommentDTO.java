package com.yx.im.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 评论请求
 *
 * @author Yx
 */
public class MomentCommentDTO
{
    @NotNull(message = "动态ID不能为空")
    private Long momentId;

    @NotBlank(message = "评论内容不能为空")
    private String content;

    /** 回复的评论ID（直接评论则为null） */
    private Long replyToId;

    /** 被回复人姓名 */
    private String replyToName;

    public Long getMomentId() { return momentId; }
    public void setMomentId(Long momentId) { this.momentId = momentId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public Long getReplyToId() { return replyToId; }
    public void setReplyToId(Long replyToId) { this.replyToId = replyToId; }
    public String getReplyToName() { return replyToName; }
    public void setReplyToName(String replyToName) { this.replyToName = replyToName; }
}
