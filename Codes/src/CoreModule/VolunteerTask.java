package CoreModule;

public class VolunteerTask {

    private int taskId;
    private final String description;
    private final String requiredSkills;
    private final double hours;

    public VolunteerTask(int taskId, String description, String requiredSkills, double hours) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Task description is required");
        }
        if (hours <= 0) {
            throw new IllegalArgumentException("Task hours must be more than 0");
        }
        this.taskId = taskId;
        this.description = description.trim();
        this.requiredSkills = requiredSkills == null ? "" : requiredSkills.trim();
        this.hours = hours;
    }

    /** A new task that is not saved yet (id 0). */
    public VolunteerTask(String description, String requiredSkills, double hours) {
        this(0, description, requiredSkills, hours);
    }

    public int getTaskId() {
        return taskId;
    }

    public void setTaskId(int taskId) {
        this.taskId = taskId;
    }

    public String getDescription() {
        return description;
    }

    public String getRequiredSkills() {
        return requiredSkills;
    }

    public double getHours() {
        return hours;
    }

    @Override
    public String toString() {
        return "#" + taskId + " " + description + " (" + hours + "h"
                + (requiredSkills.isEmpty() ? "" : ", needs " + requiredSkills) + ")";
    }
}
