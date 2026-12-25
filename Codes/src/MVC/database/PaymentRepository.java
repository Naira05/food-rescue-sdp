package MVC.database;

import AdapterDP.Payment;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class PaymentRepository {

    /** Inserts the payment, or updates it when it is already saved (for example after a refund). */
    public void save(Payment p) {
        String sql = "INSERT OR REPLACE INTO payments(id, donation_id, donor_id, amount, method, status, "
                + "transaction_ref, paid_at) VALUES (?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = Database.get().prepareStatement(sql)) {
            ps.setInt(1, p.getPaymentId());
            ps.setInt(2, p.getDonationId());
            ps.setInt(3, p.getDonorId());
            ps.setDouble(4, p.getAmount());
            ps.setString(5, p.getMethod());
            ps.setString(6, p.getStatus());
            ps.setString(7, p.getTransactionRef());
            ps.setString(8, p.getPaidAt().toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not save payment", e);
        }
    }

    public List<Payment> findAll() {
        try (PreparedStatement ps = Database.get().prepareStatement("SELECT * FROM payments ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            List<Payment> result = new ArrayList<>();
            while (rs.next()) {
                result.add(new Payment(rs.getInt("id"), rs.getInt("donation_id"), rs.getInt("donor_id"),
                        rs.getDouble("amount"), rs.getString("method"), rs.getString("status"),
                        rs.getString("transaction_ref"), LocalDateTime.parse(rs.getString("paid_at"))));
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Could not read payments", e);
        }
    }
}
