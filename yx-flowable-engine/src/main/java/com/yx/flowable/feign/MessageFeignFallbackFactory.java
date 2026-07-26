package com.yx.flowable.feign;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;
import com.yx.flowable.common.web.domain.AjaxResult;
import com.yx.flowable.domain.approval.MessageDTO;

/**
 * 消息服务 Feign 降级处理工厂
 * <p>
 * 当 yx-system 消息服务不可用时，记录警告日志并返回错误 AjaxResult，
 * 避免流程引擎因消息服务故障而阻塞审批主流程。
 * </p>
 *
 * @author YX
 */
@Component
public class MessageFeignFallbackFactory implements FallbackFactory<MessageFeignClient>
{
    private static final Logger log = LoggerFactory.getLogger(MessageFeignFallbackFactory.class);

    @Override
    public MessageFeignClient create(Throwable cause)
    {
        log.warn("消息服务调用失败: {}", cause.getMessage(), cause);

        return new MessageFeignClient()
        {
            @Override
            public AjaxResult sendMessage(MessageDTO messageDTO, String source)
            {
                log.warn("消息服务降级 - sendMessage, messageDTO={}", messageDTO);
                return AjaxResult.error("消息服务不可用");
            }

            @Override
            public AjaxResult sendBatchMessage(List<MessageDTO> messageDTOList, String source)
            {
                log.warn("消息服务降级 - sendBatchMessage, size={}", messageDTOList != null ? messageDTOList.size() : 0);
                return AjaxResult.error("消息服务不可用");
            }
        };
    }
}
