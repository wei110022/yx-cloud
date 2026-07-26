package com.yx.flowable.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.yx.flowable.domain.category.ProcessModelExt;

/**
 * 流程模型扩展 Mapper
 *
 * @author YX
 */
@Mapper
public interface ProcessModelExtMapper {

    int insertOrUpdate(ProcessModelExt ext);

    ProcessModelExt selectByModelId(@Param("modelId") String modelId);

    ProcessModelExt selectByProcessDefinitionKey(@Param("processDefinitionKey") String processDefinitionKey);

    int deleteByModelId(@Param("modelId") String modelId);

    List<ProcessModelExt> selectByCategoryId(@Param("categoryId") Long categoryId);

    /**
     * 查询所有扩展记录（用于批量关联分类信息）
     */
    List<ProcessModelExt> selectAll();
}
