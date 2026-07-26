package com.yx.form.mapper;

import com.yx.form.domain.FormFieldMapping;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 表单字段映射 Mapper 接口
 *
 * @author YX
 */
@Mapper
public interface FormFieldMappingMapper {

    int insert(FormFieldMapping mapping);

    int batchInsert(List<FormFieldMapping> mappings);

    List<FormFieldMapping> selectByFormDefinitionId(Long formDefinitionId);

    List<FormFieldMapping> selectAllByFormKey(String formKey);

    List<FormFieldMapping> selectNonDeletedByFormKey(String formKey);

    int updateDeleted(@Param("id") Long id, @Param("deleted") Boolean deleted);

    int updateFieldType(@Param("id") Long id,
                        @Param("fieldType") String fieldType,
                        @Param("fieldSubType") String fieldSubType,
                        @Param("columnType") String columnType);

    int deleteByFormDefinitionId(Long formDefinitionId);
}
