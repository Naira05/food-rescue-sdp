package ProxyDP;

import MVC.controller.DonationController;
import MVC.controller.UserController;
import MVC.database.Database;
import MVC.database.DonationRepository;
import MVC.database.UserRepository;
import MVC.donation.DonationModel;
import MVC.user.Admin;
import MVC.user.Donor;

import java.io.File;
import java.time.LocalDate;

/**
 * Standalone demonstration of both Proxy types in the Food Rescue system:
 *   1. Protection Proxy (AdminProtectionProxy -> RealAdminService)
 *   2. Virtual Proxy (VirtualImpactReportProxy -> RealImpactReport)
 */
public class ProxyDemo {

    public static void main(String[] args) throws Exception {
        File dbFile = File.createTempFile("foodrescue-proxy-demo", ".db");
        dbFile.deleteOnExit();
        Database.open("jdbc:sqlite:" + dbFile.getAbsolutePath());

        try {
            DonationModel model = new DonationModel(new DonationRepository());
            DonationController donations = new DonationController(model);
            UserController users = new UserController(new UserRepository());

            users.createAdmin("System Admin", "admin@foodrescue.org", "admin123");
            Donor savedDonor = users.registerDonor("Green Bistro", "bistro@example.com",
                    "secret1", "12 Nile St, Cairo");
            donations.createDonation(savedDonor, "Produce", "Fresh apples", 20, "kg",
                    LocalDate.now().plusDays(3));

            Admin admin = (Admin) users.login("admin@foodrescue.org", "admin123").orElseThrow();
            Donor donor = (Donor) users.login("bistro@example.com", "secret1").orElseThrow();
            AdminService realService = new RealAdminService(donations, users);

            System.out.println("--- 1. Protection Proxy: Donor denied admin access ---");
            AdminProtectionProxy donorProxy = new AdminProtectionProxy(realService, donor);
            try {
                donorProxy.listUsers();
            } catch (AccessDeniedException e) {
                System.out.println("Blocked as expected: " + e.getMessage());
            }

            System.out.println("\n--- 2. Protection Proxy: Logged-in Admin allowed ---");
            AdminProtectionProxy adminProxy = new AdminProtectionProxy(realService, admin);
            System.out.println("Users visible to Admin: " + adminProxy.listUsers().size());

            System.out.println("\n--- 3. Virtual Proxy: Lazy initialization & caching ---");
            VirtualImpactReportProxy reportProxy = (VirtualImpactReportProxy) adminProxy.getImpactReport();
            System.out.println("Title (no DB load yet): " + reportProxy.getTitle());
            System.out.println("Is RealImpactReport loaded? " + reportProxy.isLoaded());

            System.out.println("\nFirst display() call triggers lazy loading:");
            reportProxy.display();
            System.out.println("Is RealImpactReport loaded now? " + reportProxy.isLoaded());
            System.out.println("Cached timestamp: " + reportProxy.getGeneratedAt());

            System.out.println("\n--- 4. Protection Proxy Audit Log ---");
            donorProxy.getAccessLog().forEach(System.out::println);
            adminProxy.getAccessLog().forEach(System.out::println);
        } finally {
            Database.close();
        }
    }
}
