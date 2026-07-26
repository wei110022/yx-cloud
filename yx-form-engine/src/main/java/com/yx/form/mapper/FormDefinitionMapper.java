package com.yx.form.mapper;

import com.yx.form.domain.FormDefinition;
import com.yx.form.domain.vo.FormDefinitionSimpleVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 表单定义 Mapper 接口
 *
 * @author YX
 */
@Mapper
public interface FormDefinitionMapper {

    int insert(FormDefinition formDefinition);

    FormDefinition selectById(Long id);

    List<FormDefinition> selectPage(@Param("name") String name,
                                    @Param("formKey") String formKey,
                                    @Param("status") String status,
                                    @Param("syncStatus") String syncStatus);

    int updateSyncStatus(@Param("id") Long id, @Param("syncStatus") String syncStatus);

    int updateById(FormDefinition formDefinition);

    int updateStatus(@Param("formKey") String formKey, @Param("status") String status);

    int deleteById(Long id);

    int deleteByFormKey(String formKey);

    List<FormDefinitionSimpleVO> selectAllNormal();

    int countByFormKey(String formKey);
}
