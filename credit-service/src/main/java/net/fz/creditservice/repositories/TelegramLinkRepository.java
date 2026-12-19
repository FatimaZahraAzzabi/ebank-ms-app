package net.fz.creditservice.repositories;

import net.fz.creditservice.entities.TelegramLink;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TelegramLinkRepository extends JpaRepository<TelegramLink, Long> {
}
