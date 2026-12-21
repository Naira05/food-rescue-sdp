package TemplateDP.Admin;

import AdapterDP.Payment;
import ProxyDP.AdminService;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

public class PaymentsAdminPage extends AdminPage {
    private final Supplier<List<Payment>> paymentSource;
    private List<Payment> payments;

    // AdminService in the diagram does not expose a listPayments() method.
    // Supply a payment source that enforces the project's access rules.
    public PaymentsAdminPage(AdminService service,
                             Supplier<List<Payment>> paymentSource) {
        super(service);
        this.paymentSource = Objects.requireNonNull(paymentSource);
    }

    @Override
    protected void loadData() {
        payments = new ArrayList<>(paymentSource.get());
    }

    @Override
    protected void renderContent() {
        //System.out.println("=== Payments ===");

        for (Payment payment : payments) {
            System.out.println("ID: " + payment.getPaymentId()
                    + ", amount: " + payment.getAmount()
                    + ", status: " + payment.getStatus());
        }
    }
}

