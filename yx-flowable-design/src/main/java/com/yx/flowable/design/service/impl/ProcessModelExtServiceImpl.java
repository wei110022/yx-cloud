package com.yx.flowable.design.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.yx.flowable.design.domain.ProcessModelExt;
import com.yx.flowable.design.mapper.ProcessModelExtMapper;
import com.yx.flowable.design.service.ProcessModelExtService;

/**
 * 流程模型扩展服务实现
 *
 * @author YX
 */
@Service
public class ProcessModelExtServiceImpl implements ProcessModelExtService {

    @Autowired
    private ProcessModelExtMapper modelExtMapper;

    @Override
    public void saveOrUpdate(ProcessModelExt ext) {
        modelExtMapper.insertOrUpdate(ext);
    }

    @Override
    public ProcessModelExt getByModelId(String modelId) {
        return modelExtMapper.selectByModelId(modelId);
    }

    @Override
    public void deleteByModelId(String modelId) {
        modelExtMapper.deleteByModelId(modelId);
    }

    @Override
    public List<ProcessModelExt> listByCategoryId(Long categoryId) {
        return modelExtMapper.selectByCategoryId(categoryId);
    }

    @Override
    public List<ProcessModelExt> listAllWithCategoryName() {
        return modelExtMapper.selectAllWithCategoryName();
    }
}
