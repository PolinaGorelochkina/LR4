package ru.edu.library.events;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class BookChangeEvents {
    private final ApplicationEventPublisher publisher;

    public BookChangeEvents(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    public void created(Long id, String title, Integer year, String author) {
        Map<String, BookFieldChange> changes = new LinkedHashMap<>();
        changes.put("title", new BookFieldChange(null, title));
        changes.put("publishedYear", new BookFieldChange(null, year));
        changes.put("author", new BookFieldChange(null, author));
        publish("BOOK_CREATED", id, "Добавлена книга «" + title + "».", changes);
    }

    public void updated(Long id, String oldTitle, Integer oldYear, String oldAuthor,
                        String newTitle, Integer newYear, String newAuthor) {
        Map<String, BookFieldChange> changes = new LinkedHashMap<>();
        changes.put("title", new BookFieldChange(oldTitle, newTitle));
        changes.put("publishedYear", new BookFieldChange(oldYear, newYear));
        changes.put("author", new BookFieldChange(oldAuthor, newAuthor));
        publish("BOOK_UPDATED", id, "Изменена книга «" + newTitle + "».", changes);
    }

    public void deleted(Long id, String title, Integer year, String author) {
        Map<String, BookFieldChange> changes = new LinkedHashMap<>();
        changes.put("title", new BookFieldChange(title, null));
        changes.put("publishedYear", new BookFieldChange(year, null));
        changes.put("author", new BookFieldChange(author, null));
        publish("BOOK_DELETED", id, "Удалена книга «" + title + "».", changes);
    }

    private void publish(String eventType, Long id, String summary, Map<String, BookFieldChange> changes) {
        BookChangeMessage message = new BookChangeMessage(1, UUID.randomUUID().toString(), eventType,
                "Book", id, Instant.now().toString(), summary, Map.copyOf(changes));
        publisher.publishEvent(new BookChangedEvent(message));
    }
}
