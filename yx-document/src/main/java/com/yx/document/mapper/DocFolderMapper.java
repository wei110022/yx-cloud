package com.yx.document.mapper;

import java.util.List;
import com.yx.document.domain.DocFolder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 文件夹Mapper接口
 *
 * @author yx
 */
@Mapper
public interface DocFolderMapper
{
    /**
     * 查询文件夹
     */
    DocFolder selectFolderById(Long id);

    /**
     * 查询文件夹列表（按parentId）
     */
    List<DocFolder> selectFolderList(DocFolder folder);

    /**
     * 查询所有文件夹（按权限过滤）
     */
    List<DocFolder> selectAllFolders(@Param("userId") Long userId, @Param("deptId") Long deptId);

    /**
     * 新增文件夹
     */
    int insertFolder(DocFolder folder);

    /**
     * 修改文件夹
     */
    int updateFolder(DocFolder folder);

    /**
     * 删除文件夹
     */
    int deleteFolderById(Long id);

    /**
     * 统计指定文件夹下的子文件夹数量
     */
    int countChildFolders(Long parentId);
}
