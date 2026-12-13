package ProxyDP;

import MVC.controller.DonationController;
import MVC.controller.UserController;
import MVC.donation.Donation;
import MVC.user.User;

import java.util.List;
import java.util.Objects;

/**
 * Protection Proxy RealSubject: performs the actual administrative operations
 * against the controllers and database without mixing in authorization checks.
 */
public class RealAdminService implements AdminService {

    private final DonationController donations;
    private final UserController users;

    public RealAdminService(DonationController donations, UserController users) {
        this.donations = Objects.requireNonNull(donations, "donations");
        this.users = Objects.requireNonNull(users, "users");
    }

    @Override
    public void ensureAccess() {
        // RealSubject assumes the caller has already been authorized by the proxy.
    }

    @Override
    public List<User> listUsers() {
        return users.getAllUsers();
    }

    @Override
    public boolean removeUser(int userId) {
        return users.removeUser(userId);
    }

    @Override
    public List<String> listDonationTypes() {
        return donations.getDonationTypes();
    }

    @Override
    public boolean addDonationType(String name) {
        return donations.addDonationType(name);
    }

    @Override
    public boolean renameDonationType(String oldName, String newName) {
        return donations.renameDonationType(oldName, newName);
    }

    @Override
    public boolean removeDonationType(String name) {
        return donations.removeDonationType(name);
    }

    @Override
    public List<Donation> listDonations() {
        return donations.getDonations();
    }

    @Override
    public Donation updateDonationStatus(int donationId, Donation.Status status) {
        return donations.updateDonation(donationId, null, null, status);
    }

    @Override
    public boolean deleteDonation(int donationId) {
        return donations.deleteDonation(donationId);
    }

    @Override
    public ImpactReport getImpactReport() {
        // Returns a Virtual Proxy so expensive aggregations wait until the report is actually read.
        return new VirtualImpactReportProxy("Donation & Impact Report", donations, users);
    }

    @Override
    public String generateReportText() {
        return getImpactReport().getSummary();
    }
}
