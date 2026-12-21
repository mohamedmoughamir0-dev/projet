package com.example.creditservice.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Association entre un chat Telegram et un client E-Bank (créée depuis une session Angular authentifiée). */
@Entity
@Table(name = "telegram_links")
@Getter @Setter @NoArgsConstructor
public class TelegramLink {
    @Id
    private Long chatId;

    @Column(nullable = false, unique = true)
    private Long customerId;

    private String customerUsername;
    private String telegramUsername;
    private Instant linkedAt;
}
