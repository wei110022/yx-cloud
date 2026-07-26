package com.yx.im.controller;

import com.yx.im.common.web.controller.BaseController;
import com.yx.im.common.web.domain.AjaxResult;
import com.yx.im.domain.dto.ReadMessageDTO;
import com.yx.im.domain.dto.SendMessageDTO;
import com.yx.im.domain.vo.AtMessageVO;
import com.yx.im.entity.ImMessage;
import com.yx.im.service.MessageService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/**
 * 消息收发
 *
 * @author Yx
 */
@RestController
@RequestMapping("/message")
public class MessageController extends BaseController
{
    private final MessageService messageService;

    public MessageController(MessageService messageService)
    {
        this.messageService = messageService;
    }

    /**
     * 发送消息（text/image/file），支持@提醒 + 引用回复
     */
    @PostMapping("/send")
    public AjaxResult send(@Valid @RequestBody SendMessageDTO dto)
    {
        Long userId = getCurrentUserId();
        String username = getCurrentUsername();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        ImMessage message = messageService.sendMessage(userId, username, tenantId, dto);
        return success(message);
    }

    /**
     * 会话消息分页（游标翻页，按 id 向前）
     */
    @GetMapping("/history")
    public AjaxResult history(@RequestParam Long sessionId,
                              @RequestParam(required = false) Long beforeId,
                              @RequestParam(defaultValue = "20") Integer size)
    {
        Long tenantId = getCurrentTenantId();
        List<ImMessage> messages = messageService.getHistory(sessionId, tenantId, beforeId, size);
        return success(messages);
    }

    /**
     * 标记已读（更新 last_read_msg_id）
     */
    @PostMapping("/read")
    public AjaxResult markRead(@Valid @RequestBody ReadMessageDTO dto)
    {
        Long userId = getCurrentUserId();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        messageService.markRead(userId, tenantId, dto);
        return success();
    }

    /**
     * 我被@的消息列表
     *
     * @param onlyUnreplied 是否只看需要回复但未回复的
     */
    @GetMapping("/at/list")
    public AjaxResult myAtMessages(@RequestParam(defaultValue = "false") boolean onlyUnreplied)
    {
        Long userId = getCurrentUserId();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        List<AtMessageVO> list = messageService.listMyAtMessages(userId, tenantId, onlyUnreplied);
        return success(list);
    }

    /**
     * 查询某会话中我被@且需回复的未读数
     */
    @GetMapping("/at/count")
    public AjaxResult atUnreadCount(@RequestParam Long sessionId)
    {
        Long userId = getCurrentUserId();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        Long count = messageService.countSessionAtUnread(sessionId, userId, tenantId);
        return success(count);
    }

    /**
     * 撤回消息（2分钟内自己发的消息可撤回）
     */
    @PostMapping("/recall/{messageId}")
    public AjaxResult recall(@PathVariable Long messageId)
    {
        Long userId = getCurrentUserId();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        messageService.recallMessage(messageId, userId, tenantId);
        return success();
    }

    /**
     * 会话内搜索聊天记录（仅文本，最多返回50条，按时间倒序）
     */
    @GetMapping("/search")
    public AjaxResult search(@RequestParam Long sessionId, @RequestParam String keyword)
    {
        Long userId = getCurrentUserId();
        Long tenantId = getCurrentTenantId();
        if (userId == null)
        {
            return error("未获取到用户身份");
        }
        List<ImMessage> messages = messageService.searchMessages(sessionId, userId, tenantId, keyword);
        return success(messages);
    }
}
