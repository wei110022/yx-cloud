package com.yx.flowable.design.service.impl;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamReader;
import org.flowable.bpmn.converter.BpmnXMLConverter;
import org.flowable.bpmn.model.BpmnModel;
import org.flowable.editor.language.json.converter.BpmnJsonConverter;
import org.flowable.ui.modeler.domain.Model;
import org.flowable.ui.modeler.repository.ModelRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.yx.flowable.design.common.exception.ServiceException;
import com.yx.flowable.design.domain.ModelSaveRequest;
import com.yx.flowable.design.domain.ProcessModelExt;
import com.yx.flowable.design.service.IFlowableModelService;
import com.yx.flowable.design.service.ProcessModelExtService;

@Service
public class SimpleModelServiceImpl implements IFlowableModelService {
    private static final Logger log = LoggerFactory.getLogger(SimpleModelServiceImpl.class);
    @Autowired private ModelRepository modelRepository;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private ProcessModelExtService processModelExtService;

    @Override
    public List<Map<String, Object>> listModels(String name, String key, Long categoryId) {
        List<Model> models = modelRepository.findByModelType(Model.MODEL_TYPE_BPMN, null);
        
        // 一次性查询所有模型的扩展信息（带分类名称），避免 N+1 问题
        Map<String, ProcessModelExt> extMap = new HashMap<>();
        for (ProcessModelExt ext : processModelExtService.listAllWithCategoryName()) {
            extMap.put(ext.getModelId(), ext);
        }
        
        List<Map<String, Object>> result = new ArrayList<>();
        for (Model m : models) {
            if (name != null && !name.isEmpty() && (m.getName() == null || !m.getName().toLowerCase().contains(name.toLowerCase()))) continue;
            if (key != null && !key.isEmpty() && (m.getKey() == null || !m.getKey().toLowerCase().contains(key.toLowerCase()))) continue;
            
            ProcessModelExt ext = extMap.get(m.getId());
            
            // 如果指定了分类 ID，需要过滤
            if (categoryId != null) {
                if (ext == null || !categoryId.equals(ext.getCategoryId())) continue;
            }
            
            Map<String, Object> map = new HashMap<>();
            map.put("id", m.getId()); map.put("name", m.getName()); map.put("key", m.getKey());
            map.put("description", m.getDescription()); map.put("createTime", m.getCreated());
            map.put("lastUpdateTime", m.getLastUpdated()); map.put("version", m.getVersion());
            
            if (ext != null) {
                map.put("categoryId", ext.getCategoryId());
                map.put("categoryName", ext.getCategoryName());
            } else {
                map.put("categoryId", null);
                map.put("categoryName", null);
            }
            
            result.add(map);
        }
        result.sort((a, b) -> { Date da = (Date)a.get("createTime"); Date db = (Date)b.get("createTime"); return (da==null||db==null)?0:db.compareTo(da); });
        return result;
    }

    @Override @Transactional
    public String saveModel(ModelSaveRequest request) {
        try {
            Model model;
            if (request.getId() != null && !request.getId().isEmpty()) {
                model = modelRepository.get(request.getId());
                if (model == null) throw new ServiceException("模型不存在");
            } else {
                model = new Model(); model.setModelType(Model.MODEL_TYPE_BPMN);
                model.setVersion(1);
                model.setCreated(new Date()); model.setCreatedBy("admin");
            }
            model.setName(request.getName()); model.setKey(request.getKey());
            model.setDescription(request.getDescription());
            model.setLastUpdated(new Date()); model.setLastUpdatedBy("admin");
            if (request.getEditorJson() != null && !request.getEditorJson().isEmpty())
                model.setModelEditorJson(request.getEditorJson());
            else if (model.getModelEditorJson() == null) {
                ObjectNode n = objectMapper.createObjectNode(); n.put("id","canvas"); n.put("resourceId","canvas");
                ObjectNode s = objectMapper.createObjectNode(); s.put("namespace","http://b3mn.org/stencilset/bpmn2.0#");
                n.set("stencilset", s); model.setModelEditorJson(n.toString());
            }
            modelRepository.save(model);
            
            // 联动保存扩展信息
            ProcessModelExt ext = new ProcessModelExt();
            ext.setModelId(model.getId());
            ext.setProcessDefinitionKey(model.getKey());
            ext.setCategoryId(request.getCategoryId());
            ext.setCreateBy("admin");
            processModelExtService.saveOrUpdate(ext);
            
            return model.getId();
        } catch (ServiceException e) { throw e; }
        catch (Exception e) { log.error("保存模型失败", e); throw new ServiceException("保存失败：" + e.getMessage()); }
    }

    @Override @Transactional
    public void deleteModel(String modelId) {
        // 先删除扩展信息
        processModelExtService.deleteByModelId(modelId);
        
        Model model = modelRepository.get(modelId);
        if (model == null) throw new ServiceException("模型不存在");
        modelRepository.delete(model);
    }

