package com.yx.common.api.factory;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;
import com.yx.common.core.domain.R;
import com.yx.common.api.RemoteMessageService;
import com.yx.common.api.domain.MessageDTO;

/**
 * 消息服务降级处理
 * 
 * @author yx
 */
@Component
public class RemoteMessageFallbackFactory implements FallbackFactory<RemoteMessageService>
{
    private static final Logger log = LoggerFactory.getLogger(RemoteMessageFallbackFactory.class);

    @Override
    public RemoteMessageService create(Throwable throwable)
    {
        log.error("消息服务调用失败:{}", throwable.getMessage());
        return new RemoteMessageService()
        {
            @Override
            public R<Void> sendMessage(MessageDTO messageDTO, String source)
            {
                return R.fail("消息发送失败:" + throwable.getMessage());
            }

            @Override
            public R<Void> sendBatchMessage(List<MessageDTO> messageDTOList, String source)
            {
                return R.fail("批量消息发送失败:" + throwable.getMessage());
            }
        };
    }
}
