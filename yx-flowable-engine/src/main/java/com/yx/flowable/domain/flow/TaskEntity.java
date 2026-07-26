package com.yx.flowable.domain.flow;

import java.util.Map;

/**
 * 审批推进参数
 *
 * @author YX
 */
public class TaskEntity extends AuthEntity {

    /** 流程变量 */
    private Map<String, Object> map;

    public Map<String, Object> getMap() { return map; }
    public void setMap(Map<String, Object> map) { this.map = map; }
}