    @Override @Transactional
    public String importModel(MultipartFile file) {
        try {
            if (file == null || file.isEmpty()) throw new ServiceException("上传文件为空");
            String fileName = file.getOriginalFilename();
            if (fileName == null || (!fileName.endsWith(".bpmn") && !fileName.endsWith(".bpmn20.xml")))
                throw new ServiceException("文件格式不正确");
            BpmnModel bpmnModel = parseBpmnXml(file.getBytes());
            if (bpmnModel.getMainProcess() == null) throw new ServiceException("BPMN 文件中未找到流程定义");
            ObjectNode modelNode = new BpmnJsonConverter().convertToJson(bpmnModel);
            String modelName = fileName.contains(".") ? fileName.substring(0, fileName.indexOf(".")) : fileName;
            Model model = new Model();
            model.setName(modelName); model.setKey(bpmnModel.getMainProcess().getId());
            model.setModelType(Model.MODEL_TYPE_BPMN); model.setDescription("从文件导入：" + fileName);
            model.setModelEditorJson(modelNode.toString());
            model.setCreated(new Date()); model.setCreatedBy("admin");
            model.setLastUpdated(new Date()); model.setLastUpdatedBy("admin");
            modelRepository.save(model);
            
            // 联动保存扩展信息（导入时没有分类 ID）
            ProcessModelExt ext = new ProcessModelExt();
            ext.setModelId(model.getId());
            ext.setProcessDefinitionKey(model.getKey());
            ext.setCategoryId(null);
            ext.setCreateBy("admin");
            processModelExtService.saveOrUpdate(ext);
            
            return model.getId();
        } catch (ServiceException e) { throw e; }
        catch (Exception e) { log.error("导入模型失败", e); throw new ServiceException("导入失败：" + e.getMessage()); }
    }

    @Override
    public byte[] exportModel(String modelId) {
        Model model = modelRepository.get(modelId);
        if (model == null) throw new ServiceException("模型不存在");
        try {
            String json = model.getModelEditorJson();
            if (json == null || json.isEmpty()) throw new ServiceException("模型内容为空");
            ObjectNode node = (ObjectNode) objectMapper.readTree(json);
            BpmnModel bpmnModel = new BpmnJsonConverter().convertToBpmnModel(node);
            return new BpmnXMLConverter().convertToXML(bpmnModel);
        } catch (ServiceException e) { throw e; }
        catch (Exception e) { log.error("导出模型失败", e); throw new ServiceException("导出失败：" + e.getMessage()); }
    }

    @Override @Transactional
    public String saveModelXml(String name, String key, String description, String xml, Long categoryId) {
        try {
            String fixedXml = bpmnJsToFlowableXml(xml);
            BpmnModel bpmnModel = parseBpmnXml(fixedXml.getBytes(StandardCharsets.UTF_8));
            ObjectNode modelNode = new BpmnJsonConverter().convertToJson(bpmnModel);
            Model model = new Model();
            model.setName(name); model.setKey(key);
            model.setDescription((description != null ? description : "") + "[source:bpmn-js]");
            model.setModelType(Model.MODEL_TYPE_BPMN);
            model.setVersion(1);
            model.setModelEditorJson(modelNode.toString());
            model.setCreated(new Date()); model.setCreatedBy("admin");
            model.setLastUpdated(new Date()); model.setLastUpdatedBy("admin");
            modelRepository.save(model);
            
            // 联动保存扩展信息
            ProcessModelExt ext = new ProcessModelExt();
            ext.setModelId(model.getId());
            ext.setProcessDefinitionKey(model.getKey());
            ext.setCategoryId(categoryId);
            ext.setCreateBy("admin");
            processModelExtService.saveOrUpdate(ext);
            
            return model.getId();
        } catch (ServiceException e) { throw e; }
        catch (Exception e) { log.error("保存模型 XML 失败", e); throw new ServiceException("保存失败：" + e.getMessage()); }
    }

    @Override @Transactional
    public void updateModelXml(String modelId, String xml) {
        try {
            Model model = modelRepository.get(modelId);
            if (model == null) throw new ServiceException("模型不存在");
            String fixedXml = bpmnJsToFlowableXml(xml);
            BpmnModel bpmnModel = parseBpmnXml(fixedXml.getBytes(StandardCharsets.UTF_8));
            ObjectNode modelNode = new BpmnJsonConverter().convertToJson(bpmnModel);
            model.setModelEditorJson(modelNode.toString());
            model.setLastUpdated(new Date()); model.setLastUpdatedBy("admin");
            modelRepository.save(model);
            
            // 同步更新扩展表的 processDefinitionKey（如果流程定义 key 发生变化）
            if (bpmnModel.getMainProcess() != null) {
                ProcessModelExt ext = processModelExtService.getByModelId(modelId);
                if (ext != null) {
                    String newProcessKey = bpmnModel.getMainProcess().getId();
                    if (!newProcessKey.equals(ext.getProcessDefinitionKey())) {
                        ext.setProcessDefinitionKey(newProcessKey);
                        processModelExtService.saveOrUpdate(ext);
                    }
                }
            }
        } catch (ServiceException e) { throw e; }
        catch (Exception e) { log.error("更新模型 XML 失败", e); throw new ServiceException("更新失败：" + e.getMessage()); }
    }

