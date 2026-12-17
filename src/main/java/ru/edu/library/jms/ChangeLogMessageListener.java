package ru.edu.library.jms;

import jakarta.jms.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.edu.library.data.ChangeLogEntry;
import ru.edu.library.data.ChangeLogRepository;
import ru.edu.library.events.BookChangeMessage;
import ru.edu.library.events.BookChangeMessageReader;
import ru.edu.library.events.InvalidBookChangeMessageException;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;

@Component
public class ChangeLogMessageListener {
    private static final Logger log = LoggerFactory.getLogger(ChangeLogMessageListener.class);
    private final BookChangeMessageReader reader;
    private final ChangeLogRepository repository;
    private final JsonMapper jsonMapper;

    public ChangeLogMessageListener(BookChangeMessageReader reader, ChangeLogRepository repository, JsonMapper jsonMapper) {
        this.reader = reader;
        this.repository = repository;
        this.jsonMapper = jsonMapper;
    }

    @JmsListener(destination = "${app.jms.topic}", subscription = "${app.jms.audit-subscription}",
            containerFactory = "auditTopicListenerFactory")
    @Transactional
    public void receive(Message message) {
        final BookChangeMessage event;
        try {
            event = reader.read(message);
        } catch (InvalidBookChangeMessageException e) {
            log.error("Некорректное сообщение пропущено audit-подписчиком: {}", e.getMessage());
            return;
        }
        if (repository.existsByEventId(event.eventId())) {
            log.debug("Повторное событие {} уже записано в аудит", event.eventId());
            return;
        }
        String changesJson = jsonMapper.writeValueAsString(event.changes());
        repository.save(new ChangeLogEntry(event.eventId(), event.eventType(), event.entityType(), event.entityId(),
                event.summary(), changesJson, Instant.parse(event.occurredAt()), Instant.now()));
        log.info("Изменение записано в change_log: {} {}#{}", event.eventType(), event.entityType(), event.entityId());
    }
}
