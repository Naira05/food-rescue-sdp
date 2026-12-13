package MVC.controller;

import MVC.donation.Donation;
import MVC.user.Admin;
import MVC.user.User;
import ProxyDP.AdminProtectionProxy;
import ProxyDP.AdminService;
import ProxyDP.ImpactReport;
import ProxyDP.RealAdminService;

import java.util.List;

public class AdminPanel {
    private final Admin admin;
    private final DonationController donations;
    private final AdminProtectionProxy proxy;

    public AdminPanel(Admin admin, DonationController donations, UserController users) {
        this.admin = admin;
        this.donations = donations;
        this.proxy = new AdminProtectionProxy(new RealAdminService(donations, users), admin);
    }

    public Admin getAdmin() {
        return admin;
    }

    public AdminService getAdminService() {
        return proxy;
    }

    public List<String> getAccessLog() {
        return proxy.getAccessLog();
    }

    public void ensureLoggedIn() {
        proxy.ensureAccess();
    }

    //this is to manage all users like get the list or remove one
    public List<User> manageUsers() {
        return proxy.listUsers();
    }

    public boolean removeUser(int userId) {
        return proxy.removeUser(userId);
    }

    public List<String> manageDonationTypes() {
        return proxy.listDonationTypes();
    }

    public boolean addDonationType(String name) {
        return proxy.addDonationType(name);
    }

    public boolean renameDonationType(String oldName, String newName) {
        return proxy.renameDonationType(oldName, newName);
    }

    public boolean removeDonationType(String name) {
        return proxy.removeDonationType(name);
    }

    public List<Donation> manageDonationRecords() {
        return proxy.listDonations();
    }

    public void showDonationRecords() {
        donations.showDonations(proxy.listDonations());
    }

    public boolean deleteDonationRecord(int donationId) {
        return proxy.deleteDonation(donationId);
    }

    public Donation setDonationStatus(int donationId, Donation.Status status) {
        return proxy.updateDonationStatus(donationId, status);
    }

    public ImpactReport getImpactReport() {
        return proxy.getImpactReport();
    }

    public String generateReports() {
        return proxy.generateReportText();
    }
}
