package com.seat.booking.system.seat.inventory.service.domain;

import com.seat.booking.system.kafka.config.data.KafkaConfigData;
import com.seat.booking.system.kafka.config.data.KafkaConsumerConfigData;
import com.seat.booking.system.kafka.config.data.KafkaProducerConfigData;
import com.seat.booking.system.kafka.consumer.config.KafkaConsumerConfig;
import com.seat.booking.system.kafka.producer.KafkaProducerConfig;
import com.seat.booking.system.kafka.producer.service.impl.KafkaProducerImpl;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.scheduling.annotation.EnableScheduling;

@EntityScan("com.seat.booking.system.seat.inventory.service.dataaccess")
@EnableJpaRepositories("com.seat.booking.system.seat.inventory.service.dataaccess")
@EnableKafka
@EnableScheduling
@Import({KafkaConfigData.class, KafkaConsumerConfigData.class, KafkaProducerConfigData.class,
        KafkaConsumerConfig.class, KafkaProducerConfig.class, KafkaProducerImpl.class})
@SpringBootApplication(scanBasePackages = "com.seat.booking.system.seat.inventory.service")
public class SeatInventoryServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(SeatInventoryServiceApplication.class, args);
    }
}
