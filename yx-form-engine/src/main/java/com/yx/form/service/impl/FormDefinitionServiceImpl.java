package com.yx.form.service.impl;

import com.yx.form.common.web.domain.AjaxResult;
import com.yx.form.common.utils.SnowflakeIdGenerator;
import com.yx.form.domain.FormDefinition;
import com.yx.form.domain.req.FormDefinitionCreateReq;
import com.yx.form.domain.req.FormDefinitionUpdateReq;
import com.yx.form.domain.vo.FormDefinitionSimpleVO;
import com.yx.form.domain.vo.FormDefinitionVO;
import com.yx.form.domain.vo.FormValidateResult;
import com.yx.form.feign.FlowableEngineFeignClient;
import com.yx.form.mapper.FormDefinitionMapper;
import com.yx.form.service.FormDefinitionService;
import com.yx.form.service.FieldMappingService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 表单定义 Service 实现
 *
 * @author YX
 */
@Service
public class FormDefinitionServiceImpl implements FormDefinitionService {

    private static final Logger log = LoggerFactory.getLogger(FormDefinitionServiceImpl.class);

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired
    private FormDefinitionMapper formDefinitionMapper;

    @Autowired
    private FieldMappingService fieldMappingService;

    @Autowired
    private FlowableEngineFeignClient flowableEngineFeignClient;

