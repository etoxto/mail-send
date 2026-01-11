package com.company.mail.send.kafka;

import com.company.mail.send.dto.OutgoingMailEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class OutgoingMailProducer {

    private final KafkaTemplate<Object, Object> kafkaTemplate;
    private final String outgoingMailTopic;

    public OutgoingMailProducer(KafkaTemplate<Object, Object> kafkaTemplate,
                                @Value("${app.kafka.topics.outgoing-mail}") String outgoingMailTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.outgoingMailTopic = outgoingMailTopic;
    }

    public void publish(OutgoingMailEvent event) {
        kafkaTemplate.send(outgoingMailTopic, event.getMessageId().toString(), event);
        kafkaTemplate.flush();
    }
}
