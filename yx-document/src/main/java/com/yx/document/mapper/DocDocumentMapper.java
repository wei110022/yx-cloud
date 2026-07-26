package com.yx.document.mapper;

import java.util.List;
import com.yx.document.domain.DocDocument;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 云文档Mapper接口
 *
 * @author yx
 */
@Mapper
public interface DocDocumentMapper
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
    List<DocDocument> selectRecentByUserId(@Param("userId") Long userId, @Param("limit") Integer limit);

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
     * 删除文档（逻辑删除）
     */
    int deleteDocumentById(Long id);

    /**
     * 批量删除文档（逻辑删除）
     */
    int deleteDocumentByIds(Long[] ids);

    /**
     * 查询用户已删除文档（回收站）
     */
    List<DocDocument> selectDeletedByUserId(Long userId);

    /**
     * 查询分享给指定用户的文档
     */
    List<DocDocument> selectSharedToUser(Long userId);

    /**
     * 统计指定文件夹下的文档数量
     */
    int countByFolderId(Long folderId);
}
