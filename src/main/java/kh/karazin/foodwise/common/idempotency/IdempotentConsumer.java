package kh.karazin.foodwise.common.idempotency;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@RequiredArgsConstructor
public class IdempotentConsumer {

    private final ProcessedEventRepository processedEventRepository;

    public boolean isProcessed(UUID eventId) {
        return processedEventRepository.existsByEventId(eventId);
    }

    @Transactional
    public boolean tryMarkProcessed(UUID eventId, String eventType) {
        try {
            processedEventRepository.save(
                    ProcessedEvent.builder()
                            .eventId(eventId)
                            .eventType(eventType)
                            .build()
            );
            return true;
        } catch (DataIntegrityViolationException e) {
            return false; // already processed (UNIQUE constraint violation)
        }
    }

    @Transactional
    public boolean processIfNew(UUID eventId, String eventType, Runnable action) {
        if (!tryMarkProcessed(eventId, eventType)) {
            log.info("Event {} ({}) already processed, skipping", eventId, eventType);
            return false;
        }
        action.run();
        return true;
    }
}
