package TemplateDP.Admin;

import MVC.donation.Donation;
import ProxyDP.AdminService;

import java.util.ArrayList;
import java.util.List;

public class DonationRecordsPage extends AdminPage {
    private List<Donation> donations;

    public DonationRecordsPage(AdminService service) {
        super(service);
    }

    @Override
    protected void loadData() {
        donations = new ArrayList<>(service.listDonations());
    }

    @Override
    protected void renderContent() {
        //System.out.println("=== Donation Records ===");

        for (Donation donation : donations) {
            System.out.println("ID: " + donation.getDonationID()
                    + ", type: " + donation.getType()
                    + ", quantity: " + donation.getQuantity()
                    + " " + donation.getUnit());
        }
    }
}
