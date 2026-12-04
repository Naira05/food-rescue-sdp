package AdapterDP;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

// Adapter pattern: Adaptee
public class EWalletAPI {

    public static final String COMPLETED = "COMPLETED";
    public static final String REJECTED = "REJECTED";
    public static final String CANCELLED = "CANCELLED";

    public record TransferReceipt(String transferId, String state, String reason) { }

    private static final BigDecimal STARTING_BALANCE = new BigDecimal("10000.00");

    private final Map<String, BigDecimal> balances = new HashMap<>();
    private final Map<String, String> transferStates = new HashMap<>();
    private final Map<String, String> transferWallets = new HashMap<>();
    private final Map<String, BigDecimal> transferAmounts = new HashMap<>();

    public TransferReceipt requestTransfer(String phoneNumber, BigDecimal amount) {
        if (phoneNumber == null || !phoneNumber.matches("01[0125]\\d{8}")) {
            return new TransferReceipt(null, REJECTED, "unknown wallet number");
        }
        if (amount == null || amount.signum() <= 0) {
            return new TransferReceipt(null, REJECTED, "amount must be positive");
        }
        BigDecimal balance = balances.getOrDefault(phoneNumber, STARTING_BALANCE);
        if (balance.compareTo(amount) < 0) {
            return new TransferReceipt(null, REJECTED, "insufficient wallet balance");
        }
        balances.put(phoneNumber, balance.subtract(amount));
        String id = "WAL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        transferStates.put(id, COMPLETED);
        transferWallets.put(id, phoneNumber);
        transferAmounts.put(id, amount);
        return new TransferReceipt(id, COMPLETED, "transfer completed");
    }

    public String cancelTransfer(String transferId) {
        if (!COMPLETED.equals(transferStates.get(transferId))) {
            return REJECTED;
        }
        String wallet = transferWallets.get(transferId);
        balances.put(wallet, balances.get(wallet).add(transferAmounts.get(transferId)));
        transferStates.put(transferId, CANCELLED);
        return CANCELLED;
    }
}
