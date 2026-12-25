package CoreModule;

import MVC.database.VolunteerTaskRepository;
import MVC.user.Volunteer;
import SingletonDP.SystemConfig;

import java.time.LocalDate;
import java.util.List;

public class VolunteerManager implements CoreModule {

    private static final int MAX_HOURS_PER_DAY = 24;

    private final VolunteerTaskRepository tasks;
    private boolean enabled;

    public VolunteerManager(VolunteerTaskRepository tasks) {
        this.tasks = tasks;
    }

    @Override
    public String getName() {
        return "Volunteers";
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


    public void assignToTask(Volunteer v, VolunteerTask task) {
        requireEnabled();
        if (v == null || task == null) {
            throw new IllegalArgumentException("Volunteer and task are required");
        }
        for (String skill : task.getRequiredSkills().split(",")) {
            String needed = skill.trim();
            if (!needed.isEmpty() && v.getSkills().stream().noneMatch(s -> s.trim().equalsIgnoreCase(needed))) {
                throw new IllegalArgumentException(v.getName() + " does not have the skill '" + needed + "'");
            }
        }
        if (task.getTaskId() <= 0) {
            tasks.insert(task);
        }
        if (!tasks.assign(task.getTaskId(), v.getUserID())) {
            throw new IllegalStateException(v.getName() + " already has this task");
        }
    }

    public void logHours(Volunteer v, double hours) {
        requireEnabled();
        if (v == null) {
            throw new IllegalArgumentException("Volunteer is required");
        }
        if (hours <= 0) {
            throw new IllegalArgumentException("Hours must be more than 0");
        }
        if (!(tasks.hoursLoggedOn(v.getUserID(), LocalDate.now()) + hours <= MAX_HOURS_PER_DAY)) {
            throw new IllegalArgumentException("You can log at most " + MAX_HOURS_PER_DAY + " hours per day");
        }
        tasks.logHours(v.getUserID(), hours);
    }

    public List<VolunteerTask> getTasks(Volunteer v) {
        requireEnabled();
        return tasks.findByVolunteer(v.getUserID());
    }

    public double getTotalHours(Volunteer v) {
        requireEnabled();
        return tasks.totalHours(v.getUserID());
    }

    public String generateCertificate(Volunteer v) {
        requireEnabled();
        List<VolunteerTask> done = tasks.findByVolunteer(v.getUserID());
        StringBuilder sb = new StringBuilder();
        sb.append("VOLUNTEER CERTIFICATE\n")
          .append(SystemConfig.getInstance().getOrganizationName()).append(" thanks ").append(v.getName()).append('\n')
          .append("for ").append(tasks.totalHours(v.getUserID())).append(" hour(s) of service")
          .append(" across ").append(done.size()).append(" task(s).\n");
        for (VolunteerTask t : done) {
            sb.append(" - ").append(t.getDescription()).append('\n');
        }
        return sb.toString();
    }

    private void requireEnabled() {
        if (!enabled) {
            throw new IllegalStateException(getName() + " module is disabled");
        }
    }
}
