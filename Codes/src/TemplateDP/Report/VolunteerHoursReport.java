package TemplateDP.Report;

import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Supplier;

public class VolunteerHoursReport extends ReportGenerator {
    private final Supplier<Map<Integer, Double>> source;
    private Map<Integer, Double> loggedHours;

    // Map key: volunteer ID; value: actual logged hours.
    public VolunteerHoursReport(Supplier<Map<Integer, Double>> source) {
        super("Volunteer Hours Report");
        this.source = Objects.requireNonNull(source);
    }

    @Override
    protected void fetchData() {
        loggedHours = new TreeMap<>(source.get());
    }

    @Override
    protected void buildBody() {
        double total = 0;
        for (Map.Entry<Integer, Double> entry : loggedHours.entrySet()) {
            appendLine("Volunteer ID: " + entry.getKey()
                    + ", logged hours: " + entry.getValue());
            total += entry.getValue();
        }

        appendLine("Total volunteer hours: " + total);
    }
}
