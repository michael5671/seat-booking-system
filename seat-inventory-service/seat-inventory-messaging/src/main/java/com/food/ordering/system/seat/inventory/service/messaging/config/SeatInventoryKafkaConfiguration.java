package com.food.ordering.system.seat.inventory.service.messaging.config;

import com.food.ordering.system.kafka.config.data.KafkaConfigData;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;

import java.util.Map;

@Configuration(proxyBeanMethods = false)
public class SeatInventoryKafkaConfiguration {
    public static final String COMMANDS = "ticket-seat-hold-commands";
    public static final String RESULTS = "ticket-seat-hold-results";

    @Bean
    KafkaAdmin ticketKafkaAdmin(KafkaConfigData configuration) {
        return new KafkaAdmin(Map.of(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG,
                configuration.getBootstrapServers()));
    }

    @Bean
    KafkaAdmin.NewTopics ticketTopics(KafkaConfigData configuration) {
        return new KafkaAdmin.NewTopics(topic(COMMANDS, configuration), topic(RESULTS, configuration));
    }

    private NewTopic topic(String name, KafkaConfigData configuration) {
        return TopicBuilder.name(name).partitions(configuration.getNumOfPartitions())
                .replicas(configuration.getReplicationFactor()).build();
    }
}
