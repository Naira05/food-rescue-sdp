package AdapterDP;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

// Adapter pattern: Adaptee
public class BankCardAPI {

    private static final long MAX_CHARGE_CENTS = 5_000_000;

    private final Set<String> capturedTransactions = new HashSet<>();

    public String authorizeAndCapture(String cardNumber, long amountInCents) {
        String digits = cardNumber == null ? "" : cardNumber.replaceAll("[\\s-]", "");
        if (!digits.matches("\\d{16}") || !passesLuhnCheck(digits)) {
            throw new IllegalStateException("DECLINED: invalid card number");
        }
        if (amountInCents <= 0) {
            throw new IllegalStateException("DECLINED: amount must be positive");
        }
        if (amountInCents > MAX_CHARGE_CENTS) {
            throw new IllegalStateException("DECLINED: amount exceeds card limit");
        }
        String txId = "BANK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        capturedTransactions.add(txId);
        return txId;
    }

    public boolean reverseTransaction(String txId) {
        return capturedTransactions.remove(txId);
    }

    private static boolean passesLuhnCheck(String digits) {
        int sum = 0;
        boolean doubleIt = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int d = digits.charAt(i) - '0';
            if (doubleIt) {
                d *= 2;
                if (d > 9) d -= 9;
            }
            sum += d;
            doubleIt = !doubleIt;
        }
        return sum % 10 == 0;
    }
}
