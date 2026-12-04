package AdapterDP;

// Adapter pattern: Adapter
public class CardPaymentAdapter implements PaymentGateway {

    private final BankCardAPI api;

    public CardPaymentAdapter(BankCardAPI api) {
        this.api = api;
    }

    @Override
    public PaymentResult charge(double amount, String cardNumber) {
        long cents = Math.round(amount * 100);
        try {
            String txId = api.authorizeAndCapture(cardNumber, cents);
            return PaymentResult.approved(txId, "Card ending " + lastFour(cardNumber) + " charged");
        } catch (IllegalStateException e) {
            return PaymentResult.declined(e.getMessage());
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

    private static String lastFour(String cardNumber) {
        String digits = cardNumber.replaceAll("\\D", "");
        return digits.length() >= 4 ? digits.substring(digits.length() - 4) : digits;
    }
}
