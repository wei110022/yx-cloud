package com.yx.flowable.feign;

import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import com.yx.flowable.common.web.domain.AjaxResult;
import com.yx.flowable.domain.approval.MessageDTO;

/**
 * 消息服务 Feign 客户端
 * <p>
 * 流程引擎通过此客户端调用 yx-system 的消息发送 REST API。
 * 对应 yx-system 的 SysMessageController @InnerAuth 接口。
 * </p>
 *
 * @author YX
 */
@FeignClient(name = "yx-system", contextId = "messageFeignClient", fallbackFactory = MessageFeignFallbackFactory.class)
public interface MessageFeignClient
{
    /**
     * 发送单条消息
     *
     * @param messageDTO 消息传输对象
     * @param source     请求来源标识，传 "inner" 表示内部调用
     * @return 结果
     */
    @PostMapping("/message/send")
    AjaxResult sendMessage(@RequestBody MessageDTO messageDTO,
                           @RequestHeader("from-source") String source);

    /**
     * 批量发送消息
     *
     * @param messageDTOList 消息传输对象列表
     * @param source         请求来源标识，传 "inner" 表示内部调用
     * @return 结果
     */
    @PostMapping("/message/send-batch")
    AjaxResult sendBatchMessage(@RequestBody List<MessageDTO> messageDTOList,
                                @RequestHeader("from-source") String source);
}
