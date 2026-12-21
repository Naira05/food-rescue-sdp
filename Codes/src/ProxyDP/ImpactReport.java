package ProxyDP;

import java.time.Instant;
import java.util.Map;

public interface ImpactReport {

    String getTitle();

    int getTotalDonations();

    int getTotalUsers();

    int getTotalFoodRequests();

    int getTotalVolunteerAssignments();

    Map<String, Integer> getDonationsByStatus();

    Map<String, Double> getQuantityByType();

    Instant getGeneratedAt();

    String getSummary();

    void display();
}
