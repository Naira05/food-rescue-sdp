package MVC.database;

import CoreModule.ResourceDistribution;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class DistributionRepository {

    public ResourceDistribution insert(ResourceDistribution d) {
        String sql = "INSERT INTO distributions(beneficiary_id, donation_id, quantity, date) VALUES (?,?,?,?)";
        try (PreparedStatement ps = Database.get().prepareStatement(sql)) {
            ps.setInt(1, d.getBeneficiaryId());
            ps.setInt(2, d.getDonationId());
            ps.setDouble(3, d.getQuantity());
            ps.setString(4, d.getDate().toString());
            ps.executeUpdate();
            d.setDistributionId(Database.lastInsertId());
            return d;
        } catch (SQLException ex) {
            throw new DataAccessException("Could not save distribution", ex);
        }
    }

    /** How much of a donation was already handed out. */
    public double totalForDonation(int donationId) {
        String sql = "SELECT COALESCE(SUM(quantity), 0) FROM distributions WHERE donation_id = ?";
        try (PreparedStatement ps = Database.get().prepareStatement(sql)) {
            ps.setInt(1, donationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : 0;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not read distributions", ex);
        }
    }

    public List<ResourceDistribution> findByBeneficiary(int beneficiaryId) {
        String sql = "SELECT * FROM distributions WHERE beneficiary_id = ? ORDER BY date, id";
        try (PreparedStatement ps = Database.get().prepareStatement(sql)) {
            ps.setInt(1, beneficiaryId);
            try (ResultSet rs = ps.executeQuery()) {
                List<ResourceDistribution> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(new ResourceDistribution(rs.getInt("id"), rs.getInt("beneficiary_id"),
                            rs.getInt("donation_id"), rs.getDouble("quantity"),
                            LocalDate.parse(rs.getString("date"))));
                }
                return result;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Could not read distributions", ex);
        }
    }
}
