package com.yx.flowable.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.yx.flowable.domain.category.ProcessCategory;

/**
 * 流程分类 Mapper
 *
 * @author YX
 */
@Mapper
public interface ProcessCategoryMapper {

    int insert(ProcessCategory category);

    int update(ProcessCategory category);

    List<ProcessCategory> selectAll();

    ProcessCategory selectById(@Param("id") Long id);

    int deleteById(@Param("id") Long id);

    /**
     * 统计子分类数量
     */
    int countByParentId(@Param("parentId") Long parentId);

    /**
     * 统计关联的流程模型数量
     */
    int countModelsByCategoryId(@Param("categoryId") Long categoryId);

    /**
     * 批量统计每个分类下的流程数量（含已部署的流程定义）
     */
    List<Map<String, Object>> selectProcessCountGroupByCategory();
}
