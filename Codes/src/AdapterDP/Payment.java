package AdapterDP;

import java.time.LocalDateTime;

public class Payment {

    public static final String PAID = "PAID";
    public static final String FAILED = "FAILED";
    public static final String REFUNDED = "REFUNDED";

    private final int paymentId;
    private final int donationId;
    private final int donorId;
    private final double amount;
    private final String method;
    private String status;
    private final String transactionRef;
    private final LocalDateTime paidAt;

    public Payment(int paymentId, int donationId, int donorId, double amount, String method,
                   String status, String transactionRef, LocalDateTime paidAt) {
        this.paymentId = paymentId;
        this.donationId = donationId;
        this.donorId = donorId;
        this.amount = amount;
        this.method = method;
        this.status = status;
        this.transactionRef = transactionRef;
        this.paidAt = paidAt;
    }

    public int getPaymentId() { return paymentId; }
    public int getDonationId() { return donationId; }
    public int getDonorId() { return donorId; }
    public double getAmount() { return amount; }
    public String getMethod() { return method; }
    public String getStatus() { return status; }
    public String getTransactionRef() { return transactionRef; }
    public LocalDateTime getPaidAt() { return paidAt; }

    void setStatus(String status) { this.status = status; }

    @Override
    public String toString() {
        return String.format("Payment #%d | donation %d | %.2f EGP | %s | %s%s",
                paymentId, donationId, amount, method, status,
                transactionRef == null ? "" : " | " + transactionRef);
    }
}
