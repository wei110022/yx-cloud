package com.yx.flowable.service.approval;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.yx.flowable.common.web.domain.AjaxResult;
import com.yx.flowable.domain.approval.MessageDTO;
import com.yx.flowable.feign.MessageFeignClient;
import com.yx.flowable.feign.SystemFeignClient;

/**
 * 消息通知辅助组件
 * <p>
 * 由 Spring 管理，持有消息 Feign 客户端引用。
 * Controller、Service 和 Listener 通过此组件异步发送各类审批通知消息，
 * 所有消息发送均不阻塞审批主流程。
 * </p>
 * <p>
 * 由于 Flowable 引擎中用户标识为 userName（字符串），而消息服务的 receiverId 为 Long，
 * 本组件内部通过 SystemFeignClient 解析 userName → userId（数字），并缓存结果。
 * </p>
 *
 * @author YX
 */
@Component
public class MessageNotifyHelper
{
    private static final Logger log = LoggerFactory.getLogger(MessageNotifyHelper.class);

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    /** 内部调用来源标识 */
    private static final String SOURCE_INNER = "inner";

    /** 消息类型常量 */
    private static final String MSG_TYPE_TODO_ARRIVED = "todo_arrived";
    private static final String MSG_TYPE_REJECTED = "rejected";
    private static final String MSG_TYPE_APPROVED = "approved";
    private static final String MSG_TYPE_CC_RECEIVED = "cc_received";
    private static final String MSG_TYPE_URGED = "urged";
    private static final String MSG_TYPE_PROCESS_ENDED = "process_ended";

    /** 消息标题常量 */
    private static final String TITLE_TODO_ARRIVED = "您有新的待办任务";
    private static final String TITLE_REJECTED = "您的申请被退回";
    private static final String TITLE_APPROVED = "您的申请已通过";
    private static final String TITLE_CC_RECEIVED = "您收到一条抄送";
    private static final String TITLE_URGED = "您有待办被催办";
    private static final String TITLE_PROCESS_ENDED = "流程已结束";

    @Autowired
    private MessageFeignClient messageFeignClient;

    @Autowired
    private SystemFeignClient systemFeignClient;

    /** 本地缓存：userName → 数字 userId */
    private final ConcurrentHashMap<String, Long> userIdCache = new ConcurrentHashMap<>();

    /** 本地缓存：userName → nickName */
    private final ConcurrentHashMap<String, String> nickNameCache = new ConcurrentHashMap<>();

    /**
     * 发送待办到达消息（任务创建/分配时调用）
     *
     * @param assignee          审批人用户名
     * @param processInstanceId 流程实例ID
     * @param processName       流程名称
     * @param taskId            任务ID
     */
    public void notifyTodoArrived(String assignee, String processInstanceId,
                                   String processName, String taskId)
    {
        Long receiverId = resolveUserId(assignee);
        if (receiverId == null)
        {
            log.warn("无法解析用户ID, 跳过待办到达消息, assignee={}", assignee);
            return;
        }

        MessageDTO dto = new MessageDTO();
        dto.setMsgType(MSG_TYPE_TODO_ARRIVED);
        dto.setTitle(TITLE_TODO_ARRIVED);
        dto.setContent(processName + " - 请及时处理");
        dto.setReceiverId(receiverId);
        dto.setProcessInstanceId(processInstanceId);
        dto.setProcessName(processName);
        dto.setTaskId(taskId);
        asyncSendMessage(dto);
    }

    /**
     * 发送退回消息（审批退回时调用）
     *
     * @param initiatorUserName 流程发起人用户名
     * @param processInstanceId 流程实例ID
     * @param processName       流程名称
     * @param comment           退回意见
     */
    public void notifyRejected(String initiatorUserName, String processInstanceId,
                                String processName, String comment)
    {
        Long receiverId = resolveUserId(initiatorUserName);
        if (receiverId == null)
        {
            log.warn("无法解析用户ID, 跳过退回消息, initiator={}", initiatorUserName);
            return;
        }

        MessageDTO dto = new MessageDTO();
        dto.setMsgType(MSG_TYPE_REJECTED);
        dto.setTitle(TITLE_REJECTED);
        String content = processName;
        if (comment != null && !comment.isEmpty())
        {
            content = content + " - " + comment;
        }
        dto.setContent(content);
        dto.setReceiverId(receiverId);
        dto.setProcessInstanceId(processInstanceId);
        dto.setProcessName(processName);
        asyncSendMessage(dto);
    }

