package com.yx.system.message.controller;

import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.yx.common.core.domain.R;
import com.yx.common.core.web.controller.BaseController;
import com.yx.common.core.web.domain.AjaxResult;
import com.yx.common.core.web.page.TableDataInfo;
import com.yx.common.security.annotation.InnerAuth;
import com.yx.common.security.annotation.RequiresPermissions;
import com.yx.common.security.utils.SecurityUtils;
import com.yx.system.message.domain.MessageDTO;
import com.yx.system.message.domain.MessageVO;
import com.yx.system.message.domain.SysMessage;
import com.yx.system.message.enums.MessageTypeEnum;
import com.yx.system.message.service.IMessageSendService;
import com.yx.system.message.service.ISysMessageService;

/**
 * 系统消息 信息操作处理
 *
 * @author YX
 */
@RestController
@RequestMapping("/message")
public class SysMessageController extends BaseController
{
    @Autowired
    private ISysMessageService sysMessageService;

    @Autowired
    private IMessageSendService messageSendService;

    /**
     * 查询当前用户消息分页列表
     */
    @GetMapping("/list")
    public TableDataInfo list(
            @RequestParam(required = false) String msgType,
            @RequestParam(required = false) Integer isRead)
    {
        startPage();
        Long userId = SecurityUtils.getUserId();
        SysMessage query = new SysMessage();
        query.setReceiverId(userId);
        query.setMsgType(msgType);
        // isRead 仅接受 0（未读）或 1（已读），其他值忽略
        if (isRead != null && (isRead == 0 || isRead == 1))
        {
            query.setIsRead(isRead);
        }
        List<SysMessage> list = sysMessageService.selectMessageList(query);
        TableDataInfo dataTable = getDataTable(list);
        dataTable.setRows(convertToVoList(list));
        return dataTable;
    }

    /**
     * 获取当前用户未读消息数量
     */
    @GetMapping("/unread-count")
    public AjaxResult getUnreadCount()
    {
        Long userId = SecurityUtils.getUserId();
        int count = sysMessageService.countUnread(userId);
        return success(count);
    }

    /**
     * 标记单条消息已读
     */
    @PutMapping("/read/{id}")
    public AjaxResult markRead(@PathVariable Long id)
    {
        Long userId = SecurityUtils.getUserId();
        return toAjax(sysMessageService.markRead(id, userId));
    }

    /**
     * 全部标记已读
     */
    @PutMapping("/read-all")
    public AjaxResult markAllRead()
    {
        Long userId = SecurityUtils.getUserId();
        return toAjax(sysMessageService.markAllRead(userId));
    }

    /**
     * 批量删除消息
     */
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        Long userId = SecurityUtils.getUserId();
        return toAjax(sysMessageService.deleteByIds(ids, userId));
    }

    /**
     * 发送单条消息（内部 Feign 调用）
     */
    @InnerAuth
    @PostMapping("/send")
    public R<Void> sendMessage(@RequestBody MessageDTO messageDTO)
    {
        messageSendService.sendMessage(messageDTO);
        return R.ok();
    }

    /**
     * 批量发送消息（内部 Feign 调用）
     */
    @InnerAuth
    @PostMapping("/send-batch")
    public R<Void> sendBatchMessage(@RequestBody List<MessageDTO> messageDTOList)
    {
        messageSendService.sendBatchMessage(messageDTOList);
        return R.ok();
    }

    /**
     * 将 SysMessage 列表转换为 MessageVO 列表
     */
    private List<MessageVO> convertToVoList(List<SysMessage> messages)
    {
        List<MessageVO> voList = new ArrayList<>(messages.size());
        for (SysMessage msg : messages)
        {
            MessageVO vo = new MessageVO();
            vo.setId(String.valueOf(msg.getId()));
            vo.setMsgType(msg.getMsgType());
            MessageTypeEnum typeEnum = MessageTypeEnum.getByCode(msg.getMsgType());
            vo.setMsgTypeLabel(typeEnum != null ? typeEnum.getLabel() : msg.getMsgType());
            vo.setTitle(msg.getTitle());
            vo.setContent(msg.getContent());
            vo.setSenderId(msg.getSenderId());
            vo.setSenderName(msg.getSenderName());
            vo.setProcessInstanceId(msg.getProcessInstanceId());
            vo.setProcessName(msg.getProcessName());
            vo.setTaskId(msg.getTaskId());
            vo.setIsRead(msg.getIsRead());
            vo.setCreateTime(msg.getCreateTime());
            voList.add(vo);
        }
        return voList;
    }
}
