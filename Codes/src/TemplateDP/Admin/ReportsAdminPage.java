package TemplateDP.Admin;

import ProxyDP.AdminService;
import ProxyDP.ImpactReport;
import TemplateDP.Report.ReportGenerator;

import java.util.Objects;

public class ReportsAdminPage extends AdminPage {
    private final ReportGenerator reportGenerator;
    private ImpactReport impactReport;

    public ReportsAdminPage(AdminService service,
                            ReportGenerator reportGenerator) {
        super(service);
        this.reportGenerator = Objects.requireNonNull(reportGenerator);
    }

    @Override
    protected void loadData() {
        impactReport = service.getImpactReport();
    }

    @Override
    protected void renderContent() {
        //System.out.println("=== Reports ===");
        //System.out.println(impactReport.getSummary());

        // Use any concrete ReportGenerator supplied by the caller.
        reportGenerator.generateReport();
    }
}
