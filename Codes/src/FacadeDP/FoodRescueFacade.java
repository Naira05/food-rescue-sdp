package FacadeDP;

import AdapterDP.Payment;
import CommandDP.CommandInvoker;
import CoreModule.ModuleManager;
import FactoryDP.Creator.DonationRequest;
import MVC.controller.DonationController;
import MVC.controller.UserController;
import MVC.donation.Donation;
import MVC.user.Beneficiary;
import MVC.user.Donor;
import MVC.user.User;
import MVC.user.Volunteer;
import ObserverDP.DonationEvent;
import ProxyDP.AdminProtectionProxy;
import ProxyDP.AdminService;
import ProxyDP.ImpactReport;
import ProxyDP.RealAdminService;

import java.util.ArrayList;
import java.util.List;

/**
 * Facade pattern: one simple entry point to the whole system. The client calls these six
 * methods and never touches the controllers, payment adapters, factories, state machine
 * or event reminders directly.
 */
public class FoodRescueFacade {

    private final DonationController donations;
    private final UserController users;
    private final CommandInvoker invoker;
    private final ModuleManager modules;
    private final List<String> history = new ArrayList<>(); // facade actions that succeeded

    public FoodRescueFacade(DonationController donations, UserController users,
                            CommandInvoker invoker, ModuleManager modules) {
        if (donations == null || users == null || invoker == null || modules == null) {
            throw new IllegalArgumentException("The facade needs all of its subsystems");
        }
        this.donations = donations;
        this.users = users;
        this.invoker = invoker;
        this.modules = modules;
    }

    /**
     * A donor makes a donation. type is CASH, FOOD or GOODS (Factory Method),
     * or any donation type defined by the admin (goes through the donation controller).
     */
    public Donation makeDonation(Donor donor, String type, DonationRequest details) {
        if (donor == null) {
            throw new IllegalArgumentException("Donor is required");
        }
        if (details == null) {
            throw new IllegalArgumentException("Donation details are required");
        }
        Donation donation;
        if (modules.hasCreator(type)) {
            DonationRequest own = new DonationRequest(donor.getUserID(), details.getQuantity(),
                    details.getUnit(), details.getDescription(), details.getExpiryDate());
            donation = modules.creator(type).donate(own);
        } else {
            donation = donations.createDonation(donor, type, details.getDescription(),
                    details.getQuantity(), details.getUnit(), details.getExpiryDate());
        }
        record("makeDonation by donor " + donor.getUserID());
        return donation;
    }

    /**
     * Pays a cash donation. method is CARD or WALLET (Adapter); account is the card
     * number or the wallet phone number, which the chosen provider needs to charge.
     */
    public Payment payForDonation(int donationId, String method, String account) {
        Donation donation = donations.findDonation(donationId)
                .orElseThrow(() -> new IllegalArgumentException("No donation with id " + donationId));
        if (!"CASH".equalsIgnoreCase(donation.getType())) {
            throw new IllegalStateException("Only CASH donations can be paid for");
        }
        modules.payments().setGateway(modules.gateway(method));
        Payment payment = modules.payments().pay(donation, donation.getQuantity(), account);
        record("payForDonation #" + donationId);
        return payment;
    }

    /** A volunteer claims a donation (State pattern) and gets the pick-up as a task. */
    public Donation claimDonation(int id, Volunteer volunteer) {
        if (volunteer == null) {
            throw new IllegalArgumentException("Volunteer is required");
        }
        Donation donation = donations.claimDonation(id);
        users.assignTask(volunteer, "Pick up donation #" + id + " (" + donation.getDescription() + ")");
        record("claimDonation #" + id);
        return donation;
    }

    /** Gives a volunteer a task. */
    public void assignVolunteer(Volunteer volunteer, String task) {
        if (volunteer == null) {
            throw new IllegalArgumentException("Volunteer is required");
        }
        users.assignTask(volunteer, task);
        record("assignVolunteer " + volunteer.getUserID());
    }

    /** Registers a user for the reminders of an event (eventId is the donation's id). */
    public DonationEvent registerForEvent(User user, int eventId) {
        if (user == null) {
            throw new IllegalArgumentException("User is required");
        }
        Donation donation = donations.findDonation(eventId)
                .orElseThrow(() -> new IllegalArgumentException("No event (donation) with id " + eventId));
        DonationEvent event = modules.eventFor(donation);
        event.registerUsers(user);
        record("registerForEvent #" + eventId);
        return event;
    }

    /** Hands a donation over to a beneficiary: picks it up if needed, then delivers it. */
    public Donation distributeFood(Donation donation, Beneficiary beneficiary) {
        if (donation == null || beneficiary == null) {
            throw new IllegalArgumentException("Donation and beneficiary are required");
        }
        int id = donation.getDonationID();
        Donation current = donations.findDonation(id)
                .orElseThrow(() -> new IllegalArgumentException("No donation with id " + id));
        if (current.getSt() == Donation.Status.CLAIMED) {
            donations.pickUpDonation(id);
        }
        Donation delivered = donations.deliverDonation(id); // State pattern rejects any other status
        modules.eventFor(delivered).registerUsers(beneficiary);
        record("distributeFood #" + id);
        return delivered;
    }

    /** The Command pattern invoker (CommandDP) shared with the rest of the system for undoable donation commands. */
    public CommandInvoker getInvoker() {
        return invoker;
    }

    /** Names of the facade actions that succeeded, oldest first. */
    public List<String> getHistory() {
        return List.copyOf(history);
    }

    private void record(String action) {
        history.add(action); // recorded only when the action succeeded
    }

    /**
     * Generates a system impact report through the Protection Proxy (Admin only)
     * backed by a Virtual Proxy that lazily computes database aggregations on first read.
     */
    public ImpactReport generateImpactReport(User requester) {
        String who = requester == null ? "anonymous" : requester.getEmail();
        AdminService adminProxy = new AdminProtectionProxy(
                new RealAdminService(donations, users), requester);
        ImpactReport report = adminProxy.getImpactReport();
        record("generateImpactReport by " + who);
        return report;
    }
}
