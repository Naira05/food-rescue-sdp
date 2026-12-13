package ProxyDP;

import MVC.controller.DonationController;
import MVC.controller.UserController;
import MVC.donation.Donation;
import MVC.user.Beneficiary;
import MVC.user.User;
import MVC.user.Volunteer;
import SingletonDP.SystemConfig;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Virtual Proxy RealSubject: executes the expensive database queries and aggregations
 * needed to build a full system impact report upon instantiation.
 */
public class RealImpactReport implements ImpactReport {

    private final String title;
    private final Instant generatedAt;
    private final int totalDonations;
    private final int totalUsers;
    private final int totalFoodRequests;
    private final int totalVolunteerAssignments;
    private final Map<String, Integer> byStatus;
    private final Map<String, Double> quantityByType;
    private final String summary;

    public RealImpactReport(String title, DonationController donations, UserController users) {
        this.title = Objects.requireNonNull(title, "title");
        Objects.requireNonNull(donations, "donations");
        Objects.requireNonNull(users, "users");
        this.generatedAt = Instant.now();

        List<Donation> allDonations = donations.getDonations();
        List<User> allUsers = users.getAllUsers();

        this.totalDonations = allDonations.size();
        this.totalUsers = allUsers.size();

        Map<String, Integer> statusCounts = new LinkedHashMap<>();
        for (Donation.Status s : Donation.Status.values()) {
            statusCounts.put(s.name(), 0);
        }
        Map<String, Double> typeTotals = new TreeMap<>();
        for (Donation d : allDonations) {
            statusCounts.merge(d.getSt().name(), 1, Integer::sum);
            typeTotals.merge(d.getType() + " (" + d.getUnit() + ")", d.getQuantity(), Double::sum);
        }
        this.byStatus = Collections.unmodifiableMap(statusCounts);
        this.quantityByType = Collections.unmodifiableMap(typeTotals);

        int requests = 0;
        int assignments = 0;
        for (User u : allUsers) {
            if (u instanceof Beneficiary b) {
                requests += b.getRequests().size();
            } else if (u instanceof Volunteer v) {
                assignments += v.viewAssignment().size();
            }
        }
        this.totalFoodRequests = requests;
        this.totalVolunteerAssignments = assignments;

        String orgName = SystemConfig.getInstance().getOrganizationName();
        StringBuilder sb = new StringBuilder("=== ").append(title).append(" ===\n");
        sb.append("Organization: ").append(orgName).append('\n');
        sb.append("Total donations: ").append(totalDonations).append('\n');
        sb.append("By status: ").append(byStatus).append('\n');
        sb.append("Quantity by type: ").append(quantityByType).append('\n');
        sb.append("Registered users: ").append(totalUsers).append('\n');
        sb.append("Beneficiary food requests: ").append(totalFoodRequests).append('\n');
        sb.append("Volunteer assignments: ").append(totalVolunteerAssignments);
        this.summary = sb.toString();
    }

    @Override
    public String getTitle() {
        return title;
    }

    @Override
    public int getTotalDonations() {
        return totalDonations;
    }

    @Override
    public int getTotalUsers() {
        return totalUsers;
    }

    @Override
    public int getTotalFoodRequests() {
        return totalFoodRequests;
    }

    @Override
    public int getTotalVolunteerAssignments() {
        return totalVolunteerAssignments;
    }

    @Override
    public Map<String, Integer> getDonationsByStatus() {
        return byStatus;
    }

    @Override
    public Map<String, Double> getQuantityByType() {
        return quantityByType;
    }

    @Override
    public Instant getGeneratedAt() {
        return generatedAt;
    }

    @Override
    public String getSummary() {
        return summary;
    }

    @Override
    public void display() {
        System.out.println(summary);
    }
}
