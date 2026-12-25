package CoreModule;

import MVC.database.DistributionRepository;
import MVC.user.Beneficiary;

import java.util.List;

public class BeneficiaryManager implements CoreModule {

    private final DistributionRepository distributions;
    private boolean enabled;

    public BeneficiaryManager(DistributionRepository distributions) {
        this.distributions = distributions;
    }

    @Override
    public String getName() {
        return "Beneficiaries";
    }

    @Override
    public void start() {
        enabled = true;
    }

    @Override
    public void stop() {
        enabled = false;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    public ResourceDistribution recordDistribution(ResourceDistribution d) {
        requireEnabled();
        if (d == null) {
            throw new IllegalArgumentException("Distribution is required");
        }
        return distributions.insert(d);
    }

    public double getHandedOut(int donationId) {
        requireEnabled();
        return distributions.totalForDonation(donationId);
    }

    /** What the beneficiary says they need, and what they have asked for. */
    public String trackNeeds(Beneficiary b) {
        requireEnabled();
        StringBuilder sb = new StringBuilder();
        sb.append(b.getName()).append(" needs: ")
          .append(b.getNeeds() == null || b.getNeeds().isBlank() ? "-" : b.getNeeds()).append('\n');
        List<Beneficiary.FoodRequest> requests = b.getRequests();
        sb.append("Open requests: ").append(requests.size());
        for (Beneficiary.FoodRequest r : requests) {
            sb.append("\n - ").append(r.item()).append(" x").append(r.quantity())
              .append(" (asked ").append(r.requestedOn()).append(')');
        }
        return sb.toString();
    }

    public String evaluateImpact(Beneficiary b) {
        requireEnabled();
        List<ResourceDistribution> received = distributions.findByBeneficiary(b.getUserID());
        double total = received.stream().mapToDouble(ResourceDistribution::getQuantity).sum();
        long donations = received.stream().mapToInt(ResourceDistribution::getDonationId).distinct().count();
        return b.getName() + " received " + received.size() + " distribution(s), total quantity " + total
                + ", from " + donations + " donation(s).";
    }

    public List<ResourceDistribution> getDistributions(Beneficiary b) {
        requireEnabled();
        return distributions.findByBeneficiary(b.getUserID());
    }

    private void requireEnabled() {
        if (!enabled) {
            throw new IllegalStateException(getName() + " module is disabled");
        }
    }
}
