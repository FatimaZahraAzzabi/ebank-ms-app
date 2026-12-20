package net.fz.notificationservice.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.fz.notificationservice.dto.CreditDecisionEvent;
import net.fz.notificationservice.service.NotificationService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Consomme les evenements de decision. Le groupe "notification-service" memorise son offset :
 * si le service est arrete pendant une decision, il rattrape les messages au redemarrage.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DecisionEventListener {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private final NotificationService notificationService;

    @KafkaListener(topics = "${ebank.kafka.topics.decided}")
    public void onDecision(ConsumerRecord<String, String> record) {
        CreditDecisionEvent event;
        try {
            event = MAPPER.readValue(record.value(), CreditDecisionEvent.class);
        } catch (RuntimeException e) {
            log.error("Message illisible ignore (offset={}, cle={}) : {}", record.offset(), record.key(), e.getMessage());
            return;
        }
        if (event.eventId() == null || event.customerSub() == null) {
            log.error("Evenement incomplet ignore (offset={})", record.offset());
            return;
        }
        try {
            notificationService.createIfAbsent(event);
        } catch (DataIntegrityViolationException e) {
            // Deux livraisons concurrentes du meme evenement : la contrainte d'unicite protege
            log.info("Doublon detecte par la contrainte d'unicite : eventId={}", event.eventId());
        }
    }
}
