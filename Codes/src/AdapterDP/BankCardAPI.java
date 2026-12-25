package AdapterDP;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

// Adapter pattern: Adaptee
public class BankCardAPI {

    private static final long MAX_CHARGE_CENTS = 5_000_000;

    // references already given back; the provider accepts each one only once
    private final Set<String> reversed = new HashSet<>();

    public String authorizeAndCapture(String cardNumber, long amountInCents) {
        if (cardNumber == null || !cardNumber.replaceAll("[\\s-]", "").matches("\\d{16}")) {
            throw new IllegalStateException("Invalid card number");
        }
        if (amountInCents <= 0 || amountInCents > MAX_CHARGE_CENTS) {
            throw new IllegalStateException("Invalid amount");
        }
        String txId = "BANK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return txId;
    }

    public boolean reverseTransaction(String txId) {
        return (txId != null && txId.startsWith("BANK-") && reversed.add(txId));
    }
}
