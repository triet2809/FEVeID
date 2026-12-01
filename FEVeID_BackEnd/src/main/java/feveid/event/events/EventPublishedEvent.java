package feveid.event.events;

// Phát khi công bố sự kiện (DRAFT -> PUBLISHED)
public record EventPublishedEvent(Long eventId, String eventName) {
}
