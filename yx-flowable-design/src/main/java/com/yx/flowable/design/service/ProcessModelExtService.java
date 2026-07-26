package com.yx.flowable.design.service;

import java.util.List;
import com.yx.flowable.design.domain.ProcessModelExt;

/**
 * 流程模型扩展服务接口
 *
 * @author YX
 */
public interface ProcessModelExtService {

    /**
     * 保存或更新模型扩展信息
     *
     * @param ext 扩展信息
     */
    void saveOrUpdate(ProcessModelExt ext);

    /**
     * 根据模型 ID 查询扩展信息
     *
     * @param modelId 模型 ID
     * @return 扩展信息
     */
    ProcessModelExt getByModelId(String modelId);

    /**
     * 根据模型 ID 删除扩展信息
     *
     * @param modelId 模型 ID
     */
    void deleteByModelId(String modelId);

    /**
     * 根据分类 ID 查询模型扩展列表
     *
     * @param categoryId 分类 ID
     * @return 扩展信息列表
     */
    List<ProcessModelExt> listByCategoryId(Long categoryId);

    /**
     * 查询所有模型扩展信息（带分类名称）
     */
    List<ProcessModelExt> listAllWithCategoryName();
}
