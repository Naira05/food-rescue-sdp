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
    public PaymentResult charge(double amount, String phoneNumber) {
        BigDecimal value = BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP);
        EWalletAPI.TransferReceipt receipt = api.requestTransfer(phoneNumber, value);
        if (EWalletAPI.COMPLETED.equals(receipt.state())) {
            return PaymentResult.approved(receipt.transferId(), "Paid from wallet " + phoneNumber);
        }
        return PaymentResult.declined("DECLINED: " + receipt.reason());
    }

    @Override
    public boolean refund(String transactionRef) {
        return EWalletAPI.CANCELLED.equals(api.cancelTransfer(transactionRef));
    }

    @Override
    public String getMethodName() {
        return "E-wallet";
    }
}
