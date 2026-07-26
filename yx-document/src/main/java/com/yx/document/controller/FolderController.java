package com.yx.document.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.yx.common.core.web.controller.BaseController;
import com.yx.common.core.web.domain.AjaxResult;
import com.yx.common.security.utils.SecurityUtils;
import com.yx.document.domain.DocFolder;
import com.yx.document.service.IDocFolderService;

/**
 * 文件夹Controller
 *
 * @author yx
 */
@RestController
@RequestMapping("/folder")
public class FolderController extends BaseController
{
    @Autowired
    private IDocFolderService folderService;

    /**
     * 查询文件夹树
     */
    @GetMapping("/tree")
    public AjaxResult tree()
    {
        Long userId = SecurityUtils.getUserId();
        // TODO: 从用户信息中获取 deptId
        Long deptId = null;
        List<DocFolder> list = folderService.selectFolderTree(userId, deptId);
        return success(list);
    }

    /**
     * 查询文件夹列表
     */
    @GetMapping("/list")
    public AjaxResult list(DocFolder folder)
    {
        List<DocFolder> list = folderService.selectFolderList(folder);
        return success(list);
    }

    /**
     * 获取文件夹详情
     */
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        return success(folderService.selectFolderById(id));
    }

    /**
     * 新增文件夹
     */
    @PostMapping
    public AjaxResult add(@RequestBody DocFolder folder)
    {
        Long userId = SecurityUtils.getUserId();
        folder.setCreatorId(userId);
        folder.setCreatorName(SecurityUtils.getUsername());
        if (folder.getScope() == null || folder.getScope().isEmpty())
        {
            folder.setScope("personal");
        }
        return toAjax(folderService.insertFolder(folder));
    }

    /**
     * 修改文件夹
     */
    @PutMapping
    public AjaxResult edit(@RequestBody DocFolder folder)
    {
        String editMsg = folderService.checkEditable(folder.getId());
        if (editMsg != null)
        {
            return error(editMsg);
        }
        return toAjax(folderService.updateFolder(folder));
    }

    /**
     * 删除文件夹
     */
    @DeleteMapping("/{id}")
    public AjaxResult remove(@PathVariable Long id)
    {
        String deleteMsg = folderService.checkDeletable(id);
        if (deleteMsg != null)
        {
            return error(deleteMsg);
        }
        return toAjax(folderService.deleteFolderById(id));
    }
}
