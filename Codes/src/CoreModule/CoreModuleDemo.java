package CoreModule;

import FacadeDP.ModuleManager;
import MVC.database.Database;
import MVC.database.DonationRepository;
import MVC.database.UserRepository;
import MVC.donation.DonationModel;
import MVC.user.Beneficiary;
import MVC.user.Volunteer;
import StrategyDP.CommunicationManager;
import StrategyDP.SendResult;

import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;

public class CoreModuleDemo {

    private static int failures = 0;

    public static void main(String[] args) throws Exception {
        Database.open("jdbc:sqlite::memory:");
        try {
            UserRepository users = new UserRepository();
            Volunteer sara = (Volunteer) users.insert(new Volunteer(0, "Sara", "sara@mail.com", "x",
                    "Volunteer", "Weekends", List.of("Driving", "Cooking")));
            Beneficiary omar = (Beneficiary) users.insert(new Beneficiary(0, "Omar", "omar@mail.com", "x",
                    "Beneficiary", "Rice, vegetables"));
            omar.requestFood("Rice", 5);
            try (Statement st = Database.get().createStatement()) {
                st.execute("INSERT INTO donations(donor_id, type, description, quantity, unit, expiry_date, "
                        + "donation_date, status) VALUES (1, 'FOOD', 'Rice', 20, 'kg', '2027-01-30', "
                        + "'2026-12-17', 'AVAILABLE')");
            }

            // reminders go to the console in the demo
            CommunicationManager console = new CommunicationManager((to, msg) -> {
                System.out.println("  [to " + to + "] " + msg);
                return new SendResult(true, "printed");
            });
            ModuleManager manager = new ModuleManager(new DonationModel(new DonationRepository()), console);

            System.out.println("== Modules");
            for (CoreModule m : manager.getModules()) {
                System.out.println("  " + m.getName() + " enabled=" + m.isEnabled());
            }
            check("4 modules registered", manager.getModules().size() == 4);

            System.out.println("== Events");
            EventManager events = manager.events();
            Event drive = events.createEvent(new Event("Food drive", LocalDate.of(2027, 1, 10), "Cairo", 1));
            check("event saved with an id", drive.getEventId() > 0);
            events.registerAttendee(sara, drive);
            check("event is full", throwsError(() -> events.registerAttendee(omar, drive)));
            check("1 attendee", events.trackAttendance(drive).size() == 1);
            check("1 reminder sent", events.sendReminders(drive) == 1);

            System.out.println("== Volunteers");
            VolunteerManager volunteers = manager.volunteers();
            volunteers.assignToTask(sara, new VolunteerTask("Deliver rice", "driving", 3));
            check("missing skill is refused",
                    throwsError(() -> volunteers.assignToTask(sara, new VolunteerTask("Fix van", "Mechanics", 2))));
            volunteers.logHours(sara, 3);
            volunteers.logHours(sara, 1.5);
            check("4.5 hours logged", volunteers.getTotalHours(sara) == 4.5);
            System.out.println(volunteers.generateCertificate(sara));

            System.out.println("== Beneficiaries");
            BeneficiaryManager beneficiaries = manager.beneficiaries();
            beneficiaries.recordDistribution(new ResourceDistribution(omar.getUserID(), 1, 5, LocalDate.now()));
            beneficiaries.recordDistribution(new ResourceDistribution(omar.getUserID(), 1, 2.5, LocalDate.now()));
            System.out.println(beneficiaries.trackNeeds(omar));
            System.out.println(beneficiaries.evaluateImpact(omar));
            check("2 distributions", beneficiaries.getDistributions(omar).size() == 2);

            System.out.println("== Enable / disable");
            manager.disable("events");
            check("disabled module refuses work", throwsError(events::listEvents));
            manager.enable("Events");
            check("enabled again", events.listEvents().size() == 1);
            manager.disable("payments");
            check("payments can be disabled", !manager.payments().isEnabled());
            check("unknown module refused", throwsError(() -> manager.get("Nope")));

            // data is really in the database: a fresh manager sees it
            ModuleManager again = new ModuleManager(new DonationModel(new DonationRepository()), console);
            check("saved in SQLite", again.volunteers().getTasks(sara).size() == 1
                    && again.events().listEvents().size() == 1);
        } finally {
            Database.close();
        }
        System.out.println(failures == 0 ? "\nALL CHECKS PASSED" : "\n" + failures + " CHECK(S) FAILED");
        if (failures > 0) {
            System.exit(1);
        }
    }

    private static void check(String what, boolean ok) {
        System.out.println((ok ? "  PASS " : "  FAIL ") + what);
        if (!ok) {
            failures++;
        }
    }

    private static boolean throwsError(Runnable r) {
        try {
            r.run();
            return false;
        } catch (RuntimeException e) {
            System.out.println("  (expected error: " + e.getMessage() + ")");
            return true;
        }
    }
}
