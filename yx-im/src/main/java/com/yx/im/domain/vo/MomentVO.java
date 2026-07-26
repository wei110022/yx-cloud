package com.yx.im.domain.vo;

import com.yx.im.entity.ImMomentComment;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 讨论圈动态视图
 *
 * @author Yx
 */
public class MomentVO
{
    private Long id;
    private Long userId;
    private String userName;
    private Long deptId;
    private String deptName;
    private String content;
    private List<String> images;
    private Integer likeCount;
    private Integer commentCount;
    private Boolean liked;
    private List<String> likeUsers;
    private List<ImMomentComment> comments;
    private LocalDateTime createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }
    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }
    public String getDeptName() { return deptName; }
    public void setDeptName(String deptName) { this.deptName = deptName; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public List<String> getImages() { return images; }
    public void setImages(List<String> images) { this.images = images; }
    public Integer getLikeCount() { return likeCount; }
    public void setLikeCount(Integer likeCount) { this.likeCount = likeCount; }
    public Integer getCommentCount() { return commentCount; }
    public void setCommentCount(Integer commentCount) { this.commentCount = commentCount; }
    public Boolean getLiked() { return liked; }
    public void setLiked(Boolean liked) { this.liked = liked; }
    public List<String> getLikeUsers() { return likeUsers; }
    public void setLikeUsers(List<String> likeUsers) { this.likeUsers = likeUsers; }
    public List<ImMomentComment> getComments() { return comments; }
    public void setComments(List<ImMomentComment> comments) { this.comments = comments; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
}
