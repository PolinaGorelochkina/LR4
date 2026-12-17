package ru.edu.library.jms;

import jakarta.jms.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import ru.edu.library.events.BookChangeMessage;
import ru.edu.library.events.BookChangeMessageReader;
import ru.edu.library.events.InvalidBookChangeMessageException;
import tools.jackson.databind.json.JsonMapper;

@Component
public class BookChangeEmailMessageListener {
    private static final Logger log = LoggerFactory.getLogger(BookChangeEmailMessageListener.class);
    private final BookChangeMessageReader reader;
    private final ObjectProvider<JavaMailSender> senderProvider;
    private final JsonMapper jsonMapper;
    private final boolean enabled;
    private final String recipients;
    private final String senderAddress;

    public BookChangeEmailMessageListener(BookChangeMessageReader reader, ObjectProvider<JavaMailSender> senderProvider,
            JsonMapper jsonMapper, @Value("${notification.email.enabled:false}") boolean enabled,
            @Value("${notification.email.to:}") String recipients,
            @Value("${notification.email.from:no-reply@library.local}") String senderAddress) {
        this.reader = reader;
        this.senderProvider = senderProvider;
        this.jsonMapper = jsonMapper;
        this.enabled = enabled;
        this.recipients = recipients;
        this.senderAddress = senderAddress;
    }

    @JmsListener(destination = "${app.jms.topic}", subscription = "${app.jms.email-subscription}",
            containerFactory = "emailTopicListenerFactory")
    public void receive(Message message) {
        final BookChangeMessage event;
        try {
            event = reader.read(message);
        } catch (InvalidBookChangeMessageException e) {
            log.error("Некорректное сообщение пропущено email-подписчиком: {}", e.getMessage());
            return;
        }

        // The selected notification rule is all create, update and delete events for Book.
        if (!event.entityType().equals("Book") || !event.eventType().startsWith("BOOK_")) return;
        if (!enabled) {
            log.info("Email-оповещение выключено; событие {} проверено и пропущено", event.eventId());
            return;
        }
        if (recipients.isBlank()) {
            log.warn("Email-оповещение включено, но notification.email.to не задан");
            return;
        }
        JavaMailSender sender = senderProvider.getIfAvailable();
        if (sender == null) {
            log.error("SMTP не настроен: JavaMailSender отсутствует; событие {} не отправлено", event.eventId());
            return;
        }

        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(senderAddress);
        mail.setTo(recipients.split("\\s*[,;]\\s*"));
        mail.setSubject("Библиотека: " + event.eventType());
        mail.setText("Изменение каталога книг\n\n" + event.summary()
                + "\nСущность: " + event.entityType() + "#" + event.entityId()
                + "\nСобытие: " + event.eventType() + "\nВремя: " + event.occurredAt()
                + "\nИзменённые поля (JSON):\n" + jsonMapper.writeValueAsString(event.changes())
                + "\nИдентификатор события: " + event.eventId());
        sender.send(mail);
        log.info("Email об изменении {} отправлен адресатам {}", event.eventId(), recipients);
    }
}
