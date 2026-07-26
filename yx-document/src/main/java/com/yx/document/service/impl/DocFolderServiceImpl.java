package com.yx.document.service.impl;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.yx.common.core.utils.DateUtils;
import com.yx.document.domain.DocFolder;
import com.yx.document.mapper.DocDocumentMapper;
import com.yx.document.mapper.DocFolderMapper;
import com.yx.document.service.IDocFolderService;

/**
 * 文件夹Service实现
 *
 * @author yx
 */
@Service
public class DocFolderServiceImpl implements IDocFolderService
{
    /** 初始化的固定文件夹ID，不可删除和编辑 */
    private static final Set<Long> SYSTEM_FOLDER_IDS = new HashSet<>(Arrays.asList(
            1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L, 9L, 10L
    ));

    @Autowired
    private DocFolderMapper folderMapper;

    @Autowired
    private DocDocumentMapper documentMapper;

    @Override
    public DocFolder selectFolderById(Long id)
    {
        return folderMapper.selectFolderById(id);
    }

    @Override
    public List<DocFolder> selectFolderList(DocFolder folder)
    {
        return folderMapper.selectFolderList(folder);
    }

    @Override
    public List<DocFolder> selectFolderTree(Long userId, Long deptId)
    {
        return folderMapper.selectAllFolders(userId, deptId);
    }

    @Override
    public int insertFolder(DocFolder folder)
    {
        folder.setCreateTime(DateUtils.getNowDate());
        if (folder.getSortOrder() == null)
        {
            folder.setSortOrder(0);
        }
        return folderMapper.insertFolder(folder);
    }

    @Override
    public int updateFolder(DocFolder folder)
    {
        return folderMapper.updateFolder(folder);
    }

    @Override
    public int deleteFolderById(Long id)
    {
        return folderMapper.deleteFolderById(id);
    }

    @Override
    public String checkEditable(Long id)
    {
        if (id == null)
        {
            return "文件夹ID不能为空";
        }
        if (SYSTEM_FOLDER_IDS.contains(id))
        {
            return "系统初始化文件夹不允许编辑";
        }
        return null;
    }

    @Override
    public String checkDeletable(Long id)
    {
        if (id == null)
        {
            return "文件夹ID不能为空";
        }
        if (SYSTEM_FOLDER_IDS.contains(id))
        {
            return "系统初始化文件夹不允许删除";
        }
        // 检查子文件夹
        int childFolderCount = folderMapper.countChildFolders(id);
        if (childFolderCount > 0)
        {
            return "该文件夹下存在子文件夹，请先删除子文件夹";
        }
        // 检查文档
        int docCount = documentMapper.countByFolderId(id);
        if (docCount > 0)
        {
            return "该文件夹下存在文档，请先移走或删除文档";
        }
        return null;
    }
}
