package net.fz.creditservice.service;

import lombok.RequiredArgsConstructor;
import net.fz.creditservice.entities.TelegramLink;
import net.fz.creditservice.entities.TelegramLinkCode;
import net.fz.creditservice.repositories.TelegramLinkCodeRepository;
import net.fz.creditservice.repositories.TelegramLinkRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class TelegramLinkService {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Duration CODE_TTL = Duration.ofMinutes(10);

    private final TelegramLinkCodeRepository codeRepository;
    private final TelegramLinkRepository linkRepository;

    /** Appele depuis Angular (client authentifie) : genere un code a usage unique valable 10 minutes. */
    @Transactional
    public TelegramLinkCode generateCode(String customerSub, String customerUsername) {
        codeRepository.deleteByCustomerSub(customerSub);
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            code.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return codeRepository.save(TelegramLinkCode.builder()
                .code(code.toString())
                .customerSub(customerSub)
                .customerUsername(customerUsername)
                .expiresAt(Instant.now().plus(CODE_TTL))
                .build());
    }

    /** Appele par le chatbot (via MCP) quand le client envoie /link CODE dans Telegram. */
    @Transactional
    public TelegramLink link(long chatId, String rawCode) {
        String code = rawCode == null ? "" : rawCode.trim().toUpperCase();
        TelegramLinkCode linkCode = codeRepository.findById(code)
                .orElseThrow(() -> new IllegalArgumentException("Code invalide"));
        codeRepository.delete(linkCode); // usage unique
        if (linkCode.getExpiresAt().isBefore(Instant.now())) {
            throw new IllegalArgumentException("Code expire, generez-en un nouveau depuis E-Bank");
        }
        return linkRepository.save(TelegramLink.builder()
                .chatId(chatId)
                .customerSub(linkCode.getCustomerSub())
                .customerUsername(linkCode.getCustomerUsername())
                .linkedAt(Instant.now())
                .build());
    }

    @Transactional(readOnly = true)
    public Optional<TelegramLink> find(long chatId) {
        return linkRepository.findById(chatId);
    }
}
