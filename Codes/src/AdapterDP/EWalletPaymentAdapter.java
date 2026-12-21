package AdapterDP;

import java.math.BigDecimal;
import java.math.RoundingMode;

// Adapter pattern: Adapter
public class EWalletPaymentAdapter implements PaymentGateway {

    private final EWalletAPI api;

    public EWalletPaymentAdapter(EWalletAPI api) {
        this.api = api;
    }

    @Override
    public String charge(double amount, String phoneNumber) {
        BigDecimal value = BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP);
        String reply = api.requestTransfer(phoneNumber, value);
        return reply.equals("REJECTED") ? null : reply;
    }

    @Override
    public boolean refund(String transactionRef) {
        return api.cancelTransfer(transactionRef).equals("CANCELLED");
    }

    @Override
    public String getMethodName() {
        return "E-wallet";
    }
}
