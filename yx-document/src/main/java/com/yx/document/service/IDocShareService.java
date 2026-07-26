package com.yx.document.service;

import java.util.List;
import com.yx.document.domain.DocShare;

/**
 * 文档分享Service接口
 *
 * @author yx
 */
public interface IDocShareService
{
    /**
     * 查询分享记录
     */
    DocShare selectShareById(Long id);

    /**
     * 查询文档的分享列表
     */
    List<DocShare> selectShareByDocumentId(Long documentId);

    /**
     * 查询用户收到的分享
     */
    List<DocShare> selectShareByUserId(Long userId);

    /**
     * 新增分享记录
     */
    int insertShare(DocShare share);

    /**
     * 修改分享记录（如修改权限）
     */
    int updateShare(DocShare share);

    /**
     * 删除分享记录
     */
    int deleteShareById(Long id);

    /**
     * 根据文档ID和用户ID删除分享
     */
    int deleteShareByDocAndUser(Long documentId, Long userId);
}
