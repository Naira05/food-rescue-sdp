package ProxyDP;

import MVC.donation.Donation;
import MVC.user.Admin;
import MVC.user.User;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Protection Proxy: controls access to {@link AdminService} based on authentication
 * and role-based access rights ({@link Admin} only), while logging every access attempt.
 */
public class AdminProtectionProxy implements AdminService {

    private final AdminService realService;
    private final User currentUser;
    private final boolean sessionAuthenticated;
    private final List<String> accessLog = new ArrayList<>();

    /** For console/in-memory sessions where {@code User.login(...)} tracks authentication. */
    public AdminProtectionProxy(AdminService realService, User currentUser) {
        this(realService, currentUser, false);
    }

    /**
     * For stateless HTTP/session-token requests where the server already verified the session
     * token before loading the {@link User} from the database.
     */
    public AdminProtectionProxy(AdminService realService, User currentUser, boolean sessionAuthenticated) {
        this.realService = Objects.requireNonNull(realService, "realService");
        this.currentUser = currentUser;
        this.sessionAuthenticated = sessionAuthenticated;
    }

    public List<String> getAccessLog() {
        return List.copyOf(accessLog);
    }

    @Override
    public void ensureAccess() {
        authorize("ensureAccess");
    }

    @Override
    public List<User> listUsers() {
        authorize("listUsers");
        return realService.listUsers();
    }

    @Override
    public boolean removeUser(int userId) {
        authorize("removeUser#" + userId);
        if (userId == currentUser.getUserID()) {
            throw new IllegalArgumentException("You cannot remove your own account");
        }
        return realService.removeUser(userId);
    }

    @Override
    public List<String> listDonationTypes() {
        authorize("listDonationTypes");
        return realService.listDonationTypes();
    }

    @Override
    public boolean addDonationType(String name) {
        authorize("addDonationType:" + name);
        return realService.addDonationType(name);
    }

    @Override
    public boolean renameDonationType(String oldName, String newName) {
        authorize("renameDonationType:" + oldName + "->" + newName);
        return realService.renameDonationType(oldName, newName);
    }

    @Override
    public boolean removeDonationType(String name) {
        authorize("removeDonationType:" + name);
        return realService.removeDonationType(name);
    }

    @Override
    public List<Donation> listDonations() {
        authorize("listDonations");
        return realService.listDonations();
    }

    @Override
    public Donation updateDonationStatus(int donationId, Donation.Status status) {
        authorize("updateDonationStatus#" + donationId + "->" + status);
        return realService.updateDonationStatus(donationId, status);
    }

    @Override
    public boolean deleteDonation(int donationId) {
        authorize("deleteDonation#" + donationId);
        return realService.deleteDonation(donationId);
    }

    @Override
    public ImpactReport getImpactReport() {
        authorize("getImpactReport");
        return realService.getImpactReport();
    }

    @Override
    public String generateReportText() {
        authorize("generateReportText");
        return realService.generateReportText();
    }

    private void authorize(String action) {
        if (currentUser == null || (!sessionAuthenticated && !currentUser.isLoggedIn())) {
            String who = currentUser == null ? "anonymous" : currentUser.getEmail();
            accessLog.add(LocalDateTime.now() + " DENIED (not logged in) " + who + " -> " + action);
            throw new IllegalStateException("Admin is not logged in");
        }
        if (!(currentUser instanceof Admin)) {
            accessLog.add(LocalDateTime.now() + " DENIED (role=" + currentUser.getRole() + ") "
                    + currentUser.getEmail() + " -> " + action);
            throw new AccessDeniedException("Access denied: Admin privileges required");
        }
        accessLog.add(LocalDateTime.now() + " ALLOWED " + currentUser.getEmail() + " -> " + action);
    }
}
