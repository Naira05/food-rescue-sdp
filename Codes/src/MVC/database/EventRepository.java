package MVC.database;

import CoreModule.Event;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class EventRepository {

    public Event insert(Event e) {
        String sql = "INSERT INTO events(title, date, location, capacity) VALUES (?,?,?,?)";
        try (PreparedStatement ps = Database.get().prepareStatement(sql)) {
            ps.setString(1, e.getTitle());
            ps.setString(2, e.getDate().toString());
            ps.setString(3, e.getLocation());
            ps.setInt(4, e.getCapacity());
            ps.executeUpdate();
            e.setEventId(Database.lastInsertId());
            return e;
        } catch (SQLException ex) {
            throw new DataAccessException("Could not save event", ex);
        }
    }

    public Optional<Event> findById(int id) {
        try (PreparedStatement ps = Database.get().prepareStatement("SELECT * FROM events WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(toEvent(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not read event " + id, ex);
        }
    }

    public List<Event> findAll() {
        try (PreparedStatement ps = Database.get().prepareStatement("SELECT * FROM events ORDER BY date, id");
             ResultSet rs = ps.executeQuery()) {
            List<Event> result = new ArrayList<>();
            while (rs.next()) {
                result.add(toEvent(rs));
            }
            return result;
        } catch (SQLException ex) {
            throw new DataAccessException("Could not read events", ex);
        }
    }

    /** @return false if the user was already registered */
    public boolean addAttendee(int eventId, int userId) {
        String sql = "INSERT OR IGNORE INTO event_attendees(event_id, user_id) VALUES (?,?)";
        try (PreparedStatement ps = Database.get().prepareStatement(sql)) {
            ps.setInt(1, eventId);
            ps.setInt(2, userId);
            return ps.executeUpdate() == 1;
        } catch (SQLException ex) {
            throw new DataAccessException("Could not register attendee", ex);
        }
    }

    public List<Integer> findAttendeeIds(int eventId) {
        String sql = "SELECT user_id FROM event_attendees WHERE event_id = ? ORDER BY user_id";
        try (PreparedStatement ps = Database.get().prepareStatement(sql)) {
            ps.setInt(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Integer> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(rs.getInt(1));
                }
                return result;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not read attendees", ex);
        }
    }

    private Event toEvent(ResultSet rs) throws SQLException {
        return new Event(rs.getInt("id"), rs.getString("title"), LocalDate.parse(rs.getString("date")),
                rs.getString("location"), rs.getInt("capacity"));
    }
}
