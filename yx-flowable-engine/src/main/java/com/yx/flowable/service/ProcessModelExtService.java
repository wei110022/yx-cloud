package com.yx.flowable.service;

import java.util.List;
import com.yx.flowable.domain.category.ProcessModelExt;

/**
 * 流程模型扩展服务接口
 *
 * @author YX
 */
public interface ProcessModelExtService {

    void saveOrUpdate(ProcessModelExt ext);

    ProcessModelExt getByModelId(String modelId);

    void deleteByModelId(String modelId);

    List<ProcessModelExt> listByCategoryId(Long categoryId);
}
