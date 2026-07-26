package com.yx.im.domain.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.List;

/**
 * 发布动态请求
 *
 * @author Yx
 */
public class PublishMomentDTO
{
    @NotBlank(message = "动态内容不能为空")
    private String content;

    /** 图片URL列表 */
    private List<String> images;

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public List<String> getImages() { return images; }
    public void setImages(List<String> images) { this.images = images; }
}
