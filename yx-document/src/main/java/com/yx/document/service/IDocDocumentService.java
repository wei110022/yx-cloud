package com.yx.document.service;

import java.util.List;
import com.yx.document.domain.DocDocument;

/**
 * 云文档Service接口
 *
 * @author yx
 */
public interface IDocDocumentService
{
    /**
     * 查询文档
     */
    DocDocument selectDocumentById(Long id);

    /**
     * 查询文档列表
     */
    List<DocDocument> selectDocumentList(DocDocument document);

    /**
     * 查询用户最近文档
     */
    List<DocDocument> selectRecentByUserId(Long userId, Integer limit);

    /**
     * 查询用户收藏文档
     */
    List<DocDocument> selectStarredByUserId(Long userId);

    /**
     * 新增文档
     */
    int insertDocument(DocDocument document);

    /**
     * 修改文档
     */
    int updateDocument(DocDocument document);

    /**
     * 删除文档
     */
    int deleteDocumentById(Long id);

    /**
     * 批量删除文档
     */
    int deleteDocumentByIds(Long[] ids);

    /**
     * 切换收藏状态
     */
    int toggleStar(Long id, Long userId);

    /**
     * 查询用户已删除文档（回收站）
     */
    List<DocDocument> selectDeletedByUserId(Long userId);

    /**
     * 查询分享给指定用户的文档
     */
    List<DocDocument> selectSharedToUser(Long userId);
}
