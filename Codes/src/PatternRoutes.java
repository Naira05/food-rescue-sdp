import AdapterDP.Payment;
import CommandDP.CreateDonationCommand;
import CommandDP.DeleteDonationCommand;
import CommandDP.UpdateStatusCommand;
import CoreModule.Event;
import CoreModule.ResourceDistribution;
import CoreModule.VolunteerTask;
import FacadeDP.FoodRescueFacade;
import CoreModule.ModuleManager;
import FactoryDP.Creator.DonationRequest;
import FactoryDP.Product.*;
import MVC.controller.DonationController;
import MVC.controller.UserController;
import MVC.donation.Donation;
import MVC.donation.DonationModel;
import MVC.user.*;
import ObserverDP.DonationEvent;
import ObserverDP.DonationObserver;
import ProxyDP.AdminProtectionProxy;
import ProxyDP.AdminService;
import ProxyDP.ImpactReport;
import ProxyDP.RealAdminService;
import ProxyDP.VirtualImpactReportProxy;
import SingletonDP.SystemConfig;
import StateDP.*;
import StrategyDP.APPStrategy;
import StrategyDP.CommunicationManager;
import StrategyDP.EmailStrategy;
import StrategyDP.SendResult;
import TemplateDP.Admin.*;
import TemplateDP.Report.*;

import com.sun.net.httpserver.HttpExchange;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

/**
 * Web endpoints for every design pattern of the project. Server.java handles the basic
 * MVC routes; anything it does not know is passed to {@link #handle}.
 *
 * Each route below says which pattern it shows. The pattern classes themselves are NOT changed:
 * this file only calls them and turns their results into JSON.
 */
public class PatternRoutes {

    // ------------------------------------------------------------------ wiring (set once by Server)
    static DonationModel model;
    static UserController users;
    static DonationController donations;
    static ModuleManager modules;             // Facade subsystem + Adapter + Factory + Core modules
    static FoodRescueFacade facade;           // Facade pattern
    static CommunicationManager donorComms, adminComms;   // Strategy pattern
    static final CommunicationManager appComms = new CommunicationManager(new APPStrategy());
    static String donorChannel = "APP", adminChannel = "EMAIL";

    static void init(DonationModel m, UserController u, DonationController d,
                     CommunicationManager donorC, CommunicationManager adminC) {
        model = m; users = u; donations = d; donorComms = donorC; adminComms = adminC;
        modules = new ModuleManager(model);
        modules.storePayments();
        facade = new FoodRescueFacade(donations, users, commands, modules);
        model.attach(activityFeed);               // Observer pattern: one more observer for the web
        model.attach(followerReminders);
    }

    // ------------------------------------------------------------------ Observer: live activity feed
    static final Deque<Map<String, Object>> feed = new ArrayDeque<>();
    static final DonationObserver activityFeed = event -> {
        Map<String, Object> e = new LinkedHashMap<>();
        e.put("type", event.type().name());
        e.put("donationId", event.donation().getDonationID());
        e.put("description", event.donation().getDescription());
        e.put("status", event.donation().getSt().name());
        e.put("previousStatus", event.previousStatus() == null ? null : event.previousStatus().name());
        e.put("at", event.occurredAt().toString());
        synchronized (feed) {
            feed.addFirst(e);
            while (feed.size() > 100) feed.removeLast();
        }
    };

    /** Tells everyone who follows a donation when its status changes. */
    static final DonationObserver followerReminders = event -> {
        if (event.type() != DonationEvent.Type.STATUS_CHANGED) return;
        Donation d = event.donation();
        for (User u : modules.eventFor(d).registeredUsers()) {
            appComms.sendMessage(u.getEmail(), "Reminder: donation #" + d.getDonationID()
                    + " (" + d.getDescription() + ") is now " + d.getSt() + ".");
        }
    };

    // ------------------------------------------------------------------ claims
    static boolean isCash(Donation d) { return "CASH".equalsIgnoreCase(d.getType()); }

    /** Donations that can be collected: cash is paid online, so nobody has to pick it up. */
    static List<Donation> pickups() {
        return donations.getAvailableDonations().stream().filter(d -> !isCash(d)).toList();
    }

    static Donation claim(User me, int id) {
        if (isCash(find(id))) throw new IllegalStateException("Cash donations are paid online and cannot be claimed");
        Donation d = me instanceof Volunteer v ? facade.claimDonation(id, v) : donations.claimDonation(id);
        if (!(me instanceof Admin)) donations.recordClaim(id, me.getUserID());
        return d;
    }

    /** The beneficiary collected the food they claimed: deliver it and record it as received. */
    static void receive(User me, int id) throws IOException {
        Server.need(me instanceof Beneficiary && donations.getDonationsClaimedBy(me.getUserID()).stream()
                .anyMatch(d -> d.getDonationID() == id), "You did not claim this donation");
        handOut((Beneficiary) me, find(id), null);
    }

    static void claimed(User me) throws IOException {
        send(raw(Server.donationList(donations.getDonationsClaimedBy(me.getUserID()))));
    }

    // ------------------------------------------------------------------ Protection Proxy: audit log
    static final List<AdminProtectionProxy> proxies = new ArrayList<>();

    static void audit(AdminProtectionProxy p) {
        synchronized (proxies) {
            proxies.add(p);
            if (proxies.size() > 300) proxies.remove(0);
        }
    }

