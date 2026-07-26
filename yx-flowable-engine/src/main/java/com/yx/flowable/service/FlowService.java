package com.yx.flowable.service;

import java.util.List;
import java.util.Map;
import com.yx.flowable.domain.flow.*;

/**
 * 流程操作服务接口
 *
 * @author YX
 */
public interface FlowService {

    List<TaskRespEntity> advanceTask(TaskEntity taskEntity);

    List<TaskRespEntity> flowFreeJump(FlowJumpEntity flowJumpEntity);

    List<Map<String, Object>> getBackNodesByTaskId(String taskId, String type);

    void deleteFlow(String processInstId);

    List<TaskRespEntity> delegateTask(DelegateTaskEntity delegateTaskEntity);

    List<TaskRespEntity> transfer(TransferEntity transferEntity);

    List<TaskRespEntity> addMultiInstance(AddMultiInstance addMultiInstance);

    List<TaskRespEntity> deleteMultiInstance(DeleteMultiInstance deleteMultiInstance);

    List<TaskRespEntity> getDeleteTask(String taskId);

    void copyTask(String taskId, List<String> userIds, String comment);

    /**
     * 审批人撤回：将流程回退到指定节点
     */
    void approverWithdraw(String processInstanceId, String currentNodeKey, String targetNodeKey, String comment);
}
