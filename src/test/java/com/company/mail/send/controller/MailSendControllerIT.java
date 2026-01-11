package com.company.mail.send.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.company.mail.send.dto.OutgoingMailEvent;
import com.company.mail.send.entity.MessageEntity;
import com.company.mail.send.model.MessageStatus;
import com.company.mail.send.repository.MessageRepository;
import java.time.Duration;
import java.util.Map;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.TestPropertySource;
import org.springframework.web.client.RestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EmbeddedKafka(partitions = 1, topics = "outgoing-mail")
@TestPropertySource(properties = {
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "app.kafka.topics.outgoing-mail=outgoing-mail"
})
class MailSendControllerIT {

    @LocalServerPort
    private int port;

    private RestClient restClient;

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private EmbeddedKafkaBroker embeddedKafkaBroker;

    @AfterEach
    void cleanup() {
        messageRepository.deleteAll();
    }

    @BeforeEach
    void setUpClient() {
        restClient = RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .build();
    }

    @Test
    void sendMail_persistsMessageAndPublishesEvent() {
        String requestBody = """
                {
                  \"userId\":100,
                  \"fromAddr\":\"sender@example.org\",
                  \"toAddrs\":[\"user1@example.org\"],
                  \"ccAddrs\":[\"cc@example.org\"],
                  \"subject\":\"Integration test\",
                  \"bodyText\":\"text\",
                  \"bodyHtml\":\"<p>html</p>\"
                }
                """;

        ResponseEntity<Map> response = restClient.post()
                .uri("/mail/send")
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .toEntity(Map.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        Long messageId = ((Number) response.getBody().get("messageId")).longValue();

        MessageEntity entity = messageRepository.findById(messageId).orElseThrow();
        assertThat(entity.getStatus()).isEqualTo(MessageStatus.QUEUED);
        assertThat(entity.isDraft()).isFalse();
        assertThat(entity.getToAddrs()).containsExactly("user1@example.org");

        OutgoingMailEvent event = consumeEventFor(messageId);
        assertThat(event.getMessageId()).isEqualTo(messageId);
        assertThat(event.getUserId()).isEqualTo(100L);
        assertThat(event.getTo()).containsExactly("user1@example.org");
        assertThat(event.getCc()).containsExactly("cc@example.org");
        assertThat(event.getBodyHtml()).isEqualTo("<p>html</p>");
    }

    @Test
    void draftLifecycle_allowsUpdateAndSend() {
        String draftRequest = """
                {
                  \"userId\":200,
                  \"fromAddr\":\"draft@example.org\",
                  \"subject\":\"Draft subject\"
                }
                """;

        ResponseEntity<Map> createResponse = restClient.post()
                .uri("/mail/drafts")
                .contentType(MediaType.APPLICATION_JSON)
                .body(draftRequest)
                .retrieve()
                .toEntity(Map.class);
        assertThat(createResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long draftId = ((Number) createResponse.getBody().get("messageId")).longValue();

        String updateRequest = """
                {
                  \"userId\":200,
                  \"fromAddr\":\"draft@example.org\",
                  \"toAddrs\":[\"recipient@example.org\"],
                  \"subject\":\"Updated subject\",
                  \"bodyText\":\"Updated text\"
                }
                """;

        ResponseEntity<Map> updateResponse = restClient.method(HttpMethod.PUT)
                .uri("/mail/drafts/" + draftId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(updateRequest)
                .retrieve()
                .toEntity(Map.class);
        assertThat(updateResponse.getStatusCode()).isEqualTo(HttpStatus.OK);

        MessageEntity updated = messageRepository.findById(draftId).orElseThrow();
        assertThat(updated.isDraft()).isTrue();
        assertThat(updated.getToAddrs()).containsExactly("recipient@example.org");
        assertThat(updated.getSubject()).isEqualTo("Updated subject");

        ResponseEntity<Map> sendResponse = restClient.post()
                .uri("/mail/drafts/" + draftId + "/send")
                .retrieve()
                .toEntity(Map.class);
        assertThat(sendResponse.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);

        MessageEntity sent = messageRepository.findById(draftId).orElseThrow();
        assertThat(sent.isDraft()).isFalse();
        assertThat(sent.getStatus()).isEqualTo(MessageStatus.QUEUED);

        OutgoingMailEvent event = consumeEventFor(draftId);
        assertThat(event.getMessageId()).isEqualTo(draftId);
        assertThat(event.getTo()).containsExactly("recipient@example.org");
        assertThat(event.getSubject()).isEqualTo("Updated subject");
    }

    private OutgoingMailEvent consumeEventFor(Long expectedMessageId) {
        Map<String, Object> consumerProps = KafkaTestUtils.consumerProps(
                java.util.UUID.randomUUID().toString(),
                "true",
                embeddedKafkaBroker);
        consumerProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        consumerProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JsonDeserializer.class);
        consumerProps.put(JsonDeserializer.TRUSTED_PACKAGES, "*");
        consumerProps.put(JsonDeserializer.VALUE_DEFAULT_TYPE, OutgoingMailEvent.class);
        consumerProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        DefaultKafkaConsumerFactory<String, OutgoingMailEvent> consumerFactory =
                new DefaultKafkaConsumerFactory<>(consumerProps);
        Consumer<String, OutgoingMailEvent> consumer = consumerFactory.createConsumer();
        consumer.subscribe(java.util.Collections.singleton("outgoing-mail"));
        try {
            long deadline = System.currentTimeMillis() + Duration.ofSeconds(10).toMillis();
            while (System.currentTimeMillis() < deadline) {
                org.apache.kafka.clients.consumer.ConsumerRecords<String, OutgoingMailEvent> records =
                        consumer.poll(Duration.ofMillis(500));
                for (org.apache.kafka.clients.consumer.ConsumerRecord<String, OutgoingMailEvent> record : records) {
                    if (record.value() != null && expectedMessageId.equals(record.value().getMessageId())) {
                        return record.value();
                    }
                }
            }
            throw new IllegalStateException("Outgoing mail event not received for id " + expectedMessageId);
        } finally {
            consumer.close();
        }
    }

}
