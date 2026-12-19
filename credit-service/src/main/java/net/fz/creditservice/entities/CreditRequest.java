package net.fz.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "credit_request")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Reference communiquee au client, utilisee aussi comme cle Kafka. */
    @Column(nullable = false, unique = true, updatable = false)
    private String reference;

    /** Identite verifiee du client : claim "sub" du jeton Keycloak. */
    @Column(nullable = false, updatable = false)
    private String customerSub;

    private String customerUsername;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private int durationMonths;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CreditStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Channel channel;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant decidedAt;

    @Column(length = 500)
    private String decisionReason;

    private String decidedBy;

    /** Identifiants uniques des evenements Kafka (permettent le rejeu a l'identique). */
    @Column(nullable = false, updatable = false)
    private String createdEventId;

    private String decisionEventId;

    /** Verrouillage optimiste : deux conseillers ne peuvent pas traiter la meme demande. */
    @Version
    private Long version;
}
