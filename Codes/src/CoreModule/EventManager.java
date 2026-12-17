package CoreModule;

import MVC.database.EventRepository;
import MVC.database.UserRepository;
import MVC.user.User;
import StrategyDP.CommunicationManager;
import StrategyDP.SendResult;

import java.util.ArrayList;
import java.util.List;

public class EventManager implements CoreModule {

    private final EventRepository events;
    private final UserRepository users;
    private final CommunicationManager messenger;
    private boolean enabled;

    public EventManager(EventRepository events, UserRepository users, CommunicationManager messenger) {
        this.events = events;
        this.users = users;
        this.messenger = messenger;
    }

    @Override
    public String getName() {
        return "Events";
    }

    @Override
    public void start() {
        enabled = true;
    }

    @Override
    public void stop() {
        enabled = false;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    public Event createEvent(Event e) {
        requireEnabled();
        if (e == null) {
            throw new IllegalArgumentException("Event is required");
        }
        return events.insert(e);
    }

    /** Signs a user up for an event. Fails if the event is full or the user is already registered. */
    public void registerAttendee(User u, Event e) {
        requireEnabled();
        requireSaved(e);
        if (u == null) {
            throw new IllegalArgumentException("User is required");
        }
        if (events.findAttendeeIds(e.getEventId()).size() >= e.getCapacity()) {
            throw new IllegalStateException("Event '" + e.getTitle() + "' is full");
        }
        if (!events.addAttendee(e.getEventId(), u.getUserID())) {
            throw new IllegalStateException(u.getName() + " is already registered for '" + e.getTitle() + "'");
        }
    }

    /** Everyone registered for the event. */
    public List<User> trackAttendance(Event e) {
        requireEnabled();
        requireSaved(e);
        List<User> result = new ArrayList<>();
        for (int id : events.findAttendeeIds(e.getEventId())) {
            users.findById(id).ifPresent(result::add);
        }
        return result;
    }

    /** Sends a reminder to every attendee. Returns how many were sent successfully. */
    public int sendReminders(Event e) {
        requireEnabled();
        String message = "Reminder: '" + e.getTitle() + "' is on " + e.getDate()
                + (e.getLocation() == null || e.getLocation().isBlank() ? "" : " at " + e.getLocation()) + ".";
        int sent = 0;
        for (User u : trackAttendance(e)) {
            SendResult result = messenger.sendMessage(u.getEmail(), message);
            if (result.isSuccess()) {
                sent++;
            }
        }
        return sent;
    }

    public List<Event> listEvents() {
        requireEnabled();
        return events.findAll();
    }

    private void requireSaved(Event e) {
        if (e == null || e.getEventId() <= 0) {
            throw new IllegalArgumentException("Create the event before using it");
        }
    }

    private void requireEnabled() {
        if (!enabled) {
            throw new IllegalStateException(getName() + " module is disabled");
        }
    }
}
