package com.yx.common.api;

import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import com.yx.common.core.constant.SecurityConstants;
import com.yx.common.core.constant.ServiceNameConstants;
import com.yx.common.core.domain.R;
import com.yx.common.api.domain.MessageDTO;
import com.yx.common.api.factory.RemoteMessageFallbackFactory;

/**
 * 消息服务
 * 
 * @author yx
 */
@FeignClient(contextId = "remoteMessageService", value = ServiceNameConstants.SYSTEM_SERVICE, fallbackFactory = RemoteMessageFallbackFactory.class)
public interface RemoteMessageService
{
    /**
     * 发送单条消息
     *
     * @param messageDTO 消息传输对象
     * @param source 请求来源
     * @return 结果
     */
    @PostMapping("/message/send")
    public R<Void> sendMessage(@RequestBody MessageDTO messageDTO, @RequestHeader(SecurityConstants.FROM_SOURCE) String source);

    /**
     * 批量发送消息
     *
     * @param messageDTOList 消息传输对象列表
     * @param source 请求来源
     * @return 结果
     */
    @PostMapping("/message/send-batch")
    public R<Void> sendBatchMessage(@RequestBody List<MessageDTO> messageDTOList, @RequestHeader(SecurityConstants.FROM_SOURCE) String source);
}
