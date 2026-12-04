package org.ledanbio.shop.order.kafka.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.apache.kafka.common.config.TopicConfig;

/**
 * Declares the topics order-service publishes to ({@code order.events}) and
 * consumes from ({@code catalog.stock.events}) (plan step 7).
 */
@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic orderEventsTopic(@Value("${app.kafka.topic.order-events:order.events}") String topic) {
        return TopicBuilder.name(topic)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic catalogStockEventsTopic(@Value("${app.kafka.topic.catalog-stock-events:catalog.stock.events}") String topic) {
        return TopicBuilder.name(topic)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic catalogStockEventsDlq(@Value("${app.kafka.topic.catalog-stock-events:catalog.stock.events}") String topic) {
        return TopicBuilder.name(topic + ".dlq")
                .partitions(3)
                .replicas(1)
                .config(TopicConfig.RETENTION_MS_CONFIG, "1209600000")
                .build();
    }
}
