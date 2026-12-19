package TemplateDP.Report;

import MVC.donation.Donation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Supplier;

public class DonationReport extends ReportGenerator {
    private final Supplier<List<Donation>> source;
    private List<Donation> donations;

    public DonationReport(Supplier<List<Donation>> source) {
        super("Donation Report");
        this.source = Objects.requireNonNull(source);
    }

    @Override
    protected void fetchData() {
        // The source should read the donations from DonationModel.
        donations = new ArrayList<>(source.get());
    }

    @Override
    protected void buildBody() {
        appendLine("Total donations: " + donations.size());

        for (Donation donation : donations) {
            appendLine("ID: " + donation.getDonationID()
                    + ", type: " + donation.getType()
                    + ", quantity: " + donation.getQuantity()
                    + " " + donation.getUnit());
        }
    }

    @Override
    protected boolean includeCharts() {
        return true;
    }

    @Override
    protected void buildCharts() {
        Map<String, Integer> counts = new TreeMap<>();

        for (Donation donation : donations) {
            String type = String.valueOf(donation.getType());
            counts.put(type, counts.getOrDefault(type, 0) + 1);
        }

        appendLine("Donations by type (count):");
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            int count = entry.getValue();
            String bar = "#".repeat(Math.min(count, 40));
            appendLine(entry.getKey() + ": " + bar + " (" + count + ")");
        }
    }
}

