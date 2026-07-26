package com.yx.flowable.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import com.yx.flowable.common.web.controller.BaseController;
import com.yx.flowable.common.web.domain.AjaxResult;
import com.yx.flowable.domain.category.ProcessCategorySaveReq;
import com.yx.flowable.domain.category.ProcessCategoryVO;
import com.yx.flowable.service.ProcessCategoryService;

/**
 * 流程分类管理
 *
 * @author YX
 */
@RestController
@RequestMapping("/category")
public class ProcessCategoryController extends BaseController {

    @Autowired
    private ProcessCategoryService categoryService;

    @PostMapping
    public AjaxResult create(@Validated @RequestBody ProcessCategorySaveReq req) {
        categoryService.create(req);
        return success("创建成功");
    }

    @PutMapping("/{id}")
    public AjaxResult update(@PathVariable Long id,
                             @Validated @RequestBody ProcessCategorySaveReq req) {
        categoryService.update(id, req);
        return success("更新成功");
    }

    @GetMapping("/tree")
    public AjaxResult tree() {
        List<ProcessCategoryVO> tree = categoryService.getTree();
        return success(tree);
    }

    @DeleteMapping("/{id}")
    public AjaxResult delete(@PathVariable Long id) {
        categoryService.delete(id);
        return success("删除成功");
    }
}
