package TemplateDP.Report;

import CoreModule.ResourceDistribution;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

public class BeneficiaryImpactReport extends ReportGenerator {
    private final Supplier<List<ResourceDistribution>> source;
    private List<ResourceDistribution> distributions;

    public BeneficiaryImpactReport(Supplier<List<ResourceDistribution>> source) {
        super("Beneficiary Impact Report");
        this.source = Objects.requireNonNull(source);
    }

    @Override
    protected void fetchData() {
        distributions = new ArrayList<>(source.get());
    }

    @Override
    protected void buildBody() {
        Set<Integer> beneficiaries = new HashSet<>();

        for (ResourceDistribution distribution : distributions) {
            beneficiaries.add(distribution.getBeneficiaryId());
            appendLine("Beneficiary ID: " + distribution.getBeneficiaryId()
                    + ", donation ID: " + distribution.getDonationId()
                    + ", quantity: " + distribution.getQuantity()
                    + ", date: " + distribution.getDate());
        }

        appendLine("Beneficiaries served: " + beneficiaries.size());
        appendLine("Distribution records: " + distributions.size());
    }
}
