package com.yx.flowable.domain.flow;

import java.util.Map;

/**
 * 启动流程参数
 *
 * @author YX
 */
public class ProcessEntity {

    private String processDefinitionKey;
    private String businessKey;
    private Map<String, Object> variables;

    public String getProcessDefinitionKey() { return processDefinitionKey; }
    public void setProcessDefinitionKey(String processDefinitionKey) { this.processDefinitionKey = processDefinitionKey; }

    public String getBusinessKey() { return businessKey; }
    public void setBusinessKey(String businessKey) { this.businessKey = businessKey; }

    public Map<String, Object> getVariables() { return variables; }
    public void setVariables(Map<String, Object> variables) { this.variables = variables; }
}