    static List<String> auditLog() {
        List<String> all = new ArrayList<>();
        synchronized (proxies) { for (AdminProtectionProxy p : proxies) all.addAll(p.getAccessLog()); }
        all.sort(Comparator.reverseOrder());          // every entry starts with an ISO time stamp
        return all.size() > 150 ? new ArrayList<>(all.subList(0, 150)) : all;
    }

    /** Admin-only gate that goes through the Protection Proxy (and so lands in the audit log). */
    static AdminService admin(User me) {
        AdminService s = Server.adminServiceFor(me);
        s.ensureAccess();
        return s;
    }

    // ------------------------------------------------------------------ Command (undo) state
    static final CommandDP.CommandInvoker commands = new CommandDP.CommandInvoker();
    static final List<String> commandLabels = new ArrayList<>();
    // The commands keep a reference to "their" Donation object. Undoing a delete saves that object
    // again under a NEW id, so earlier commands must hold the very same object to stay valid.
    static final Map<Integer, Donation> commandObjects = new HashMap<>();

    static Donation commandTarget(int id) {
        Donation fresh = find(id);
        Donation known = commandObjects.get(id);
        if (known == null) { commandObjects.put(id, fresh); return fresh; }
        known.setSt(fresh.getSt());
        known.setQuantity(fresh.getQuantity());
        known.setDescription(fresh.getDescription());
        return known;
    }

    // ------------------------------------------------------------------ Virtual Proxy state
    static VirtualImpactReportProxy virtualReport;

    // ================================================================== router
    static boolean handle(HttpExchange ex, String m, String[] s, User me) throws IOException {
        current = ex;
        StringBuilder sb = new StringBuilder(m);
        for (int i = 0; i < s.length; i++) {
            sb.append(i == 0 ? " " : "/").append(s[i].matches("\\d+") ? "#" : s[i]);
        }
        String route = sb.toString();
        int id = s.length > 1 && s[1].matches("\\d+") ? Integer.parseInt(s[1]) : -1;

        switch (route) {
            // ---- Singleton + overview
            case "GET system" -> send(system());
            case "GET tax" -> tax(me);

            // ---- donations: single, documents (Decorator), state (State), payments (Adapter), facade
            case "GET donations/#" -> {
                Donation d = find(id);
                String donor = users.findById(d.getDonorID()).map(User::getName).orElse("Unknown donor");
                send(obj("donation", raw(Server.donation(d)), "donorName", donor));
            }
            case "GET donations/#/documents" -> documents(me, id);
            case "POST donations/#/transition" -> transition(me, id, Server.str(Server.body(ex), "action"));
            case "POST donations/#/pay" -> pay(me, id, Server.body(ex));
            case "POST donations/#/distribute" -> distribute(me, id, Server.body(ex));
            case "POST donations/#/follow" -> follow(me, id);
            case "GET donations/#/followers" -> send(followers(id));
            case "POST donations/#/remind" -> remind(me, id);
            case "POST donations/#/receive" -> receive(me, id);
            case "GET claims" -> claimed(me);
            case "GET states" -> send(stateTable());

            // ---- Adapter: payments
            case "GET payments" -> payments(me);
            case "POST payments/#/refund" -> refund(me, id);

            // ---- Command (undo)
            case "GET commands" -> { admin(me); send(commandState()); }
            case "POST commands" -> commandRun(me, Server.body(ex));
            case "POST commands/undo" -> commandUndo(me);

            // ---- Observer
            case "GET activity" -> { admin(me); send(activity()); }

            // ---- Strategy
            case "GET strategy" -> { admin(me); send(strategyState()); }
            case "PUT strategy" -> strategySet(me, Server.body(ex));
            case "POST strategy/test" -> strategyTest(me, Server.body(ex));

            // ---- Proxy
            case "GET proxy/log" -> { admin(me); send(obj("log", auditLog())); }
            case "POST proxy/simulate" -> { admin(me); send(proxySimulation()); }
            case "GET proxy/report" -> { admin(me); send(virtualState()); }
            case "POST proxy/report" -> virtualRun(me, Server.str(Server.body(ex), "action"));

            // ---- Template Method
            case "GET templates" -> { admin(me); send(templateList()); }
            case "POST templates/page" -> templatePage(me, Server.body(ex));
            case "POST templates/report" -> templateReport(me, Server.body(ex));

            // ---- Facade
            case "GET facade" -> { admin(me); send(obj("history", facade.getHistory())); }
            case "POST facade/assign" -> facadeAssign(me, Server.body(ex));

            // ---- Core modules
            case "PUT modules/events", "PUT modules/volunteers", "PUT modules/beneficiaries", "PUT modules/payments" ->
                    moduleToggle(me, s[1], Server.body(ex));
            case "GET events" -> events(me);
            case "POST events" -> eventCreate(me, Server.body(ex));
            case "POST events/#/register" -> eventRegister(me, id);
            case "POST events/#/remind" -> eventRemind(me, id);
            case "GET volunteer" -> volunteerSelf(me);
            case "POST volunteer/hours" -> volunteerHours(me, Server.body(ex));
            case "POST volunteer/tasks" -> volunteerTask(me, Server.body(ex));
            case "GET volunteers" -> volunteerList(me);
            case "GET beneficiary" -> beneficiarySelf(me);
            case "GET distributions" -> distributionList(me);

            default -> { return false; }
        }
        return true;
    }

