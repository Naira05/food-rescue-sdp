package AdapterDP;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

// Adapter pattern: Adaptee
public class EWalletAPI {

    private final Set<String> transfers = new HashSet<>();

    public String requestTransfer(String phoneNumber, BigDecimal amount) {
        if (phoneNumber == null || !phoneNumber.matches("01[0125]\\d{8}") || amount.signum() <= 0) {
            return "REJECTED";
        }
        String id = "WAL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        transfers.add(id);
        return id;
    }

    public String cancelTransfer(String transferId) {
        return transfers.remove(transferId) ? "CANCELLED" : "REJECTED";
    }
}
