package com.seat.booking.system.payment.service.domain;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@EnableJpaRepositories(basePackages = "com.seat.booking.system.payment.service.dataaccess")
@EntityScan(basePackages = "com.seat.booking.system.payment.service.dataaccess")
@SpringBootApplication(scanBasePackages = "com.seat.booking.system")
public class PaymentServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(PaymentServiceApplication.class, args);
    }
}