    @Override
    public String getModelXml(String modelId) {
        Model model = modelRepository.get(modelId);
        if (model == null) throw new ServiceException("模型不存在");
        try {
            String json = model.getModelEditorJson();
            if (json == null || json.isEmpty()) throw new ServiceException("模型内容为空");
            ObjectNode node = (ObjectNode) objectMapper.readTree(json);
            BpmnModel bpmnModel = new BpmnJsonConverter().convertToBpmnModel(node);
            if (bpmnModel.getMainProcess() == null) {
                // 空模型，返回带 name/key 的空白 BPMN XML
                String k = model.getKey() != null ? model.getKey() : "Process_1";
                String n = model.getName() != null ? model.getName() : "";
                return emptyBpmnXml(k, n);
            }
            return new String(new BpmnXMLConverter().convertToXML(bpmnModel), StandardCharsets.UTF_8);
        } catch (ServiceException e) { throw e; }
        catch (Exception e) { log.error("获取模型 XML 失败", e); throw new ServiceException("获取失败：" + e.getMessage()); }
    }

    // ==================== 工具方法 ====================

    /** 解析 BPMN XML 为 BpmnModel */
    private BpmnModel parseBpmnXml(byte[] xmlBytes) throws Exception {
        XMLInputFactory xif = XMLInputFactory.newInstance();
        xif.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        xif.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        XMLStreamReader xtr = xif.createXMLStreamReader(new ByteArrayInputStream(xmlBytes), "UTF-8");
        return new BpmnXMLConverter().convertToBpmnModel(xtr);
    }

    /**
     * 将 bpmn-js 输出的 XML 转换为 Flowable 兼容格式。
     *
     * bpmn-js 和 Flowable 的差异：
     * 1. bpmn-js 用 xmlns:di + <di:waypoint>，Flowable 要 xmlns:omgdi + <omgdi:waypoint>
     * 2. bpmn-js 属性面板写入了 <flowable:formData/>、<flowable:usertype> 等非标准子元素，
     *    Flowable BpmnXMLConverter 不认识这些，会报 Error reading XML
     */
    private String bpmnJsToFlowableXml(String xml) {
        String s = xml;

        // 1. di: → omgdi:（命名空间声明 + 标签前缀）
        s = s.replace("xmlns:di=\"http://www.omg.org/spec/DD/20100524/DI\"",
                       "xmlns:omgdi=\"http://www.omg.org/spec/DD/20100524/DI\"");
        s = s.replace("</di:", "</omgdi:");
        s = s.replace("<di:", "<omgdi:");

        // 2. dc: → omgdc:（如果 bpmn-js 用了 dc 而不是 omgdc）
        if (s.contains("xmlns:dc=\"") && !s.contains("xmlns:omgdc=\"")) {
            s = s.replace("xmlns:dc=\"http://www.omg.org/spec/DD/20100524/DC\"",
                           "xmlns:omgdc=\"http://www.omg.org/spec/DD/20100524/DC\"");
            s = s.replace("</dc:", "</omgdc:");
            s = s.replace("<dc:", "<omgdc:");
        }

        // 3. 去掉非标准的 flowable: 子元素（自闭合 + 带内容）
        //    标准 flowable 扩展是属性形式 flowable:assignee="xxx"，不受影响
        s = s.replaceAll("<flowable:[a-zA-Z]+[^>]*/\\s*>", "");
        s = s.replaceAll("<flowable:([a-zA-Z]+)[^>]*>[^<]*</flowable:\\1>", "");

        // 4. 清理空的 extensionElements
        s = s.replaceAll("<extensionElements>\\s*</extensionElements>", "");

        return s;
    }

    /** 生成空白 BPMN XML */
    private String emptyBpmnXml(String processId, String processName) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n" +
            "<definitions xmlns=\"http://www.omg.org/spec/BPMN/20100524/MODEL\" " +
            "xmlns:bpmndi=\"http://www.omg.org/spec/BPMN/20100524/DI\" " +
            "xmlns:omgdc=\"http://www.omg.org/spec/DD/20100524/DC\" " +
            "xmlns:omgdi=\"http://www.omg.org/spec/DD/20100524/DI\" " +
            "xmlns:flowable=\"http://flowable.org/bpmn\" " +
            "targetNamespace=\"http://flowable.org/bpmn\">\n" +
            "  <process id=\"" + processId + "\" name=\"" + processName + "\" isExecutable=\"true\" />\n" +
            "  <bpmndi:BPMNDiagram id=\"BPMNDiagram_1\">\n" +
            "    <bpmndi:BPMNPlane id=\"BPMNPlane_1\" bpmnElement=\"" + processId + "\" />\n" +
            "  </bpmndi:BPMNDiagram>\n" +
            "</definitions>";
    }
}