    // ================================================================== Factory Method (+ Facade)
    /** POST /donations  -  kind CASH / FOOD / GOODS uses the Factory Method creators, anything else the normal controller. */
    static void createDonation(HttpExchange ex, User me) throws IOException {
        current = ex;
        Map<String, Object> b = Server.body(ex);
        Donor donor;
        if (me instanceof Donor d) {
            donor = d;
        } else if (me instanceof Admin) {
            User u = users.findById(intOf(b, "donorId")).orElse(null);
            Server.need(u instanceof Donor, "Choose an existing donor");
            donor = (Donor) u;
        } else {
            throw new Server.HttpError(403, "Only donors can create donations");
        }
        String kind = Server.str(b, "kind");
        String type = kind == null || kind.isBlank() ? Server.str(b, "type") : kind;
        String expiry = Server.str(b, "expiryDate");
        DonationRequest request = new DonationRequest(donor.getUserID(), Server.num(b, "quantity"),
                Server.str(b, "unit"), Server.str(b, "description"),
                expiry == null || expiry.isBlank() ? null : Server.date(expiry));
        Donation d = facade.makeDonation(donor, type, request);
        send(201, raw(Server.donation(d)));
    }

    // ================================================================== Singleton
    static Raw system() {
        SystemConfig a = SystemConfig.getInstance(), b = SystemConfig.getInstance();
        List<Object> mods = new ArrayList<>();
        for (var mod : modules.getModules()) mods.add(obj("name", mod.getName(), "enabled", mod.isEnabled()));
        return obj("organization", a.getOrganizationName(),
                "taxRate", a.getTaxDeductionRate(),
                "singleton", obj("sameInstance", a == b, "identity", Integer.toHexString(System.identityHashCode(a))),
                "modules", mods,
                "paymentMethods", List.of("CARD", "WALLET"),
                "creators", List.of("CASH", "FOOD", "GOODS"),
                "channels", obj("donor", donorChannel, "admin", adminChannel));
    }

    static void tax(User me) throws IOException {
        Server.need(me instanceof Donor, "Donors only");
        Donor d = (Donor) me;
        List<Donation> mine = donations.getDonationsByDonor(d.getUserID()).stream()
                .filter(x -> modules.payments().isPaid(x.getDonationID())).toList();   // only money that was really paid
        double cash = 0;
        for (Donation x : mine) if ("CASH".equalsIgnoreCase(x.getType())) cash += x.getQuantity();
        send(obj("cashTotal", cash, "rate", SystemConfig.getInstance().getTaxDeductionRate(),
                "deductible", d.calculate_tax_deduction(mine)));
    }

    // ================================================================== Decorator
    static void documents(User me, int id) throws IOException {
        Donation d = find(id);
        Server.need(me instanceof Admin || d.getDonorID() == me.getUserID(), "This is not your donation");
        double rate = SystemConfig.getInstance().getTaxDeductionRate();
        boolean cash = isCash(d) && modules.payments().isPaid(id);
        send(obj("receipt", raw(Server.receipt(d)),
                "taxDocument", obj("documentType", "Donation Record", "donationId", d.getDonationID(),
                        "donorId", d.getDonorID(), "donationType", d.getType(), "quantity", d.getQuantity(),
                        "unit", d.getUnit(), "donationDate", d.getDonationDate().toString(),
                        "status", d.getSt().name(), "deductible", cash ? d.getQuantity() * rate : 0.0, "rate", rate),
                // same order DonationController builds them in
                "chain", List.of("BasicDonationOperation", "ReceiptDecorator", "TaxDocumentDecorator"),
                "decorated", true));
    }

    // ================================================================== State
    static DonationState stateOf(Donation.Status s) {
        return switch (s.name()) {
            case "AVAILABLE" -> new AvailableState();
            case "CLAIMED" -> new ClaimedState();
            case "PICKED_UP" -> new PickedUpState();
            case "DELIVERED" -> new DeliveredState();
            default -> new ExpiredState();
        };
    }

    static final List<String> ACTIONS = List.of("claim", "pickUp", "deliver", "expire");

    /** Asks the real State classes what each action does (they never touch the context, so null is fine). */
    static Raw stateTable() {
        List<Object> rows = new ArrayList<>();
        for (Donation.Status st : Donation.Status.values()) {
            DonationState state = stateOf(st);
            Map<String, Object> t = new LinkedHashMap<>();
            for (String a : ACTIONS) {
                try {
                    Donation.Status to = switch (a) {
                        case "claim" -> state.claim(null);
                        case "pickUp" -> state.pickUp(null);
                        case "deliver" -> state.deliver(null);
                        default -> state.expire(null);
                    };
                    t.put(a, obj("to", to.name()));
                } catch (IllegalStateException e) {
                    t.put(a, obj("error", e.getMessage()));
                }
            }
            rows.add(obj("state", st.name(), "class", state.getClass().getSimpleName(), "transitions", t));
        }
        return obj("states", rows);
    }

