package ProxyDP;

import MVC.donation.Donation;
import MVC.user.User;

import java.util.List;

/**
 * Protection Proxy Subject: defines the administrative operations of the platform.
 * Clients interact with this interface through {@link AdminProtectionProxy}, which
 * enforces authentication and role-based access rights before delegating to {@link RealAdminService}.
 */
public interface AdminService {

    void ensureAccess();

    List<User> listUsers();

    boolean removeUser(int userId);

    List<String> listDonationTypes();

    boolean addDonationType(String name);

    boolean renameDonationType(String oldName, String newName);

    boolean removeDonationType(String name);

    List<Donation> listDonations();

    Donation updateDonationStatus(int donationId, Donation.Status status);

    boolean deleteDonation(int donationId);

    ImpactReport getImpactReport();

    String generateReportText();
}
