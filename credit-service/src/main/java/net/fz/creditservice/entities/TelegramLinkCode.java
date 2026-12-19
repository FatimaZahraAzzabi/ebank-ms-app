package net.fz.creditservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.*;

import java.time.Instant;

/** Code a usage unique genere depuis une session Angular authentifiee. */
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TelegramLinkCode {

    @Id
    private String code;

    @Column(nullable = false)
    private String customerSub;

    private String customerUsername;

    @Column(nullable = false)
    private Instant expiresAt;
}