    /**
     * 从网关转发的请求头中获取当前用户名
     */
    private String getCurrentUsername() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                HttpServletRequest request = attrs.getRequest();
                String username = request.getHeader("username");
                if (username != null && !username.isEmpty()) {
                    return URLDecoder.decode(username, StandardCharsets.UTF_8);
                }
            }
        } catch (Exception e) {
            log.debug("获取当前用户名失败", e);
        }
        return null;
    }

    @Override
    public FormDefinitionVO create(FormDefinitionCreateReq req) {
        FormDefinition entity = new FormDefinition();
        entity.setId(SnowflakeIdGenerator.nextId());
        entity.setName(req.getName());
        entity.setFormKey(req.getFormKey());
        entity.setFormJson(req.getFormJson());
        entity.setStatus("normal");
        entity.setEngineType(req.getEngineType() != null ? req.getEngineType() : "table");

        // syncStatus 根据 engineType 设置：json→synced，table→unsynced
        if ("json".equals(entity.getEngineType())) {
            entity.setSyncStatus("synced");
        } else {
            entity.setSyncStatus("unsynced");
        }

        Date now = new Date();
        entity.setCreateTime(now);
        entity.setCreateBy(getCurrentUsername());

        formDefinitionMapper.insert(entity);
        // 自动同步字段映射
        fieldMappingService.syncMappings(entity.getId(), entity.getFormKey(), entity.getFormJson());
        return convertToVO(entity);
    }

    @Override
    public FormDefinitionVO getById(Long id) {
        FormDefinition entity = formDefinitionMapper.selectById(id);
        if (entity == null) {
            return null;
        }
        return convertToVO(entity);
    }

    @Override
    public List<FormDefinition> listPage(String name, String formKey, String status, String syncStatus) {
        return formDefinitionMapper.selectPage(name, formKey, status, syncStatus);
    }

    @Override
    public FormDefinitionVO update(Long id, FormDefinitionUpdateReq req) {
        FormDefinition existing = formDefinitionMapper.selectById(id);
        if (existing == null) {
            throw new RuntimeException("表单定义不存在，id=" + id);
        }

        // 直接更新原记录
        if (req.getName() != null) {
            existing.setName(req.getName());
        }
        if (req.getEngineType() != null) {
            existing.setEngineType(req.getEngineType());
        }
        if (req.getFormJson() != null) {
            existing.setFormJson(req.getFormJson());
        }

        // syncStatus 逻辑
        if ("json".equals(existing.getEngineType())) {
            existing.setSyncStatus("synced");
        } else if (req.getFormJson() != null && "synced".equals(existing.getSyncStatus())) {
            existing.setSyncStatus("need_update");
        }

        existing.setUpdateTime(new Date());
        existing.setUpdateBy(getCurrentUsername());

        formDefinitionMapper.updateById(existing);
        // 自动同步字段映射
        fieldMappingService.syncMappings(existing.getId(), existing.getFormKey(), existing.getFormJson());
        return convertToVO(existing);
    }

    @Override
    public void delete(Long id) {
        FormDefinition entity = formDefinitionMapper.selectById(id);
        if (entity == null) {
            throw new RuntimeException("表单定义不存在，id=" + id);
        }
        // 调用流程引擎查询所有引用数量（onlyActive=false）
        int refCount = countProcessReferences(id, false);
        if (refCount > 0) {
            throw new RuntimeException("该表单已被 " + refCount + " 个流程定义引用，无法删除");
        }
        formDefinitionMapper.deleteById(id);
    }

    @Override
    public FormDefinitionVO copy(Long id) {
        FormDefinition source = formDefinitionMapper.selectById(id);
        if (source == null) {
            throw new RuntimeException("源表单定义不存在，id=" + id);
        }

        FormDefinition newEntity = new FormDefinition();
        newEntity.setId(SnowflakeIdGenerator.nextId());
        newEntity.setName(source.getName() + "-副本");

        // formKey 去重：base_copy, base_copy_2, base_copy_3 ...
        String baseKey = source.getFormKey() + "_copy";
        String newFormKey = baseKey;
        int suffix = 2;
        while (formDefinitionMapper.countByFormKey(newFormKey) > 0) {
            newFormKey = baseKey + "_" + suffix;
            suffix++;
        }
        newEntity.setFormKey(newFormKey);

        newEntity.setStatus("normal");
        newEntity.setSyncStatus("unsynced");
        newEntity.setFormJson(source.getFormJson());
        newEntity.setEngineType(source.getEngineType());

        Date now = new Date();
        newEntity.setCreateTime(now);
        newEntity.setCreateBy(getCurrentUsername());

        formDefinitionMapper.insert(newEntity);
        return convertToVO(newEntity);
    }

    @Override
    public void updateStatus(Long id, String status) {
        FormDefinition entity = formDefinitionMapper.selectById(id);
        if (entity == null) {
            throw new RuntimeException("表单定义不存在，id=" + id);
        }
        // 禁用操作时，检查是否被已激活的流程定义引用（onlyActive=true）
        if ("disabled".equals(status)) {
            int activeRefCount = countProcessReferences(id, true);
            if (activeRefCount > 0) {
                throw new RuntimeException("该表单已被 " + activeRefCount + " 个已激活流程定义引用，无法禁用");
            }
        }
        formDefinitionMapper.updateStatus(entity.getFormKey(), status);
    }

    @Override
    public List<FormDefinitionSimpleVO> listAllNormal() {
        return formDefinitionMapper.selectAllNormal();
    }

    @Override
    public FormValidateResult validateForms(List<String> formIds) {
        FormValidateResult result = new FormValidateResult();
        List<String> missingFormIds = new ArrayList<>();
        List<String> disabledFormIds = new ArrayList<>();

        if (formIds != null) {
            for (String formIdStr : formIds) {
                try {
                    Long formId = Long.parseLong(formIdStr);
                    FormDefinition entity = formDefinitionMapper.selectById(formId);
                    if (entity == null) {
                        missingFormIds.add(formIdStr);
                    } else if ("disabled".equals(entity.getStatus())) {
                        disabledFormIds.add(formIdStr);
                    }
                } catch (NumberFormatException e) {
                    missingFormIds.add(formIdStr);
                }
            }
        }

        result.setMissingFormIds(missingFormIds);
        result.setDisabledFormIds(disabledFormIds);
        result.setValid(missingFormIds.isEmpty() && disabledFormIds.isEmpty());
        return result;
    }

    @Override
    public void updateSyncStatus(Long id, String syncStatus) {
        formDefinitionMapper.updateSyncStatus(id, syncStatus);
    }

    /**
     * 查询表单被流程定义引用的数量
     *
     * @param formDefinitionId 表单定义 ID
     * @param onlyActive       是否仅统计已激活的流程定义
     * @return 引用数量；Feign 调用失败时返回 0（降级放行）
     */
    private int countProcessReferences(Long formDefinitionId, boolean onlyActive) {
        try {
            AjaxResult result = flowableEngineFeignClient.countByFormDefinitionId(formDefinitionId, onlyActive);
            if (result.isSuccess() && result.get(AjaxResult.DATA_TAG) != null) {
                Object data = result.get(AjaxResult.DATA_TAG);
                return Integer.parseInt(data.toString());
            }
            // Feign 降级或返回异常时，记录日志并放行
            if (result.isError()) {
                log.warn("流程引擎引用检查失败: {}，放行操作", result.get(AjaxResult.MSG_TAG));
            }
        } catch (Exception e) {
            log.warn("调用流程引擎查询表单引用数量异常: {}，放行操作", e.getMessage());
        }
        return 0;
    }

    /**
     * 实体转 VO（Date 格式化为 yyyy-MM-dd HH:mm:ss 字符串）
     */
    private FormDefinitionVO convertToVO(FormDefinition entity) {
        if (entity == null) {
            return null;
        }
        FormDefinitionVO vo = new FormDefinitionVO();
        vo.setId(entity.getId());
        vo.setName(entity.getName());
        vo.setFormKey(entity.getFormKey());
        vo.setFormJson(entity.getFormJson());
        vo.setStatus(entity.getStatus());
        vo.setEngineType(entity.getEngineType());
        vo.setSyncStatus(entity.getSyncStatus());
        vo.setCreateBy(entity.getCreateBy());
        vo.setUpdateBy(entity.getUpdateBy());
        if (entity.getCreateTime() != null) {
            vo.setCreateTime(entity.getCreateTime().toInstant().atZone(ZoneId.systemDefault())
                    .toLocalDateTime().format(DATE_FORMAT));
        }
        if (entity.getUpdateTime() != null) {
            vo.setUpdateTime(entity.getUpdateTime().toInstant().atZone(ZoneId.systemDefault())
                    .toLocalDateTime().format(DATE_FORMAT));
        }
        return vo;
    }
}
