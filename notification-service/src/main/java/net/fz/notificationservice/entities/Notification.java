package net.fz.notificationservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "notification",
        uniqueConstraints = @UniqueConstraint(name = "uk_notification_event_id", columnNames = "eventId"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant de l'evenement Kafka : la contrainte d'unicite garantit l'idempotence. */
    @Column(nullable = false, updatable = false)
    private String eventId;

    @Column(nullable = false)
    private String reference;

    @Column(nullable = false)
    private String customerSub;

    /** ACCEPTED ou REFUSED */
    @Column(nullable = false)
    private String decision;

    @Column(nullable = false, length = 1000)
    private String message;

    @Column(nullable = false)
    private Instant createdAt;

    private boolean readByCustomer;
}