    static void transition(User me, int id, String action) throws IOException {
        if (action == null) throw new IllegalArgumentException("Choose an action");
        boolean ok = switch (action) {
            case "claim" -> !(me instanceof Donor);
            case "pickUp", "deliver" -> me instanceof Volunteer || me instanceof Admin;
            case "expire" -> me instanceof Admin;
            default -> throw new IllegalArgumentException("Unknown action: " + action);
        };
        Server.need(ok, "Your role cannot do '" + action + "'");
        if (me instanceof Volunteer && !action.equals("claim")) {
            Server.need(donations.mayHandle(id, me.getUserID()), "Someone else claimed this donation");
        }
        Donation d = switch (action) {
            case "claim" -> claim(me, id);
            case "pickUp" -> donations.pickUpDonation(id);
            case "deliver" -> donations.deliverDonation(id);
            default -> donations.expireDonation(id);
        };
        send(raw(Server.donation(d)));
    }

    // ================================================================== Adapter (payments)
    static List<Payment> allPayments() {
        List<Payment> all = new ArrayList<>();
        for (User u : users.getAllUsers()) {
            if (u instanceof Donor) all.addAll(modules.payments().getPaymentHistory(u.getUserID()));
        }
        all.sort(Comparator.comparingInt(Payment::getPaymentId));
        return all;
    }

    static Raw paymentJson(Payment p) {
        return obj("id", p.getPaymentId(), "donationId", p.getDonationId(), "donorId", p.getDonorId(),
                "amount", p.getAmount(), "method", p.getMethod(), "status", p.getStatus(),
                "transactionRef", p.getTransactionRef(), "paidAt", p.getPaidAt().toString());
    }

    static void pay(User me, int id, Map<String, Object> b) throws IOException {
        Server.need(me instanceof Donor, "Only donors can pay");
        Donation d = find(id);
        Server.need(d.getDonorID() == me.getUserID(), "This is not your donation");
        if (modules.payments().isPaid(id)) throw new IllegalStateException("This donation is already paid");
        Payment p = facade.payForDonation(id, Server.str(b, "method"), Server.str(b, "account"));
        send(201, paymentJson(p));
    }

    static void payments(User me) throws IOException {
        List<Payment> l;
        if (me instanceof Donor) l = modules.payments().getPaymentHistory(me.getUserID());
        else if (me instanceof Admin) { admin(me); l = allPayments(); }
        else throw new Server.HttpError(403, "Not allowed");
        List<Object> out = new ArrayList<>();
        for (Payment p : l) out.add(paymentJson(p));
        send(obj("payments", out, "gateway", modules.payments().getGateway().getMethodName(),
                "enabled", modules.payments().isEnabled()));
    }

    static void refund(User me, int paymentId) throws IOException {
        Payment p = allPayments().stream().filter(x -> x.getPaymentId() == paymentId).findFirst()
                .orElseThrow(() -> new Server.HttpError(404, "Payment not found"));
        Server.need(me instanceof Admin || p.getDonorId() == me.getUserID(), "This is not your payment");
        send(obj("refunded", modules.payments().refund(paymentId)));
    }

    // ================================================================== Command (undo)
    static Raw commandState() {
        List<Object> h = new ArrayList<>();
        for (int i = commandLabels.size() - 1; i >= 0; i--) h.add(commandLabels.get(i));   // newest first
        return obj("history", h, "canUndo", !commandLabels.isEmpty());
    }

    static void commandRun(User me, Map<String, Object> b) throws IOException {
        admin(me);
        String action = Server.str(b, "action");
        if (action == null) throw new IllegalArgumentException("Choose a command");
        switch (action) {
            case "create" -> {
                User u = users.findById(intOf(b, "donorId")).orElse(null);
                Server.need(u instanceof Donor, "Choose an existing donor");
                Donation d = checkedDonation(u.getUserID(), b);
                commands.execute(new CreateDonationCommand(model, d));
                commandObjects.put(d.getDonationID(), d);
                commandLabels.add("Added donation #" + d.getDonationID() + " (" + d.getDescription() + ")");
            }
            case "status" -> {
                Donation d = commandTarget(intOf(b, "donationId"));
                Donation.Status to = Donation.Status.of(Server.str(b, "status"));
                requireAllowed(d.getSt(), to);
                String label = "Changed #" + d.getDonationID() + " from " + d.getSt().name().replace('_', ' ').toLowerCase() + " to " + to.name().replace('_', ' ').toLowerCase();
                commands.execute(new UpdateStatusCommand(model, d, to));
                commandLabels.add(label);
            }
            case "delete" -> {
                Donation d = commandTarget(intOf(b, "donationId"));
                commands.execute(new DeleteDonationCommand(model, d));
                commandLabels.add("Deleted donation #" + d.getDonationID() + " (" + d.getDescription() + ")");
            }
            default -> throw new IllegalArgumentException("Unknown command: " + action);
        }
        send(commandState());
    }

    /** Uses the checks of the donation products (Factory Method) without saving anything yet. */
    static Donation checkedDonation(int donorId, Map<String, Object> b) {
        String type = String.valueOf(Server.str(b, "type")).toUpperCase(), unit = Server.str(b, "unit"), desc = Server.str(b, "description");
        String expiry = Server.str(b, "expiryDate");
        double qty = Server.num(b, "quantity");
        LocalDate until = type.equals("FOOD") ? Server.date(expiry) : DonationProcessor.NO_EXPIRY;
        switch (type) {
            case "CASH" -> new CashDonation(model, donorId, qty, unit, desc);
            case "FOOD" -> new FoodDonation(model, donorId, qty, unit, desc, until);
            case "GOODS" -> new GoodsDonation(model, donorId, qty, unit, desc);
            default -> throw new IllegalArgumentException("Donation type must be CASH, FOOD or GOODS");
        }
        String u = unit == null || unit.isBlank() ? "pcs" : unit.trim();
        return new Donation(0, donorId, type, qty, type.equals("CASH") ? u.toUpperCase() : u, until,
                LocalDate.now(), Donation.Status.AVAILABLE, desc.trim());
    }

