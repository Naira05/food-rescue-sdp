package AdapterDP;

// Adapter pattern: Adapter
public class CardPaymentAdapter implements PaymentGateway {

    private final BankCardAPI api;

    public CardPaymentAdapter(BankCardAPI api) {
        this.api = api;
    }

    @Override
    public String charge(double amount, String cardNumber) {
        try {
            return api.authorizeAndCapture(cardNumber, Math.round(amount * 100));
        } catch (IllegalStateException e) {
            return null;
        }
    }

    @Override
    public boolean refund(String transactionRef) {
        return api.reverseTransaction(transactionRef);
    }

    @Override
    public String getMethodName() {
        return "Bank card";
    }
}
