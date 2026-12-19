package TemplateDP.Admin;

import ProxyDP.AdminService;

import java.util.Objects;

public abstract class AdminPage {
    protected final AdminService service;

    protected AdminPage(AdminService service) {
        this.service = Objects.requireNonNull(service);
    }

    // Template Method: always authorize before fetching or displaying data.
    public final void render() {
        service.ensureAccess();
        loadData();
        renderContent();
    }

    protected abstract void loadData();
    protected abstract void renderContent();
}

