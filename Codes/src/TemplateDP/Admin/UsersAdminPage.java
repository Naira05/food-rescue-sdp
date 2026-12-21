package TemplateDP.Admin;

import MVC.user.User;
import ProxyDP.AdminService;

import java.util.ArrayList;
import java.util.List;

public class UsersAdminPage extends AdminPage {
    private List<User> users;

    public UsersAdminPage(AdminService service) {
        super(service);
    }

    @Override
    protected void loadData() {
        users = new ArrayList<>(service.listUsers());
    }

    @Override
    protected void renderContent() {
        //System.out.println("=== Users ===");

        for (User user : users) {
            System.out.println("ID: " + user.getUserID()
                    + ", name: " + user.getName()
                    + ", role: " + user.getRole());
        }
    }
}