    /**
     * 发送审批通过消息（流程正常结束时调用）
     *
     * @param initiatorUserName 流程发起人用户名
     * @param processInstanceId 流程实例ID
     * @param processName       流程名称
     */
    public void notifyApproved(String initiatorUserName, String processInstanceId,
                                String processName)
    {
        Long receiverId = resolveUserId(initiatorUserName);
        if (receiverId == null)
        {
            log.warn("无法解析用户ID, 跳过审批通过消息, initiator={}", initiatorUserName);
            return;
        }

        MessageDTO dto = new MessageDTO();
        dto.setMsgType(MSG_TYPE_APPROVED);
        dto.setTitle(TITLE_APPROVED);
        dto.setContent(processName + " - 审批已完成");
        dto.setReceiverId(receiverId);
        dto.setProcessInstanceId(processInstanceId);
        dto.setProcessName(processName);
        asyncSendMessage(dto);
    }

    /**
     * 发送抄送消息（抄送创建时调用）
     *
     * @param receiverUserName  被抄送人用户名
     * @param senderUserName    抄送发起人用户名
     * @param processInstanceId 流程实例ID
     * @param processName       流程名称
     */
    public void notifyCcReceived(String receiverUserName, String senderUserName,
                                  String processInstanceId, String processName)
    {
        Long receiverId = resolveUserId(receiverUserName);
        if (receiverId == null)
        {
            log.warn("无法解析用户ID, 跳过抄送消息, receiver={}", receiverUserName);
            return;
        }

        Long senderId = resolveUserId(senderUserName);
        String senderName = resolveNickName(senderUserName);

        MessageDTO dto = new MessageDTO();
        dto.setMsgType(MSG_TYPE_CC_RECEIVED);
        dto.setTitle(TITLE_CC_RECEIVED);
        dto.setContent(processName + " - " + senderName + "抄送给您");
        dto.setSenderId(senderId);
        dto.setSenderName(senderName);
        dto.setReceiverId(receiverId);
        dto.setProcessInstanceId(processInstanceId);
        dto.setProcessName(processName);
        asyncSendMessage(dto);
    }

    /**
     * 批量发送催办消息（催办时调用）
     *
     * @param assigneeUserNames 当前任务审批人用户名列表
     * @param senderUserName    催办发起人用户名
     * @param processInstanceId 流程实例ID
     * @param processName       流程名称
     */
    public void notifyUrged(List<String> assigneeUserNames, String senderUserName,
                             String processInstanceId, String processName)
    {
        if (assigneeUserNames == null || assigneeUserNames.isEmpty())
        {
            return;
        }

        Long senderId = resolveUserId(senderUserName);
        String senderName = resolveNickName(senderUserName);

        List<MessageDTO> dtoList = new ArrayList<>(assigneeUserNames.size());
        for (String assignee : assigneeUserNames)
        {
            Long receiverId = resolveUserId(assignee);
            if (receiverId == null)
            {
                log.warn("无法解析用户ID, 跳过催办消息, assignee={}", assignee);
                continue;
            }

            MessageDTO dto = new MessageDTO();
            dto.setMsgType(MSG_TYPE_URGED);
            dto.setTitle(TITLE_URGED);
            dto.setContent(processName + " - " + senderName + "催促您尽快处理");
            dto.setSenderId(senderId);
            dto.setSenderName(senderName);
            dto.setReceiverId(receiverId);
            dto.setProcessInstanceId(processInstanceId);
            dto.setProcessName(processName);
            dtoList.add(dto);
        }

        if (!dtoList.isEmpty())
        {
            asyncSendBatchMessage(dtoList);
        }
    }

    /**
     * 发送流程结束消息（流程实例正常结束时调用）
     *
     * @param initiatorUserName 流程发起人用户名
     * @param processInstanceId 流程实例ID
     * @param processName       流程名称
     */
    public void notifyProcessEnded(String initiatorUserName, String processInstanceId,
                                    String processName)
    {
        Long receiverId = resolveUserId(initiatorUserName);
        if (receiverId == null)
        {
            log.warn("无法解析用户ID, 跳过流程结束消息, initiator={}", initiatorUserName);
            return;
        }

        MessageDTO dto = new MessageDTO();
        dto.setMsgType(MSG_TYPE_PROCESS_ENDED);
        dto.setTitle(TITLE_PROCESS_ENDED);
        dto.setContent(processName + " - 流程已完成");
        dto.setReceiverId(receiverId);
        dto.setProcessInstanceId(processInstanceId);
        dto.setProcessName(processName);
        asyncSendMessage(dto);
    }

