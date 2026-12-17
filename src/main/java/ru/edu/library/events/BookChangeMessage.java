package ru.edu.library.events;

import java.util.Map;

public record BookChangeMessage(
        int schemaVersion,
        String eventId,
        String eventType,
        String entityType,
        Long entityId,
        String occurredAt,
        String summary,
        Map<String, BookFieldChange> changes) { }
