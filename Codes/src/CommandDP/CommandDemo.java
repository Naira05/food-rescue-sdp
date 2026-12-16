//
//package CommandDP;
//
//import MVC.database.Database;
//import MVC.database.DonationRepository;
//import MVC.database.UserRepository;
//import MVC.controller.UserController;
//import MVC.user.Donor;
//import MVC.user.User;
//import MVC.donation.Donation;
//import MVC.donation.DonationModel;
//
//import java.time.LocalDate;
//
//public class CommandDemo {
//
//    private static final DonationModel model = new DonationModel(new DonationRepository());
//    private static final CommandInvoker invoker = new CommandInvoker();
//    private static int failures = 0;
//
//    public static void main(String[] args) {
//
//        Database.open("jdbc:sqlite:command_demo.db");
//
//        try {
//
//            // set up
//            UserController users = new UserController(new UserRepository());
//            String donorEmail = "command.demo@gmail.com";
//            Donor donor;
//            if (users.findByEmail(donorEmail).isEmpty()) {
//                donor = (Donor) users.registerDonor(
//                        "Command Demo Donor",
//                        donorEmail,
//                        "password123",
//                        "Cairo, Egypt"
//                );
//
//                System.out.println(
//                        "\nDemo donor created, ID: " + donor.getUserID()
//                );
//
//            } else {
//
//                User existingUser = users.findByEmail(donorEmail).get();
//
//                if (!(existingUser instanceof Donor)) {
//                    throw new IllegalStateException(
//                            "Demo email belongs to a non-donor account."
//                    );
//                }
//                donor = (Donor) existingUser;
//                System.out.println(
//                        "\nUsing existing donor, ID: " + donor.getUserID()
//                );
//            }
//
//            Donation rice = new Donation(
//                    6,
//                    donor.getUserID(),
//                    "Produce",
//                    5,
//                    "kg",
//                    LocalDate.now().plusDays(3),
//                    LocalDate.now(),
//                    Donation.Status.AVAILABLE,
//                    "5 KG of Rice"
//            );
//
//            Donation bread = new Donation(
//                    8,
//                    donor.getUserID(),
//                    "Produce",
//                    2,
//                    "kg",
//                    LocalDate.now().plusDays(3),
//                    LocalDate.now(),
//                    Donation.Status.AVAILABLE,
//                    "2 KG of Bread"
//            );
//
//            // check create cmd
//            run("Create rice", new CreateDonationCommand(model, rice));
//            run("Create bread", new CreateDonationCommand(model, bread));
//            check("two donations saved", model.findAll().size() == 2);
//
//            // Check update cmd
//            run("Claim rice", new UpdateStatusCommand( model, rice, Donation.Status.CLAIMED));
//            check("rice is CLAIMED",rice.getSt() == Donation.Status.CLAIMED);
//
//            //check delete cmd
//            run("Delete bread",  new DeleteDonationCommand(model, bread));
//            check("bread removed", model.findDonation(bread.getDonationID()).isEmpty());
//
//            //check undo delete cmd
//            undo("Undo delete");
//            check("bread is back",
//                    model.findDonation(bread.getDonationID()).isPresent());
//
//            //check undo update
//            undo("Undo claim");
//            check("rice is AVAILABLE again", rice.getSt() == Donation.Status.AVAILABLE);
//
//            //check undo create
//            undo("Undo create bread");
//            undo("Undo create rice");
//
//           // check final state
//            check("store is empty", model.findAll().isEmpty());
//            check("history is empty", invoker.getHistory().isEmpty());
//            check("undo with no history returns false", !invoker.undo());
//
//            // tests that should return exception
//            System.out.println("\n-- A failing command is not recorded --");
//            try {
//                invoker.execute(new DeleteDonationCommand(model, rice));
//                check("deleting a missing donation throws", false);
//            } catch (IllegalStateException e) {
//
//                System.out.println("Caught: " + e.getMessage());
//            }
//            check("history is still empty", invoker.getHistory().isEmpty());
//
//            // cout what
//            System.out.println("\n==================================");
//            if (failures == 0)
//                System.out.println("       ALL CHECKS PASSED!");
//            else
//                System.out.println( "       " + failures + " CHECK(S) FAILED!");
//            System.out.println("==================================");
//
//            if (failures > 0) {
//                System.exit(1);
//            }
//
//        } finally {
//            Database.close();
//        }
//    }
//
//    // helper methods
//    private static void run(String label, DonationCommand cmd) {
//        invoker.execute(cmd);
//        show(label);
//    }
//
//    private static void undo(String label) {
//        check(label + " returns true", invoker.undo());
//        show(label);
//    }
//
//    private static void show(String label) {
//        System.out.println("\n-- " + label + " --");
//        System.out.println("Donations: " + model.findAll() + " | history size: " + invoker.getHistory().size()
//        );
//    }
//
//    private static void check(String what, boolean ok) {
//        System.out.println((ok ? "  PASS  " : "  FAIL  ") + what);
//        if (!ok) {
//            failures++;
//        }
//    }
//}