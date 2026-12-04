package AdapterDP;

// Adapter pattern: Target
public interface PaymentGateway {

    PaymentResult charge(double amount, String account);

    boolean refund(String transactionRef);

    String getMethodName();
}
