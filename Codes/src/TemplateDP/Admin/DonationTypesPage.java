package TemplateDP.Admin;

import ProxyDP.AdminService;

import java.util.ArrayList;
import java.util.List;

public class DonationTypesPage extends AdminPage {
    private List<String> types;

    public DonationTypesPage(AdminService service) {
        super(service);
    }

    @Override
    protected void loadData() {
        types = new ArrayList<>(service.listDonationTypes());
    }

    @Override
    protected void renderContent() {
        //System.out.println("=== Donation Types ===");

        for (String type : types) {
            System.out.println(type);
        }
    }
}
