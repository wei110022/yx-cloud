package com.yx.flowable.service.impl.approval;

import com.yx.flowable.domain.approval.FlowableCc;
import com.yx.flowable.mapper.FlowableCcMapper;
import com.yx.flowable.service.approval.FlowableCcService;
import com.yx.flowable.service.approval.MessageNotifyHelper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 审批抄送 Service 实现
 *
 * @author YX
 */
@Service
public class FlowableCcServiceImpl implements FlowableCcService
{
    @Autowired
    private FlowableCcMapper flowableCcMapper;

    @Autowired
    private MessageNotifyHelper messageNotifyHelper;

    @Override
    public void sendCc(String processInstanceId, String processDefinitionKey, String processName,
                        String taskId, String taskName,
                        String senderId, String initiatorId, String title, List<String> userIds)
    {
        if (userIds == null || userIds.isEmpty())
        {
            return;
        }

        List<FlowableCc> list = new ArrayList<>();
        for (String userId : userIds)
        {
            FlowableCc cc = new FlowableCc();
            cc.setProcessInstanceId(processInstanceId);
            cc.setProcessDefinitionKey(processDefinitionKey);
            cc.setProcessName(processName);
            cc.setTaskId(taskId);
            cc.setTaskName(taskName);
            cc.setUserId(userId);
            cc.setSenderId(senderId);
            cc.setInitiatorId(initiatorId);
            cc.setTitle(title);
            cc.setIsRead(0);
            list.add(cc);
        }

        flowableCcMapper.batchInsert(list);

        // 发送抄送消息给被抄送人
        for (String receiverUserName : userIds)
        {
            try
            {
                messageNotifyHelper.notifyCcReceived(receiverUserName, senderId,
                        processInstanceId, processName);
            }
            catch (Exception e)
            {
                // 消息发送失败不影响抄送主流程
            }
        }
    }

    @Override
    public void markAsRead(Long id, String userId)
    {
        flowableCcMapper.markAsRead(id, userId);
    }

    @Override
    public void markAsReadByProcessInstance(String processInstanceId, String userId)
    {
        flowableCcMapper.markAsReadByProcessInstanceId(processInstanceId, userId);
    }
}
