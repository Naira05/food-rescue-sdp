package StateDP;

import MVC.donation.Donation.Status;

public class DeliveredState implements DonationState {
    private static IllegalStateException final_(String action) {
        return new IllegalStateException("Cannot " + action + " a DELIVERED donation (final state)");
    }
    @Override public Status claim(DonationLifecycle ctx)   { throw final_("claim"); }
    @Override public Status pickUp(DonationLifecycle ctx)  { throw final_("pick up"); }
    @Override public Status deliver(DonationLifecycle ctx) { throw final_("deliver"); }
    @Override public Status expire(DonationLifecycle ctx)  { throw final_("expire"); }
}