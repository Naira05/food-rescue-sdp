package ProxyDP;

import MVC.controller.DonationController;
import MVC.controller.UserController;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/**
 * Virtual Proxy: acts as a lightweight placeholder for {@link RealImpactReport}.
 * Defers expensive database queries and aggregations until report data is actually
 * requested (lazy initialization), then caches the real report for subsequent calls.
 */
public class VirtualImpactReportProxy implements ImpactReport {

    private final String title;
    private final DonationController donations;
    private final UserController users;
    private RealImpactReport realReport;

    public VirtualImpactReportProxy(String title, DonationController donations, UserController users) {
        this.title = Objects.requireNonNull(title, "title");
        this.donations = Objects.requireNonNull(donations, "donations");
        this.users = Objects.requireNonNull(users, "users");
    }

    /** Returns true once the underlying RealImpactReport has been lazily created and cached. */
    public boolean isLoaded() {
        return realReport != null;
    }

    /** Clears the cached RealImpactReport so the next access loads fresh data. */
    public void invalidate() {
        realReport = null;
    }

    /** Title is available immediately without triggering the expensive database queries. */
    @Override
    public String getTitle() {
        return title;
    }

    @Override
    public int getTotalDonations() {
        return ensureLoaded().getTotalDonations();
    }

    @Override
    public int getTotalUsers() {
        return ensureLoaded().getTotalUsers();
    }

    @Override
    public int getTotalFoodRequests() {
        return ensureLoaded().getTotalFoodRequests();
    }

    @Override
    public int getTotalVolunteerAssignments() {
        return ensureLoaded().getTotalVolunteerAssignments();
    }

    @Override
    public Map<String, Integer> getDonationsByStatus() {
        return ensureLoaded().getDonationsByStatus();
    }

    @Override
    public Map<String, Double> getQuantityByType() {
        return ensureLoaded().getQuantityByType();
    }

    @Override
    public Instant getGeneratedAt() {
        return ensureLoaded().getGeneratedAt();
    }

    @Override
    public String getSummary() {
        return ensureLoaded().getSummary();
    }

    @Override
    public void display() {
        ensureLoaded().display();
    }

    private RealImpactReport ensureLoaded() {
        if (realReport == null) {
            realReport = new RealImpactReport(title, donations, users);
        }
        return realReport;
    }
}
