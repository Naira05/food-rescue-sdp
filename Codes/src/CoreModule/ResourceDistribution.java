package CoreModule;

import java.time.LocalDate;

public class ResourceDistribution {

    private int distributionId;
    private final int beneficiaryId;
    private final int donationId;
    private final double quantity;
    private final LocalDate date;

    public ResourceDistribution(int distributionId, int beneficiaryId, int donationId,
                                double quantity, LocalDate date) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be more than 0");
        }
        this.distributionId = distributionId;
        this.beneficiaryId = beneficiaryId;
        this.donationId = donationId;
        this.quantity = quantity;
        this.date = date == null ? LocalDate.now() : date;
    }

    /** A new distribution that is not saved yet (id 0). */
    public ResourceDistribution(int beneficiaryId, int donationId, double quantity, LocalDate date) {
        this(0, beneficiaryId, donationId, quantity, date);
    }

    public int getDistributionId() {
        return distributionId;
    }

    public void setDistributionId(int distributionId) {
        this.distributionId = distributionId;
    }

    public int getBeneficiaryId() {
        return beneficiaryId;
    }

    public int getDonationId() {
        return donationId;
    }

    public double getQuantity() {
        return quantity;
    }

    public LocalDate getDate() {
        return date;
    }

    @Override
    public String toString() {
        return "#" + distributionId + " donation " + donationId + " -> beneficiary " + beneficiaryId
                + ", quantity " + quantity + " on " + date;
    }
}
