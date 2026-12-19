package net.fz.creditservice.service;

import lombok.RequiredArgsConstructor;
import net.fz.creditservice.dto.CreditStats;
import net.fz.creditservice.entities.CreditRequest;
import net.fz.creditservice.entities.CreditStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

/** Les deux canaux (Angular, Telegram) alimentent la meme table : memes indicateurs. */
@Service
@RequiredArgsConstructor
public class CreditStatsService {

    private final CreditService creditService;

    @Transactional(readOnly = true)
    public CreditStats compute(LocalDate from, LocalDate to) {
        List<CreditRequest> requests = creditService.search(null, from, to);

        long pending = count(requests, CreditStatus.PENDING);
        long accepted = count(requests, CreditStatus.ACCEPTED);
        long refused = count(requests, CreditStatus.REFUSED);

        Double average = requests.stream()
                .filter(c -> c.getDecidedAt() != null)
                .mapToLong(c -> Duration.between(c.getCreatedAt(), c.getDecidedAt()).toSeconds())
                .average()
                .stream().boxed().findFirst().orElse(null);

        return new CreditStats(requests.size(), pending, accepted, refused, average);
    }

    private static long count(List<CreditRequest> requests, CreditStatus status) {
        return requests.stream().filter(c -> c.getStatus() == status).count();
    }
}
