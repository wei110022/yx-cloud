package com.yx.flowable.domain.flow;

import jakarta.validation.constraints.NotBlank;
import java.util.Map;

/**
 * 自由跳转参数
 *
 * @author YX
 */
public class FlowJumpEntity extends AuthEntity {

    /** 目标节点 Key */
    private String taskDefinitionKey;

    /** 跳转类型：0-前一节点 1-撤回 2-退回 3-任意节点 */
    @NotBlank(message = "跳转类型不能为空")
    private String jumpType;

    /** 附加变量 */
    private Map<String, Object> map;

    public String getTaskDefinitionKey() { return taskDefinitionKey; }
    public void setTaskDefinitionKey(String taskDefinitionKey) { this.taskDefinitionKey = taskDefinitionKey; }

    public String getJumpType() { return jumpType; }
    public void setJumpType(String jumpType) { this.jumpType = jumpType; }

    public Map<String, Object> getMap() { return map; }
    public void setMap(Map<String, Object> map) { this.map = map; }
}
