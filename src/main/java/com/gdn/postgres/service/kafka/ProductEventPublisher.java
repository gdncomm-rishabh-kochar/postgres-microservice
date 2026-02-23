package com.gdn.postgres.service.kafka;

import com.gdn.postgres.dto.event.ProductCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ProductEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${kafka.topic.product-created}")
    private String topic;

    public void publishProductCreated(ProductCreatedEvent event) {
        kafkaTemplate.send(topic, String.valueOf(event.getId()), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish product-created event for id={}: {}",
                                event.getId(), ex.getMessage(), ex);
                    } else {
                        log.info("Published product-created event for id={} to partition={} offset={}",
                                event.getId(),
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    }
                });
    }
}