    /** Asks the State classes whether a donation may move from one status to the other. */
    static void requireAllowed(Donation.Status from, Donation.Status to) {
        DonationState state = stateOf(from);
        Donation.Status reached = switch (to.name()) {
            case "CLAIMED" -> state.claim(null);
            case "PICKED_UP" -> state.pickUp(null);
            case "DELIVERED" -> state.deliver(null);
            case "EXPIRED" -> state.expire(null);
            default -> null;
        };
        if (reached != to) throw new IllegalStateException("Cannot move a donation back to " + to);
    }

    static void commandUndo(User me) throws IOException {
        admin(me);
        boolean undone = commands.undo();
        String label = null;
        if (undone) label = commandLabels.remove(commandLabels.size() - 1);
        send(obj("undone", undone, "label", label, "state", commandState()));
    }

    // ================================================================== Observer
    static Raw activity() {
        List<Object> events;
        synchronized (feed) { events = new ArrayList<>(feed); }
        return obj("events", events, "observers", List.of(
                obj("name", "DonationView", "role", "Prints receipts and lists to the server console (the console View of MVC)"),
                obj("name", "DonorNotification", "role", "Tells the donor when a donation is created, changes status or is removed"),
                obj("name", "AdminNotification", "role", "Tells the admin about every change"),
                obj("name", "ActivityFeed", "role", "Records each event for this page")));
    }

    // ================================================================== Strategy
    static Raw strategyState() {
        return obj("donor", donorChannel, "admin", adminChannel, "options", List.of("APP", "EMAIL"));
    }

    static void strategySet(User me, Map<String, Object> b) throws IOException {
        admin(me);
        String target = Server.str(b, "target"), channel = String.valueOf(Server.str(b, "channel")).toUpperCase();
        if (!channel.equals("APP") && !channel.equals("EMAIL")) throw new IllegalArgumentException("Channel must be APP or EMAIL");
        StrategyDP.CommunicationStrategy strategy = channel.equals("APP") ? new APPStrategy() : new EmailStrategy();
        if ("donor".equals(target)) { donorComms.setStrategy(strategy); donorChannel = channel; }
        else if ("admin".equals(target)) { adminComms.setStrategy(strategy); adminChannel = channel; }
        else throw new IllegalArgumentException("Target must be donor or admin");
        send(strategyState());
    }

    static void strategyTest(User me, Map<String, Object> b) throws IOException {
        admin(me);
        String target = Server.str(b, "target"), to = Server.str(b, "recipient"), msg = Server.str(b, "message");
        if (to == null || to.isBlank()) throw new IllegalArgumentException("Recipient is required");
        if (msg == null || msg.isBlank()) throw new IllegalArgumentException("Message is required");
        CommunicationManager cm = "admin".equals(target) ? adminComms : donorComms;
        SendResult r = cm.sendMessage(to.trim(), msg.trim());
        send(obj("success", r.isSuccess(), "details", r.getDetails(),
                "channel", "admin".equals(target) ? adminChannel : donorChannel));
    }

    // ================================================================== Proxy
    static Raw proxySimulation() {
        List<Object> attempts = new ArrayList<>();
        User donor = users.getAllUsers().stream().filter(u -> u instanceof Donor).findFirst()
                .orElse(new Donor(-1, "Guest donor", "guest@example.org", "", "Donor", ""));
        User volunteer = users.getAllUsers().stream().filter(u -> u instanceof Volunteer).findFirst().orElse(null);
        List<Object[]> callers = new ArrayList<>();
        callers.add(new Object[]{"A donor (" + donor.getName() + ")", donor});
        if (volunteer != null) callers.add(new Object[]{"A volunteer (" + volunteer.getName() + ")", volunteer});
        callers.add(new Object[]{"Nobody logged in", null});
        for (Object[] c : callers) {
            AdminProtectionProxy p = new AdminProtectionProxy(new RealAdminService(donations, users), (User) c[1], true);
            audit(p);
            for (String action : List.of("listUsers", "getImpactReport")) {
                try {
                    if (action.equals("listUsers")) p.listUsers(); else p.getImpactReport();
                    attempts.add(obj("who", c[0], "action", action, "allowed", true, "message", "Allowed"));
                } catch (RuntimeException e) {
                    attempts.add(obj("who", c[0], "action", action, "allowed", false, "message", e.getMessage()));
                }
            }
        }
        return obj("attempts", attempts);
    }

    static Raw virtualState() {
        return obj("exists", virtualReport != null, "loaded", virtualReport != null && virtualReport.isLoaded(),
                "title", virtualReport == null ? null : virtualReport.getTitle());
    }

