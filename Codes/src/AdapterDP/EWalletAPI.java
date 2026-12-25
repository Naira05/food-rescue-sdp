package AdapterDP;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

// Adapter pattern: Adaptee
public class EWalletAPI {

    // references already given back; the provider accepts each one only once
    private final Set<String> reversed = new HashSet<>();

    public String requestTransfer(String phoneNumber, BigDecimal amount) {
        if (phoneNumber == null || !phoneNumber.matches("01[0125]\\d{8}") || amount.signum() <= 0) {
            return "REJECTED";
        }
        String id = "WAL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return id;
    }

    public String cancelTransfer(String transferId) {
        return (transferId != null && transferId.startsWith("WAL-") && reversed.add(transferId)) ? "CANCELLED" : "REJECTED";
    }
}
