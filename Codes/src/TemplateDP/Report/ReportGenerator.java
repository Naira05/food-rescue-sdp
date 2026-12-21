package TemplateDP.Report;

import java.util.Objects;

public abstract class ReportGenerator {
    private final String title;
    private final StringBuilder report = new StringBuilder();

    protected ReportGenerator(String title) {
        this.title = Objects.requireNonNull(title);
    }

    // Template Method: fixes the order of report generation.
    public final void generateReport() {
        report.setLength(0);
        fetchData();
       // buildHeader();
        buildBody();

        if (includeCharts()) {
            buildCharts();
        }

        export();
    }

    protected abstract void fetchData();
    protected abstract void buildBody();

    // protected void buildHeader() {
    //     appendLine("=== " + title + " ===");
    // }

    // Hook: subclasses can enable charts.
    protected boolean includeCharts() {
        return false;
    }

    // Optional step: subclasses can provide their own charts.
    protected void buildCharts() {
    }

    protected final void appendLine(String line) {
        report.append(line).append(System.lineSeparator());
    }

    protected void export() {
        // Console export; replace with a file exporter if required.
        System.out.print(report);
    }
}