    // ========== 用户信息解析 ==========

    /**
     * 将 userName 解析为数字 userId
     *
     * @param userName 系统用户名
     * @return 数字 userId，解析失败返回 null
     */
    public Long resolveUserId(String userName)
    {
        if (userName == null || userName.trim().isEmpty())
        {
            return null;
        }

        Long cached = userIdCache.get(userName);
        if (cached != null)
        {
            return cached;
        }

        try
        {
            Map<String, Object> sysUser = fetchSysUser(userName);
            if (sysUser != null)
            {
                Object userIdObj = sysUser.get("userId");
                if (userIdObj != null)
                {
                    Long userId = Long.valueOf(userIdObj.toString());
                    userIdCache.put(userName, userId);

                    // 顺便缓存 nickName
                    Object nickNameObj = sysUser.get("nickName");
                    if (nickNameObj != null && !nickNameObj.toString().isEmpty())
                    {
                        nickNameCache.put(userName, nickNameObj.toString());
                    }

                    return userId;
                }
            }
        }
        catch (Exception e)
        {
            log.warn("解析用户ID失败, userName={}", userName, e);
        }
        return null;
    }

    /**
     * 将 userName 解析为中文昵称
     *
     * @param userName 系统用户名
     * @return 中文昵称，解析失败返回原始 userName
     */
    public String resolveNickName(String userName)
    {
        if (userName == null || userName.trim().isEmpty())
        {
            return userName;
        }

        String cached = nickNameCache.get(userName);
        if (cached != null)
        {
            return cached;
        }

        try
        {
            Map<String, Object> sysUser = fetchSysUser(userName);
            if (sysUser != null)
            {
                Object nickNameObj = sysUser.get("nickName");
                if (nickNameObj != null && !nickNameObj.toString().isEmpty())
                {
                    String nickName = nickNameObj.toString();
                    nickNameCache.put(userName, nickName);

                    // 顺便缓存 userId
                    Object userIdObj = sysUser.get("userId");
                    if (userIdObj != null)
                    {
                        userIdCache.put(userName, Long.valueOf(userIdObj.toString()));
                    }

                    return nickName;
                }
            }
        }
        catch (Exception e)
        {
            log.warn("解析用户昵称失败, userName={}", userName, e);
        }
        return userName;
    }

    /**
     * 通过 SystemFeignClient 获取 sysUser 信息
     */
    private Map<String, Object> fetchSysUser(String userName)
    {
        AjaxResult ajaxResult = systemFeignClient.getUserInfo(userName, SOURCE_INNER);
        if (ajaxResult != null && ajaxResult.isSuccess())
        {
            Map<String, Object> data = MAPPER.convertValue(
                    ajaxResult.get(AjaxResult.DATA_TAG), new TypeReference<Map<String, Object>>() {});
            if (data != null)
            {
                return MAPPER.convertValue(
                        data.get("sysUser"), new TypeReference<Map<String, Object>>() {});
            }
        }
        return null;
    }

    // ========== 异步消息发送 ==========

    /**
     * 异步发送单条消息
     */
    private void asyncSendMessage(MessageDTO dto)
    {
        CompletableFuture.runAsync(() -> {
            try
            {
                messageFeignClient.sendMessage(dto, SOURCE_INNER);
                log.debug("消息发送成功, msgType={}, receiverId={}, processInstanceId={}",
                        dto.getMsgType(), dto.getReceiverId(), dto.getProcessInstanceId());
            }
            catch (Exception e)
            {
                log.warn("消息发送失败, msgType={}, receiverId={}, processInstanceId={}",
                        dto.getMsgType(), dto.getReceiverId(), dto.getProcessInstanceId(), e);
            }
        });
    }

    /**
     * 异步批量发送消息
     */
    private void asyncSendBatchMessage(List<MessageDTO> dtoList)
    {
        CompletableFuture.runAsync(() -> {
            try
            {
                messageFeignClient.sendBatchMessage(dtoList, SOURCE_INNER);
                log.debug("批量消息发送成功, size={}", dtoList.size());
            }
            catch (Exception e)
            {
                log.warn("批量消息发送失败, size={}", dtoList.size(), e);
            }
        });
    }
}
