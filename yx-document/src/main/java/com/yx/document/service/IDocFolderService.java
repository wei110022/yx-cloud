package com.yx.document.service;

import java.util.List;
import com.yx.document.domain.DocFolder;

/**
 * 文件夹Service接口
 *
 * @author yx
 */
public interface IDocFolderService
{
    /**
     * 查询文件夹
     */
    DocFolder selectFolderById(Long id);

    /**
     * 查询文件夹列表
     */
    List<DocFolder> selectFolderList(DocFolder folder);

    /**
     * 查询文件夹树（按权限过滤）
     */
    List<DocFolder> selectFolderTree(Long userId, Long deptId);

    /**
     * 新增文件夹
     */
    int insertFolder(DocFolder folder);

    /**
     * 修改文件夹
     */
    int updateFolder(DocFolder folder);

    /**
     * 删除文件夹（含校验）
     */
    int deleteFolderById(Long id);

    /**
     * 校验文件夹是否可以编辑（非初始化文件夹）
     *
     * @return 错误信息，null 表示可以编辑
     */
    String checkEditable(Long id);

    /**
     * 校验文件夹是否可以删除（无子文件夹、无文档）
     *
     * @return 错误信息，null 表示可以删除
     */
    String checkDeletable(Long id);
}
