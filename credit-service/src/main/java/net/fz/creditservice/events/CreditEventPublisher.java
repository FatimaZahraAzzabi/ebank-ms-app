package net.fz.creditservice.events;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.json.JsonMapper;

/**
 * Publie les evenements Kafka APRES le commit de la transaction : si l'enregistrement
 * en base echoue, aucun evenement n'est emis. La cle Kafka est la reference de la demande.
 */
@Slf4j
@Component
public class CreditEventPublisher {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final String createdTopic;
    private final String decidedTopic;

    public CreditEventPublisher(KafkaTemplate<String, String> kafkaTemplate,
                                @Value("${ebank.kafka.topics.created}") String createdTopic,
                                @Value("${ebank.kafka.topics.decided}") String decidedTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.createdTopic = createdTopic;
        this.decidedTopic = decidedTopic;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCreditEvent(CreditEvent event) {
        publish(event);
    }

    /** Aussi utilise pour rejouer un evenement a l'identique (meme eventId). */
    public void publish(CreditEvent event) {
        String topic = event.eventType() == CreditEventType.CREDIT_REQUEST_CREATED ? createdTopic : decidedTopic;
        String payload = MAPPER.writeValueAsString(event);
        kafkaTemplate.send(topic, event.reference(), payload).whenComplete((result, error) -> {
            if (error != null) {
                log.error("Echec de publication Kafka {} (ref={}, eventId={})",
                        event.eventType(), event.reference(), event.eventId(), error);
            } else {
                log.info("Evenement {} publie : topic={} cle={} eventId={} offset={}",
                        event.eventType(), topic, event.reference(), event.eventId(),
                        result.getRecordMetadata().offset());
            }
        });
    }
}
