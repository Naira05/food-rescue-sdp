package FacadeDP;

import AdapterDP.BankCardAPI;
import AdapterDP.CardPaymentAdapter;
import AdapterDP.EWalletAPI;
import AdapterDP.EWalletPaymentAdapter;
import AdapterDP.PaymentGateway;
import AdapterDP.PaymentService;
import FactoryDP.Creator.CashCreator;
import FactoryDP.Creator.DonationCreation;
import FactoryDP.Creator.FoodCreator;
import FactoryDP.Creator.GoodsCreator;
import MVC.donation.Donation;
import MVC.donation.DonationModel;
import ObserverDP.DonationEvent;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Holds the extra modules of the system (payments, donation factories, event reminders)
 * so that the facade has a single place to get them from.
 */
public class ModuleManager {

    private final PaymentService payments;
    private final Map<String, PaymentGateway> gateways = new LinkedHashMap<>();
    private final Map<String, DonationCreation> creators = new LinkedHashMap<>();
    private final Map<Integer, DonationEvent> events = new HashMap<>();

    public ModuleManager(DonationModel model) {
        // Adapter pattern: every payment method is reached through the same PaymentGateway
        gateways.put("CARD", new CardPaymentAdapter(new BankCardAPI()));
        gateways.put("WALLET", new EWalletPaymentAdapter(new EWalletAPI()));
        payments = new PaymentService(gateways.get("CARD"));

        // Factory Method pattern: one creator per kind of donation
        creators.put("CASH", new CashCreator(model));
        creators.put("FOOD", new FoodCreator(model));
        creators.put("GOODS", new GoodsCreator(model));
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
