package AdapterDP;

public class PaymentResult {

    private final boolean success;
    private final String transactionRef;
    private final String message;

    public PaymentResult(boolean success, String transactionRef, String message) {
        this.success = success;
        this.transactionRef = transactionRef;
        this.message = message;
    }

    public static PaymentResult approved(String transactionRef, String message) {
        return new PaymentResult(true, transactionRef, message);
    }

    public static PaymentResult declined(String message) {
        return new PaymentResult(false, null, message);
    }

    public boolean isSuccess() { return success; }
    public String getTransactionRef() { return transactionRef; }
    public String getMessage() { return message; }

    @Override
    public String toString() {
        return (success ? "APPROVED " + transactionRef : "DECLINED") + " - " + message;
    }
}
