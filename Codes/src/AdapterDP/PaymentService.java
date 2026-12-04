package AdapterDP;

import MVC.donation.Donation;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Adapter pattern: Client
public class PaymentService {

    private PaymentGateway gateway;
    private final List<Payment> payments = new ArrayList<>();
    private final Map<Integer, PaymentGateway> paidThrough = new HashMap<>();
    private int nextPaymentId = 1;

    public PaymentService(PaymentGateway gateway) {
        setGateway(gateway);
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
        if (donation == null) {
            throw new IllegalArgumentException("Donation is required");
        }
        PaymentResult result = gateway.charge(amount, account);
        Payment payment = new Payment(nextPaymentId++, donation.getDonationID(), donation.getDonorID(),
                amount, gateway.getMethodName(), result.isSuccess() ? Payment.PAID : Payment.FAILED,
                result.getTransactionRef(), LocalDateTime.now());
        payments.add(payment);
        if (result.isSuccess()) {
            paidThrough.put(payment.getPaymentId(), gateway);
        }
        return payment;
    }

    public boolean refund(int paymentId) {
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
