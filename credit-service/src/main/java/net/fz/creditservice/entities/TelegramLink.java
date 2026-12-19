package net.fz.creditservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.*;

import java.time.Instant;

/** Association chat Telegram <-> identite E-Bank verifiee (sub Keycloak). */
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TelegramLink {

    @Id
    private Long chatId;

    @Column(nullable = false)
    private String customerSub;

    private String customerUsername;

    @Column(nullable = false)
    private Instant linkedAt;
}
