package FacadeDP;

import AdapterDP.BankCardAPI;
import AdapterDP.CardPaymentAdapter;
import AdapterDP.EWalletAPI;
import AdapterDP.EWalletPaymentAdapter;
import AdapterDP.PaymentGateway;
import AdapterDP.PaymentService;
import CoreModule.BeneficiaryManager;
import CoreModule.CoreModule;
import CoreModule.EventManager;
import CoreModule.VolunteerManager;
import FactoryDP.Creator.CashCreator;
import FactoryDP.Creator.DonationCreation;
import FactoryDP.Creator.FoodCreator;
import FactoryDP.Creator.GoodsCreator;
import MVC.donation.Donation;
import MVC.database.DistributionRepository;
import MVC.database.EventRepository;
import MVC.database.UserRepository;
import MVC.database.VolunteerTaskRepository;
import MVC.donation.DonationModel;
import ObserverDP.DonationEvent;
import StrategyDP.APPStrategy;
import StrategyDP.CommunicationManager;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Holds the extra modules of the system so that the facade has a single place to get them from.
 * Payments, events, volunteers and beneficiaries are CoreModules that can be enabled and disabled.
 */
public class ModuleManager {

    private final PaymentService payments;
    private final Map<String, PaymentGateway> gateways = new LinkedHashMap<>();
    private final Map<String, DonationCreation> creators = new LinkedHashMap<>();
    private final Map<Integer, DonationEvent> events = new HashMap<>();
    private final Map<String, CoreModule> modules = new LinkedHashMap<>();

    /** Event reminders are saved as in-app notifications. */
    public ModuleManager(DonationModel model) {
        this(model, new CommunicationManager(new APPStrategy()));
    }

    public ModuleManager(DonationModel model, CommunicationManager messenger) {
        // Adapter pattern: every payment method is reached through the same PaymentGateway
        gateways.put("CARD", new CardPaymentAdapter(new BankCardAPI()));
        gateways.put("WALLET", new EWalletPaymentAdapter(new EWalletAPI()));
        payments = new PaymentService(gateways.get("CARD"));

        // Factory Method pattern: one creator per kind of donation
        creators.put("CASH", new CashCreator(model));
        creators.put("FOOD", new FoodCreator(model));
        creators.put("GOODS", new GoodsCreator(model));

        // core modules
        register(payments);
        register(new EventManager(new EventRepository(), new UserRepository(), messenger));
        register(new VolunteerManager(new VolunteerTaskRepository()));
        register(new BeneficiaryManager(new DistributionRepository()));
    }

    /** Adds a module and starts it. Replaces a module that has the same name. */
    public void register(CoreModule m) {
        if (m == null) {
            throw new IllegalArgumentException("Module is required");
        }
        modules.put(key(m.getName()), m);
        m.start();
    }

    public void enable(String name) {
        get(name).start();
    }

    public void disable(String name) {
        get(name).stop();
    }

    public CoreModule get(String name) {
        CoreModule m = name == null ? null : modules.get(key(name));
        if (m == null) {
            throw new IllegalArgumentException("Unknown module '" + name + "'. Available modules: " + modules.keySet());
        }
        return m;
    }

    public List<CoreModule> getModules() {
        return List.copyOf(modules.values());
    }

    public EventManager events() {
        return (EventManager) get("Events");
    }

    public VolunteerManager volunteers() {
        return (VolunteerManager) get("Volunteers");
    }

    public BeneficiaryManager beneficiaries() {
        return (BeneficiaryManager) get("Beneficiaries");
    }

    private static String key(String name) {
        return name.trim().toUpperCase();
    }

    public PaymentService payments() {
        return payments;
    }

    public PaymentGateway gateway(String method) {
        PaymentGateway gateway = method == null ? null : gateways.get(method.trim().toUpperCase());
        if (gateway == null) {
            throw new IllegalArgumentException("Unknown payment method '" + method
                    + "'. Available methods: " + gateways.keySet());
        }
        return gateway;
    }

    public boolean hasCreator(String type) {
        return type != null && creators.containsKey(type.trim().toUpperCase());
    }

    public DonationCreation creator(String type) {
        return creators.get(type.trim().toUpperCase());
    }

    /** One event per donation, so everybody who registers for it is reminded together. */
    public DonationEvent eventFor(Donation donation) {
        return events.computeIfAbsent(donation.getDonationID(), id -> DonationEvent.created(donation));
    }
}
