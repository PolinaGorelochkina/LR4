package ru.edu.library.events;

import jakarta.jms.JMSException;
import jakarta.jms.TextMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.json.JsonMapper;

@Component
public class BookChangeJmsPublisher {
    private static final Logger log = LoggerFactory.getLogger(BookChangeJmsPublisher.class);
    private final JmsTemplate jmsTemplate;
    private final JsonMapper jsonMapper;
    private final String topic;

    public BookChangeJmsPublisher(JmsTemplate jmsTemplate, JsonMapper jsonMapper,
                                  @Value("${app.jms.topic}") String topic) {
        this.jmsTemplate = jmsTemplate;
        this.jsonMapper = jsonMapper;
        this.topic = topic;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void afterBookTransaction(BookChangedEvent event) {
        BookChangeMessage payload = event.message();
        try {
            String json = jsonMapper.writeValueAsString(payload);
            jmsTemplate.send(topic, session -> {
                TextMessage message = session.createTextMessage(json);
                try {
                    message.setIntProperty("schemaVersion", payload.schemaVersion());
                    message.setStringProperty("eventId", payload.eventId());
                    message.setStringProperty("eventType", payload.eventType());
                    message.setStringProperty("entityType", payload.entityType());
                    message.setLongProperty("entityId", payload.entityId());
                } catch (JMSException e) {
                    throw new IllegalStateException("Не удалось записать JMS-свойства события.", e);
                }
                return message;
            });
            log.info("Опубликовано JMS-событие {} для Book#{} в topic {}", payload.eventType(), payload.entityId(), topic);
        } catch (RuntimeException e) {
            log.error("Книга сохранена, но JMS-событие {} отправить не удалось", payload.eventId(), e);
        }
    }
}
