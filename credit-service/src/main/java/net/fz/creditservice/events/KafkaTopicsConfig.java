package net.fz.creditservice.events;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicsConfig {

    @Bean
    NewTopic creditCreatedTopic(@Value("${ebank.kafka.topics.created}") String name) {
        return TopicBuilder.name(name).partitions(1).replicas(1).build();
    }

    @Bean
    NewTopic creditDecidedTopic(@Value("${ebank.kafka.topics.decided}") String name) {
        return TopicBuilder.name(name).partitions(1).replicas(1).build();
    }
}
