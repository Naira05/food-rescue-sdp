package MVC.database;

import CoreModule.VolunteerTask;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class VolunteerTaskRepository {

    public VolunteerTask insert(VolunteerTask t) {
        String sql = "INSERT INTO volunteer_tasks(description, required_skills, hours) VALUES (?,?,?)";
        try (PreparedStatement ps = Database.get().prepareStatement(sql)) {
            ps.setString(1, t.getDescription());
            ps.setString(2, t.getRequiredSkills());
            ps.setDouble(3, t.getHours());
            ps.executeUpdate();
            t.setTaskId(Database.lastInsertId());
            return t;
        } catch (SQLException ex) {
            throw new DataAccessException("Could not save task", ex);
        }
    }

    /** @return false if the volunteer already had this task */
    public boolean assign(int taskId, int volunteerId) {
        String sql = "INSERT OR IGNORE INTO task_assignments(task_id, volunteer_id) VALUES (?,?)";
        try (PreparedStatement ps = Database.get().prepareStatement(sql)) {
            ps.setInt(1, taskId);
            ps.setInt(2, volunteerId);
            return ps.executeUpdate() == 1;
        } catch (SQLException ex) {
            throw new DataAccessException("Could not assign task", ex);
        }
    }

    public List<VolunteerTask> findByVolunteer(int volunteerId) {
        String sql = "SELECT t.* FROM volunteer_tasks t JOIN task_assignments a ON a.task_id = t.id "
                + "WHERE a.volunteer_id = ? ORDER BY t.id";
        try (PreparedStatement ps = Database.get().prepareStatement(sql)) {
            ps.setInt(1, volunteerId);
            try (ResultSet rs = ps.executeQuery()) {
                List<VolunteerTask> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(new VolunteerTask(rs.getInt("id"), rs.getString("description"),
                            rs.getString("required_skills"), rs.getDouble("hours")));
                }
                return result;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not read tasks", ex);
        }
    }

    public void logHours(int volunteerId, double hours) {
        String sql = "INSERT INTO volunteer_hours(volunteer_id, hours, logged_on) VALUES (?,?,?)";
        try (PreparedStatement ps = Database.get().prepareStatement(sql)) {
            ps.setInt(1, volunteerId);
            ps.setDouble(2, hours);
            ps.setString(3, LocalDate.now().toString());
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DataAccessException("Could not log hours", ex);
        }
    }

    public double hoursLoggedOn(int volunteerId, LocalDate day) {
        String sql = "SELECT COALESCE(SUM(hours), 0) FROM volunteer_hours WHERE volunteer_id = ? AND logged_on = ?";
        try (PreparedStatement ps = Database.get().prepareStatement(sql)) {
            ps.setInt(1, volunteerId);
            ps.setString(2, day.toString());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : 0;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not read hours", ex);
        }
    }

    public double totalHours(int volunteerId) {
        String sql = "SELECT COALESCE(SUM(hours), 0) FROM volunteer_hours WHERE volunteer_id = ?";
        try (PreparedStatement ps = Database.get().prepareStatement(sql)) {
            ps.setInt(1, volunteerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : 0;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not read hours", ex);
        }
    }
}
