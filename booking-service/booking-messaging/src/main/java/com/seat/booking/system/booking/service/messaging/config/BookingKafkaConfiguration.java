package com.seat.booking.system.booking.service.messaging.config;

import com.seat.booking.system.kafka.config.data.KafkaConfigData;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;

import java.util.Map;

@Configuration(proxyBeanMethods = false)
public class BookingKafkaConfiguration {
    public static final String COMMANDS = "ticket-seat-hold-commands";
    public static final String RESULTS = "ticket-seat-hold-results";
    public static final String PAYMENT_REQUESTS = "ticket-payment-request";
    public static final String PAYMENT_RESULTS = "ticket-payment-response";

    @Bean
    KafkaAdmin ticketKafkaAdmin(KafkaConfigData configuration) {
        return new KafkaAdmin(Map.of(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG,
                configuration.getBootstrapServers()));
    }

    @Bean
    KafkaAdmin.NewTopics ticketTopics(KafkaConfigData configuration) {
        return new KafkaAdmin.NewTopics(topic(COMMANDS, configuration), topic(RESULTS, configuration),
                topic(PAYMENT_REQUESTS, configuration), topic(PAYMENT_RESULTS, configuration));
    }

    private NewTopic topic(String name, KafkaConfigData configuration) {
        return TopicBuilder.name(name).partitions(configuration.getNumOfPartitions())
                .replicas(configuration.getReplicationFactor()).build();
    }
}
