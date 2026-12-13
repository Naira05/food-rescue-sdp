package ProxyDP;

import java.time.Instant;
import java.util.Map;

/**
 * Virtual Proxy Subject: represents a system-wide program impact and donation report
 * whose underlying database queries and aggregations are expensive to compute.
 */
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
