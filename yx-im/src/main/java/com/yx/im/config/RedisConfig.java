package com.yx.im.config;

import com.yx.im.websocket.ImMessageBroker;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.listener.adapter.MessageListenerAdapter;

/**
 * Redis 配置（Pub/Sub 监听）
 *
 * @author Yx
 */
@Configuration
public class RedisConfig
{
    @Bean
    public RedisMessageListenerContainer redisMessageListenerContainer(
            RedisConnectionFactory connectionFactory,
            MessageListenerAdapter imMessageListenerAdapter)
    {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(imMessageListenerAdapter, ImMessageBroker.topic());
        return container;
    }

    @Bean
    public MessageListenerAdapter imMessageListenerAdapter(ImMessageBroker broker)
    {
        return new MessageListenerAdapter(broker, "onReceiveBroadcast");
    }
}
