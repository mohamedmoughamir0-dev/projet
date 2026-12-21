package com.example.creditservice.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Code à usage unique généré dans Angular pour lier un compte Telegram. */
@Entity
@Table(name = "telegram_link_codes")
@Getter @Setter @NoArgsConstructor
public class LinkCode {
    @Id
    private String code;

    @Column(nullable = false)
    private Long customerId;

    private String customerUsername;

    @Column(nullable = false)
    private Instant expiresAt;
}