    static void virtualRun(User me, String action) throws IOException {
        if (action == null) throw new IllegalArgumentException("Choose an action");
        AdminService svc = admin(me);
        switch (action) {
            case "create" -> {
                ImpactReport r = svc.getImpactReport();        // lightweight placeholder, no queries yet
                virtualReport = (VirtualImpactReportProxy) r;
                send(obj("state", virtualState()));
            }
            case "read" -> {
                if (virtualReport == null) throw new IllegalStateException("Create the proxy first");
                boolean wasLoaded = virtualReport.isLoaded();
                Raw details = reportDetails(virtualReport);     // first read: this is what loads the real report
                send(obj("state", virtualState(), "wasLoaded", wasLoaded, "report", details));
            }
            case "invalidate" -> {
                if (virtualReport == null) throw new IllegalStateException("Create the proxy first");
                virtualReport.invalidate();
                send(obj("state", virtualState()));
            }
            default -> throw new IllegalArgumentException("Unknown action: " + action);
        }
    }

    static Raw reportDetails(ImpactReport r) {
        return obj("title", r.getTitle(), "totalDonations", r.getTotalDonations(), "totalUsers", r.getTotalUsers(),
                "totalFoodRequests", r.getTotalFoodRequests(), "totalVolunteerAssignments", r.getTotalVolunteerAssignments(),
                "byStatus", r.getDonationsByStatus(), "byType", r.getQuantityByType(),
                "generatedAt", r.getGeneratedAt().toString(), "summary", r.getSummary());
    }

    // ================================================================== Template Method
    static final Map<String, String> PAGES = new LinkedHashMap<>();
    static final Map<String, String> REPORTS = new LinkedHashMap<>();
    static {
        PAGES.put("users", "UsersAdminPage");
        PAGES.put("donationRecords", "DonationRecordsPage");
        PAGES.put("donationTypes", "DonationTypesPage");
        PAGES.put("payments", "PaymentsAdminPage");
        PAGES.put("reports", "ReportsAdminPage");
        REPORTS.put("donation", "DonationReport");
        REPORTS.put("payment", "PaymentReport");
        REPORTS.put("volunteerHours", "VolunteerHoursReport");
        REPORTS.put("beneficiaryImpact", "BeneficiaryImpactReport");
    }

    static Raw templateList() {
        List<Object> pages = new ArrayList<>(), reports = new ArrayList<>();
        PAGES.forEach((k, v) -> pages.add(obj("id", k, "class", v)));
        REPORTS.forEach((k, v) -> reports.add(obj("id", k, "class", v, "hasCharts", k.equals("donation"))));
        return obj("pages", pages, "reports", reports);
    }

    static ReportGenerator generator(String id) {
        return switch (id == null ? "donation" : id) {
            case "donation" -> new DonationReport(donations::getDonations);
            case "payment" -> new PaymentReport(PatternRoutes::allPayments);
            case "volunteerHours" -> new VolunteerHoursReport(() -> {
                Map<Integer, Double> hours = new TreeMap<>();
                for (User u : users.getAllUsers()) {
                    if (u instanceof Volunteer v) hours.put(v.getUserID(), modules.volunteers().getTotalHours(v));
                }
                return hours;
            });
            case "beneficiaryImpact" -> new BeneficiaryImpactReport(() -> {
                List<ResourceDistribution> all = new ArrayList<>();
                for (User u : users.getAllUsers()) {
                    if (u instanceof Beneficiary b) all.addAll(modules.beneficiaries().getDistributions(b));
                }
                return all;
            });
            default -> throw new IllegalArgumentException("Unknown report: " + id);
        };
    }

    static void templatePage(User me, Map<String, Object> b) throws IOException {
        AdminService svc = Server.adminServiceFor(me);
        String id = String.valueOf(Server.str(b, "id"));
        AdminPage page = switch (id) {
            case "users" -> new UsersAdminPage(svc);
            case "donationRecords" -> new DonationRecordsPage(svc);
            case "donationTypes" -> new DonationTypesPage(svc);
            case "payments" -> new PaymentsAdminPage(svc, PatternRoutes::allPayments);
            // case "reports" -> new ReportsAdminPage(svc, generator(Server.str(b, "report")));
            default -> throw new IllegalArgumentException("Unknown page: " + id);
        };
        send(obj("output", capture(page::render)));     // render() = ensureAccess -> loadData -> renderContent
    }

    static void templateReport(User me, Map<String, Object> b) throws IOException {
        admin(me);
        ReportGenerator g = generator(Server.str(b, "id"));
        send(obj("output", capture(g::generateReport)));
    }

    /** The template classes print to the console, so for the web we collect what they print. */
    static synchronized String capture(Runnable r) {
        PrintStream old = System.out;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        System.setOut(new PrintStream(bytes, true, StandardCharsets.UTF_8));
        try {
            r.run();
        } finally {
            System.out.flush();
            System.setOut(old);
        }
        return bytes.toString(StandardCharsets.UTF_8).trim();
    }

    // ================================================================== Facade
    static void facadeAssign(User me, Map<String, Object> b) throws IOException {
        admin(me);
        User u = users.findById(intOf(b, "volunteerId")).orElse(null);
        Server.need(u instanceof Volunteer, "Choose an existing volunteer");
        facade.assignVolunteer((Volunteer) u, Server.str(b, "task"));
        send(obj("ok", true));
    }

