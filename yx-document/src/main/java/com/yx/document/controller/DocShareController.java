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
import com.yx.document.domain.DocShare;
import com.yx.document.service.IDocShareService;

/**
 * 文档分享Controller
 *
 * @author yx
 */
@RestController
@RequestMapping("/share")
public class DocShareController extends BaseController
{
    @Autowired
    private IDocShareService shareService;

    /**
     * 查询文档的分享列表
     */
    @GetMapping("/doc/{documentId}")
    public AjaxResult listByDocument(@PathVariable Long documentId)
    {
        List<DocShare> list = shareService.selectShareByDocumentId(documentId);
        return success(list);
    }

    /**
     * 查询当前用户收到的分享
     */
    @GetMapping("/my")
    public AjaxResult myShares()
    {
        Long userId = SecurityUtils.getUserId();
        List<DocShare> list = shareService.selectShareByUserId(userId);
        return success(list);
    }

    /**
     * 新增分享
     */
    @PostMapping
    public AjaxResult add(@RequestBody DocShare share)
    {
        share.setSharerId(SecurityUtils.getUserId());
        share.setSharerName(SecurityUtils.getUsername());
        return toAjax(shareService.insertShare(share));
    }

    /**
     * 修改分享权限
     */
    @PutMapping
    public AjaxResult edit(@RequestBody DocShare share)
    {
        return toAjax(shareService.updateShare(share));
    }

    /**
     * 删除分享
     */
    @DeleteMapping("/{id}")
    public AjaxResult remove(@PathVariable Long id)
    {
        return toAjax(shareService.deleteShareById(id));
    }
}
