package com.yx.flowable.service;

import java.util.List;
import com.yx.flowable.domain.category.ProcessCategorySaveReq;
import com.yx.flowable.domain.category.ProcessCategoryVO;

/**
 * 流程分类服务接口
 *
 * @author YX
 */
public interface ProcessCategoryService {

    /**
     * 创建分类
     */
    void create(ProcessCategorySaveReq req);

    /**
     * 更新分类
     */
    void update(Long id, ProcessCategorySaveReq req);

    /**
     * 获取分类树形列表
     */
    List<ProcessCategoryVO> getTree();

    /**
     * 删除分类（校验子分类和关联模型）
     */
    void delete(Long id);
}