    static void distribute(User me, int id, Map<String, Object> b) throws IOException {
        Server.need(me instanceof Admin || me instanceof Volunteer, "Only admins or volunteers can distribute food");
        Donation d = find(id);
        User u = users.findById(intOf(b, "beneficiaryId")).orElse(null);
        Server.need(u instanceof Beneficiary, "Choose an existing beneficiary");
        if (me instanceof Volunteer) Server.need(donations.mayHandle(id, me.getUserID()), "Someone else claimed this donation");
        String q = Server.str(b, "quantity");
        handOut((Beneficiary) u, d, q == null || q.isBlank() ? null : Server.num(b, "quantity"));
    }

    /** Hands out part of a donation, or everything that is left (quantity null). It is delivered once nothing is left. */
    static void handOut(Beneficiary to, Donation d, Double quantity) throws IOException {
        int id = d.getDonationID();
        if (isCash(d)) throw new IllegalStateException("Cash donations cannot be handed out");
        double left = d.getQuantity() - modules.beneficiaries().getHandedOut(id);
        double qty = quantity == null ? left : quantity;
        if (d.getSt() != Donation.Status.CLAIMED && d.getSt() != Donation.Status.PICKED_UP) {
            throw new IllegalStateException("Only a claimed or picked up donation can be handed out");
        }
        if (qty <= 0) throw new IllegalArgumentException("Quantity must be positive");
        if (qty > left + 1e-9) throw new IllegalArgumentException("Cannot hand out more than what is left (" + js(left) + " " + d.getUnit() + ")");
        Donation delivered;
        if (left - qty > 1e-9) {
            delivered = d.getSt() == Donation.Status.CLAIMED ? donations.pickUpDonation(id) : d;   // the rest stays available to hand out
        } else {
            delivered = facade.distributeFood(d, to);     // picks up if needed, then delivers (State)
        }
        ResourceDistribution rd = modules.beneficiaries()
                .recordDistribution(new ResourceDistribution(to.getUserID(), id, qty, LocalDate.now()));
        send(obj("donation", raw(Server.donation(delivered)), "distributionId", rd.getDistributionId()));
    }

    static void follow(User me, int id) throws IOException {
        DonationEvent ev = facade.registerForEvent(me, id);
        send(followerNames(ev));
    }

    static Raw followers(int id) {
        return followerNames(modules.eventFor(find(id)));
    }

    static Raw followerNames(DonationEvent ev) {
        List<Object> names = new ArrayList<>();
        for (User u : ev.registeredUsers()) names.add(u.getName());
        return obj("followers", names);
    }

    static void remind(User me, int id) throws IOException {
        Donation d = find(id);
        Server.need(me instanceof Admin || d.getDonorID() == me.getUserID(), "Only the donor or an admin can send reminders");
        DonationEvent ev = modules.eventFor(d);
        ev.sendReminder();                                        // console output of the pattern class
        int sent = 0;
        for (User u : ev.registeredUsers()) {                     // plus an in-app notification for the web
            if (appComms.sendMessage(u.getEmail(), "Reminder: donation #" + d.getDonationID()
                    + " (" + d.getDescription() + ") is " + d.getSt() + ".").isSuccess()) sent++;
        }
        send(obj("sent", sent));
    }

    // ================================================================== Core modules
    static void moduleToggle(User me, String name, Map<String, Object> b) throws IOException {
        admin(me);
        boolean on = "true".equals(Server.str(b, "enabled"));
        if (on) modules.enable(name); else modules.disable(name);
        send(system());
    }

    static Raw eventJson(Event e, User me, boolean withNames) {
        List<User> attendees = modules.events().trackAttendance(e);
        List<Object> names = new ArrayList<>();
        boolean joined = false;
        for (User u : attendees) {
            if (u.getUserID() == me.getUserID()) joined = true;
            if (withNames) names.add(u.getName() + " (" + u.getRole() + ")");
        }
        return obj("id", e.getEventId(), "title", e.getTitle(), "date", e.getDate().toString(),
                "location", e.getLocation(), "capacity", e.getCapacity(), "attendees", attendees.size(),
                "joined", joined, "names", withNames ? names : null);
    }

    static void events(User me) throws IOException {
        List<Object> out = new ArrayList<>();
        for (Event e : modules.events().listEvents()) out.add(eventJson(e, me, me instanceof Admin));
        send(obj("events", out));
    }

    static void eventCreate(User me, Map<String, Object> b) throws IOException {
        admin(me);
        Event e = modules.events().createEvent(new Event(Server.str(b, "title"), Server.date(Server.str(b, "date")),
                Server.str(b, "location"), intOf(b, "capacity")));
        send(201, eventJson(e, me, true));
    }

    static Event findEvent(int id) {
        return modules.events().listEvents().stream().filter(e -> e.getEventId() == id).findFirst()
                .orElseThrow(() -> new Server.HttpError(404, "Event not found"));
    }

    static void eventRegister(User me, int id) throws IOException {
        modules.events().registerAttendee(me, findEvent(id));
        send(eventJson(findEvent(id), me, me instanceof Admin));
    }

    static void eventRemind(User me, int id) throws IOException {
        admin(me);
        send(obj("sent", modules.events().sendReminders(findEvent(id))));
    }

