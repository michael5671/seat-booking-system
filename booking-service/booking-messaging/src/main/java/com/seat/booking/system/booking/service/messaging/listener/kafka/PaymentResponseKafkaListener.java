package com.seat.booking.system.booking.service.messaging.listener.kafka;

import com.seat.booking.system.booking.service.domain.ports.input.message.listener.PaymentResponseMessageListener;
import com.seat.booking.system.booking.service.messaging.config.BookingKafkaConfiguration;
import com.seat.booking.system.domain.valueobject.PaymentStatus;
import com.seat.booking.system.kafka.ticket.avro.model.PaymentResponseAvroModel;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.listener.BatchListenerFailedException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
class PaymentResponseKafkaListener {
    private final PaymentResponseMessageListener listener;

    PaymentResponseKafkaListener(PaymentResponseMessageListener listener) {
        this.listener = listener;
    }

    @KafkaListener(topics = BookingKafkaConfiguration.PAYMENT_RESULTS, groupId = "${ticket.payment-consumer-group:booking-payment-results}")
    public void receive(List<PaymentResponseAvroModel> messages) {
        for (int index = 0; index < messages.size(); index++) {
            try {
                var message = messages.get(index);
                listener.applyPaymentResult(new PaymentResponseMessageListener.Result(
                        UUID.fromString(message.getSagaId()), UUID.fromString(message.getBookingId()),
                        UUID.fromString(message.getCustomerId()), message.getPrice(),
                        PaymentStatus.valueOf(message.getPaymentStatus().name()),
                        String.join("; ", message.getFailureMessages())));
            } catch (RuntimeException failure) {
                throw new BatchListenerFailedException("Could not process payment response", failure, index);
            }
        }
    }
}
