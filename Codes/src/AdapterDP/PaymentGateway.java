package AdapterDP;

// Adapter pattern: Target
public interface PaymentGateway {

    String charge(double amount, String account);

    boolean refund(String transactionRef);

    String getMethodName();
}