    static void volunteerSelf(User me) throws IOException {
        Server.need(me instanceof Volunteer, "Volunteers only");
        Volunteer v = (Volunteer) me;
        List<Object> tasks = new ArrayList<>();
        for (VolunteerTask t : modules.volunteers().getTasks(v)) {
            tasks.add(obj("id", t.getTaskId(), "description", t.getDescription(),
                    "requiredSkills", t.getRequiredSkills(), "hours", t.getHours()));
        }
        send(obj("tasks", tasks, "totalHours", modules.volunteers().getTotalHours(v), "skills", v.getSkills(),
                "certificate", modules.volunteers().generateCertificate(v), "simpleCertificate", v.viewCertificate()));
    }

    static void volunteerHours(User me, Map<String, Object> b) throws IOException {
        Server.need(me instanceof Volunteer, "Volunteers only");
        modules.volunteers().logHours((Volunteer) me, Server.num(b, "hours"));
        volunteerSelf(me);
    }

    static void volunteerTask(User me, Map<String, Object> b) throws IOException {
        admin(me);
        User u = users.findById(intOf(b, "volunteerId")).orElse(null);
        Server.need(u instanceof Volunteer, "Choose an existing volunteer");
        modules.volunteers().assignToTask((Volunteer) u, new VolunteerTask(Server.str(b, "description"),
                Server.str(b, "requiredSkills"), Server.num(b, "hours")));
        send(201, obj("ok", true));
    }

    static void volunteerList(User me) throws IOException {
        admin(me);
        List<Object> out = new ArrayList<>();
        for (User u : users.getAllUsers()) {
            if (u instanceof Volunteer v) {
                out.add(obj("id", v.getUserID(), "name", v.getName(), "skills", v.getSkills(),
                        "totalHours", modules.volunteers().getTotalHours(v),
                        "tasks", modules.volunteers().getTasks(v).size()));
            }
        }
        send(obj("volunteers", out));
    }

    static void beneficiarySelf(User me) throws IOException {
        Server.need(me instanceof Beneficiary, "Beneficiaries only");
        Beneficiary b = (Beneficiary) me;
        List<Object> list = new ArrayList<>();
        for (ResourceDistribution d : modules.beneficiaries().getDistributions(b)) list.add(distributionJson(d));
        send(obj("needs", modules.beneficiaries().trackNeeds(b), "impact", modules.beneficiaries().evaluateImpact(b),
                "distributions", list));
    }

    static void distributionList(User me) throws IOException {
        admin(me);
        List<Object> list = new ArrayList<>();
        for (User u : users.getAllUsers()) {
            if (u instanceof Beneficiary b) {
                for (ResourceDistribution d : modules.beneficiaries().getDistributions(b)) {
                    list.add((obj("id", d.getDistributionId(), "beneficiary", b.getName(), "donationId", d.getDonationId(),
                            "quantity", d.getQuantity(), "date", d.getDate().toString())));
                }
            }
        }
        send(obj("distributions", list));
    }

    static Raw distributionJson(ResourceDistribution d) {
        return (obj("id", d.getDistributionId(), "donationId", d.getDonationId(),
                "quantity", d.getQuantity(), "date", d.getDate().toString()));
    }

    // ================================================================== helpers
    static Donation find(int id) {
        return donations.findDonation(id).orElseThrow(() -> new Server.HttpError(404, "Donation not found"));
    }

    static int intOf(Map<String, Object> b, String k) {
        try { return (int) Double.parseDouble(String.valueOf(b.get(k))); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("'" + k + "' must be a number"); }
    }

    static void send(Raw json) throws IOException { Server.send(current, 200, json.json()); }
    static void send(int code, Raw json) throws IOException { Server.send(current, code, json.json()); }

    // The router is only ever called from Server.handle on the single HTTP thread.
    private static HttpExchange current;

    // ------------------------------------------------------------------ tiny JSON writer
    record Raw(String json) { }
    static Raw raw(String json) { return new Raw(json); }

    static Raw obj(Object... kv) {
        StringBuilder sb = new StringBuilder("{");
        for (int i = 0; i < kv.length; i += 2) {
            if (i > 0) sb.append(',');
            sb.append(Server.q(String.valueOf(kv[i]))).append(':').append(js(kv[i + 1]));
        }
        return new Raw(sb.append('}').toString());
    }

    static String js(Object o) {
        if (o == null) return "null";
        if (o instanceof Raw r) return r.json();
        if (o instanceof String s) return Server.q(s);
        if (o instanceof Boolean) return o.toString();
        if (o instanceof Double d) return d.isNaN() || d.isInfinite() ? "null" : (d == Math.rint(d) && Math.abs(d) < 1e15 ? String.valueOf(d.longValue()) : d.toString());
        if (o instanceof Number) return o.toString();
        if (o instanceof Map<?, ?> m) {
            StringBuilder sb = new StringBuilder("{");
            boolean first = true;
            for (Map.Entry<?, ?> e : m.entrySet()) {
                if (!first) sb.append(',');
                first = false;
                sb.append(Server.q(String.valueOf(e.getKey()))).append(':').append(js(e.getValue()));
            }
            return sb.append('}').toString();
        }
        if (o instanceof Collection<?> c) {
            StringBuilder sb = new StringBuilder("[");
            boolean first = true;
            for (Object x : c) {
                if (!first) sb.append(',');
                first = false;
                sb.append(js(x));
            }
            return sb.append(']').toString();
        }
        return Server.q(o.toString());
    }
}
