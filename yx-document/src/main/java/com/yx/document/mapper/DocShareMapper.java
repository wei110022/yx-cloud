package com.yx.document.mapper;

import java.util.List;
import com.yx.document.domain.DocShare;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 文档分享Mapper接口
 *
 * @author yx
 */
@Mapper
public interface DocShareMapper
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
     * 修改分享记录
     */
    int updateShare(DocShare share);

    /**
     * 删除分享记录
     */
    int deleteShareById(Long id);

    /**
     * 根据文档ID和用户ID删除分享
     */
    int deleteShareByDocAndUser(@Param("documentId") Long documentId, @Param("userId") Long userId);
}
