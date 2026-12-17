package CoreModule;

import java.time.LocalDate;

public class Event {

    private int eventId;
    private final String title;
    private final LocalDate date;
    private final String location;
    private final int capacity;

    public Event(int eventId, String title, LocalDate date, String location, int capacity) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Event title is required");
        }
        if (date == null) {
            throw new IllegalArgumentException("Event date is required");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be more than 0");
        }
        this.eventId = eventId;
        this.title = title.trim();
        this.date = date;
        this.location = location;
        this.capacity = capacity;
    }

    /** A new event that is not saved yet (id 0). */
    public Event(String title, LocalDate date, String location, int capacity) {
        this(0, title, date, location, capacity);
    }

    public int getEventId() {
        return eventId;
    }

    public void setEventId(int eventId) {
        this.eventId = eventId;
    }

    public String getTitle() {
        return title;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getLocation() {
        return location;
    }

    public int getCapacity() {
        return capacity;
    }

    @Override
    public String toString() {
        return "#" + eventId + " " + title + " on " + date + " at " + location + " (capacity " + capacity + ")";
    }
}
