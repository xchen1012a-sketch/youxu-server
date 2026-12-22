package com.youxu.framework.sse.config;

import com.youxu.framework.sse.core.sender.kafka.KafkaSseMessageConsumer;
import com.youxu.framework.sse.core.sender.kafka.KafkaSseMessageSender;
import com.youxu.framework.sse.core.sender.local.LocalSseMessageSender;
import com.youxu.framework.sse.core.sender.rabbitmq.RabbitMQSseMessageConsumer;
import com.youxu.framework.sse.core.sender.rabbitmq.RabbitMQSseMessageSender;
import com.youxu.framework.sse.core.sender.redis.RedisSseMessageConsumer;
import com.youxu.framework.sse.core.sender.redis.RedisSseMessageSender;
import com.youxu.framework.sse.core.sender.rocketmq.RocketMQSseMessageConsumer;
import com.youxu.framework.sse.core.sender.rocketmq.RocketMQSseMessageSender;
import com.youxu.framework.mq.redis.config.YouxuRedisMQConsumerAutoConfiguration;
import com.youxu.framework.mq.redis.core.RedisMQTemplate;
import com.youxu.framework.sse.core.controller.SseController;
import com.youxu.framework.sse.core.session.SseEmitterSessionManager;
import com.youxu.framework.sse.core.scheduler.SseHeartbeatScheduler;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.util.Assert;

/**
 * SSE 自动配置，默认关闭，通过 youxu.sse.enable=true 开启
 *
 * 1. 消息发送器按 youxu.sse.sender-type 创建，MQ 使用 youxu.sse.sender-xxx 配置，与 WebSocket 的发送器、消息、Consumer 相互独立
 * 2. Bean 名称统一使用 youxuSse 前缀，与 AI 等模块自有的 SSE 生成流隔离
 */
@AutoConfiguration(before = YouxuRedisMQConsumerAutoConfiguration.class) // before YouxuRedisMQConsumerAutoConfiguration 的原因是，需要保证 RedisSseMessageConsumer 先创建，才能创建 RedisMessageListenerContainer
@ConditionalOnProperty(prefix = "youxu.sse", name = "enable", havingValue = "true")
@EnableConfigurationProperties(SseProperties.class)
public class YouxuSseAutoConfiguration {

    @Bean
    public SseEmitterSessionManager youxuSseEmitterSessionManager(SseProperties sseProperties) {
        return new SseEmitterSessionManager(sseProperties.getSendTimeout().toMillis());
    }

    @Bean
    public SseHeartbeatScheduler youxuSseHeartbeatScheduler(SseEmitterSessionManager youxuSseEmitterSessionManager,
                                                            SseProperties sseProperties) {
        return new SseHeartbeatScheduler(youxuSseEmitterSessionManager,
                sseProperties.getHeartbeatInterval().toMillis(), sseProperties.getSendTimeout().toMillis());
    }

    @Bean
    public SseController youxuSseController(SseEmitterSessionManager youxuSseEmitterSessionManager,
                                            SseProperties sseProperties) {
        return new SseController(youxuSseEmitterSessionManager, sseProperties);
    }

    // ==================== Sender 相关 ====================

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(prefix = "youxu.sse", name = "sender-type", havingValue = "local", matchIfMissing = true)
    public static class LocalSseMessageSenderConfiguration {

        @Bean
        public LocalSseMessageSender youxuSseMessageSender(SseEmitterSessionManager youxuSseEmitterSessionManager,
                                                           SseProperties sseProperties) {
            return new LocalSseMessageSender(youxuSseEmitterSessionManager,
                    sseProperties.getSendTimeout().toMillis(), sseProperties.getMaxSendFailures());
        }

    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(prefix = "youxu.sse", name = "sender-type", havingValue = "redis")
    public static class RedisSseMessageSenderConfiguration {

