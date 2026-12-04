package StateDP;

import MVC.donation.Donation.Status;

public class ClaimedState implements DonationState {
    @Override public Status pickUp(DonationLifecycle ctx) { return Status.PICKED_UP; }
    @Override public Status expire(DonationLifecycle ctx) { return Status.EXPIRED; }
    @Override public Status claim(DonationLifecycle ctx) {
        throw new IllegalStateException("Donation is already CLAIMED");
    }
    @Override public Status deliver(DonationLifecycle ctx) {
        throw new IllegalStateException("Cannot deliver a CLAIMED donation (pick it up first)");
    }
}