package AdapterDP;

import CoreModule.CoreModule;
import MVC.donation.Donation;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Adapter pattern: Client. Also a CoreModule, so the ModuleManager can turn payments on and off.
public class PaymentService implements CoreModule {

    private PaymentGateway gateway;
    private final List<Payment> payments = new ArrayList<>();
    private final Map<Integer, PaymentGateway> paidThrough = new HashMap<>();
    private int nextPaymentId = 1;
    private boolean enabled = true;

    public PaymentService(PaymentGateway gateway) {
        setGateway(gateway);
    }

    @Override
    public String getName() {
        return "Payments";
    }

    @Override
    public void start() {
        enabled = true;
    }

    @Override
    public void stop() {
        enabled = false;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    private void requireEnabled() {
        if (!enabled) {
            throw new IllegalStateException("Payments module is disabled");
        }
    }

    public void setGateway(PaymentGateway gateway) {
        if (gateway == null) {
            throw new IllegalArgumentException("A payment gateway is required");
        }
        this.gateway = gateway;
    }

    public PaymentGateway getGateway() {
        return gateway;
    }

    public Payment pay(Donation donation, double amount, String account) {
        requireEnabled();
        if (donation == null) {
            throw new IllegalArgumentException("Donation is required");
        }
        String transactionRef = gateway.charge(amount, account);
        boolean paid = transactionRef != null;
        Payment payment = new Payment(nextPaymentId++, donation.getDonationID(), donation.getDonorID(),
                amount, gateway.getMethodName(), paid ? Payment.PAID : Payment.FAILED,
                transactionRef, LocalDateTime.now());
        payments.add(payment);
        if (paid) {
            paidThrough.put(payment.getPaymentId(), gateway);
        }
        return payment;
    }

    public boolean refund(int paymentId) {
        requireEnabled();
        Payment payment = findPayment(paymentId);
        if (payment == null || !Payment.PAID.equals(payment.getStatus())) {
            return false;
        }
        boolean refunded = paidThrough.get(paymentId).refund(payment.getTransactionRef());
        if (refunded) {
            payment.setStatus(Payment.REFUNDED);
        }
        return refunded;
    }

    public List<Payment> getPaymentHistory(int donorId) {
        List<Payment> result = new ArrayList<>();
        for (Payment p : payments) {
            if (p.getDonorId() == donorId) {
                result.add(p);
            }
        }
        return result;
    }

    private Payment findPayment(int paymentId) {
        for (Payment p : payments) {
            if (p.getPaymentId() == paymentId) {
                return p;
            }
        }
        return null;
    }
}