        @Bean
        public RedisSseMessageSender youxuSseMessageSender(SseEmitterSessionManager youxuSseEmitterSessionManager,
                                                           SseProperties sseProperties, RedisMQTemplate redisMQTemplate) {
            return new RedisSseMessageSender(youxuSseEmitterSessionManager,
                    sseProperties.getSendTimeout().toMillis(), sseProperties.getMaxSendFailures(), redisMQTemplate);
        }

        @Bean
        public RedisSseMessageConsumer youxuSseRedisMessageConsumer(RedisSseMessageSender youxuSseMessageSender) {
            return new RedisSseMessageConsumer(youxuSseMessageSender);
        }

    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(prefix = "youxu.sse", name = "sender-type", havingValue = "rocketmq")
    public static class RocketMQSseMessageSenderConfiguration {

        @Bean
        public RocketMQSseMessageSender youxuSseMessageSender(SseEmitterSessionManager youxuSseEmitterSessionManager,
                                                              SseProperties sseProperties, RocketMQTemplate rocketMQTemplate) {
            String topic = sseProperties.getSenderRocketmq().getTopic();
            Assert.hasText(topic, "youxu.sse.sender-rocketmq.topic 不能为空");
            return new RocketMQSseMessageSender(youxuSseEmitterSessionManager,
                    sseProperties.getSendTimeout().toMillis(), sseProperties.getMaxSendFailures(), rocketMQTemplate, topic);
        }

        @Bean
        public RocketMQSseMessageConsumer youxuSseRocketMQMessageConsumer(RocketMQSseMessageSender youxuSseMessageSender) {
            return new RocketMQSseMessageConsumer(youxuSseMessageSender);
        }

    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(prefix = "youxu.sse", name = "sender-type", havingValue = "rabbitmq")
    public static class RabbitMQSseMessageSenderConfiguration {

        @Bean
        public RabbitMQSseMessageSender youxuSseMessageSender(SseEmitterSessionManager youxuSseEmitterSessionManager,
                                                              SseProperties sseProperties, RabbitTemplate rabbitTemplate,
                                                              @Qualifier("youxuSseTopicExchange") TopicExchange youxuSseTopicExchange) {
            return new RabbitMQSseMessageSender(youxuSseEmitterSessionManager,
                    sseProperties.getSendTimeout().toMillis(), sseProperties.getMaxSendFailures(), rabbitTemplate, youxuSseTopicExchange);
        }

        @Bean
        public RabbitMQSseMessageConsumer youxuSseRabbitMQMessageConsumer(RabbitMQSseMessageSender youxuSseMessageSender) {
            return new RabbitMQSseMessageConsumer(youxuSseMessageSender);
        }

        /**
         * 创建 SSE 使用的 Topic Exchange
         */
        @Bean
        public TopicExchange youxuSseTopicExchange(SseProperties sseProperties) {
            String exchange = sseProperties.getSenderRabbitmq().getExchange();
            Assert.hasText(exchange, "youxu.sse.sender-rabbitmq.exchange 不能为空");
            return new TopicExchange(exchange,
                    true,  // durable: 是否持久化
                    false);  // exclusive: 是否排它
        }

    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(prefix = "youxu.sse", name = "sender-type", havingValue = "kafka")
    public static class KafkaSseMessageSenderConfiguration {

        @Bean
        public KafkaSseMessageSender youxuSseMessageSender(SseEmitterSessionManager youxuSseEmitterSessionManager,
                                                           SseProperties sseProperties, KafkaTemplate<Object, Object> kafkaTemplate) {
            String topic = sseProperties.getSenderKafka().getTopic();
            Assert.hasText(topic, "youxu.sse.sender-kafka.topic 不能为空");
            return new KafkaSseMessageSender(youxuSseEmitterSessionManager,
                    sseProperties.getSendTimeout().toMillis(), sseProperties.getMaxSendFailures(), kafkaTemplate, topic);
        }

        @Bean
        public KafkaSseMessageConsumer youxuSseKafkaMessageConsumer(KafkaSseMessageSender youxuSseMessageSender) {
            return new KafkaSseMessageConsumer(youxuSseMessageSender);
        }

    }

}
