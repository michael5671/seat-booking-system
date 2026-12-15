package com.food.ordering.system.seat.inventory.service.domain;

import com.food.ordering.system.kafka.config.data.KafkaConfigData;
import com.food.ordering.system.kafka.config.data.KafkaConsumerConfigData;
import com.food.ordering.system.kafka.config.data.KafkaProducerConfigData;
import com.food.ordering.system.kafka.consumer.config.KafkaConsumerConfig;
import com.food.ordering.system.kafka.producer.KafkaProducerConfig;
import com.food.ordering.system.kafka.producer.service.impl.KafkaProducerImpl;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.scheduling.annotation.EnableScheduling;

@EntityScan("com.food.ordering.system.seat.inventory.service.dataaccess")
@EnableJpaRepositories("com.food.ordering.system.seat.inventory.service.dataaccess")
@EnableKafka
@EnableScheduling
@Import({KafkaConfigData.class, KafkaConsumerConfigData.class, KafkaProducerConfigData.class,
        KafkaConsumerConfig.class, KafkaProducerConfig.class, KafkaProducerImpl.class})
@SpringBootApplication(scanBasePackages = "com.food.ordering.system.seat.inventory.service")
public class SeatInventoryServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(SeatInventoryServiceApplication.class, args);
    }
}
