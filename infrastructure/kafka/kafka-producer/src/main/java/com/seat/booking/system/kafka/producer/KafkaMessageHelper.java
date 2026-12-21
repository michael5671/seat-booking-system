package com.seat.booking.system.kafka.producer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.seat.booking.system.kafka.producer.exception.KafkaProducerException;
import com.seat.booking.system.outbox.OutboxStatus;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.function.BiConsumer;

@Slf4j
@Component
public class KafkaMessageHelper {

    private final ObjectMapper objectMapper;

    public KafkaMessageHelper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public <T> T getEventPayload(String payload, Class<T> outputType) {
        try {
            return objectMapper.readValue(payload, outputType);
        } catch (JsonProcessingException e) {
            log.error("Could not read {} object!", outputType.getName(), e);
            throw new KafkaProducerException("Could not read " + outputType.getName() + " object!", e);
        }
    }

    public <T, U> BiConsumer<SendResult<String, T>, Throwable> getKafkaCallback(
            String responseTopicName, T avroModel, U outboxMessage,
            BiConsumer<U, OutboxStatus> outboxCallback,
            String bookingId, String avroModelName) {
        return (result, ex) -> {
            if (ex != null) {
                log.error("Error while sending {} with message: {} and outbox type: {} to topic {}",
                        avroModelName, avroModel.toString(), outboxMessage.getClass().getName(), responseTopicName, ex);
                outboxCallback.accept(outboxMessage, OutboxStatus.FAILED);
                return;
            }

            RecordMetadata metadata = result.getRecordMetadata();
            log.info("Received successful response from Kafka for booking id: {}" +
                            " Topic: {} Partition: {} Offset: {} Timestamp: {}",
                    bookingId,
                    metadata.topic(),
                    metadata.partition(),
                    metadata.offset(),
                    metadata.timestamp());
            outboxCallback.accept(outboxMessage, OutboxStatus.COMPLETED);
        };
    }
}
