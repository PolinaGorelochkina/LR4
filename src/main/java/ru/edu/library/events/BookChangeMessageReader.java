package ru.edu.library.events;

import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.TextMessage;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.util.Set;

@Component
public class BookChangeMessageReader {
    private static final Set<String> EVENT_TYPES = Set.of("BOOK_CREATED", "BOOK_UPDATED", "BOOK_DELETED");
    private final JsonMapper jsonMapper;

    public BookChangeMessageReader(JsonMapper jsonMapper) { this.jsonMapper = jsonMapper; }

    public BookChangeMessage read(Message message) {
        if (!(message instanceof TextMessage textMessage)) {
            throw new InvalidBookChangeMessageException("Ожидалось JMS TextMessage с JSON-телом.");
        }
        try {
            BookChangeMessage payload = jsonMapper.readValue(textMessage.getText(), BookChangeMessage.class);
            if (payload == null || payload.schemaVersion() != 1 || blank(payload.eventId())
                    || !EVENT_TYPES.contains(payload.eventType()) || !"Book".equals(payload.entityType())
                    || payload.entityId() == null || payload.entityId() < 1 || blank(payload.occurredAt())
                    || blank(payload.summary()) || payload.changes() == null || payload.changes().isEmpty()) {
                throw new InvalidBookChangeMessageException("Структура события книги не соответствует схеме v1.");
            }
            if (!message.propertyExists("schemaVersion") || message.getIntProperty("schemaVersion") != payload.schemaVersion()
                    || !payload.eventId().equals(message.getStringProperty("eventId"))
                    || !payload.eventType().equals(message.getStringProperty("eventType"))
                    || !payload.entityType().equals(message.getStringProperty("entityType"))
                    || message.getLongProperty("entityId") != payload.entityId()) {
                throw new InvalidBookChangeMessageException("JMS properties не совпадают с телом события.");
            }
            return payload;
        } catch (JMSException | JacksonException e) {
            throw new InvalidBookChangeMessageException("Не удалось прочитать JMS-сообщение об изменении книги.", e);
        }
    }

    private static boolean blank(String value) { return value == null || value.isBlank(); }
}
