package StateDP;

import MVC.donation.Donation.Status;

public class PickedUpState implements DonationState {
    @Override public Status deliver(DonationLifecycle ctx) { return Status.DELIVERED; }
    @Override public Status claim(DonationLifecycle ctx) {
        throw new IllegalStateException("Cannot claim a PICKED_UP donation");
    }
    @Override public Status pickUp(DonationLifecycle ctx) {
        throw new IllegalStateException("Donation is already PICKED_UP");
    }
    @Override public Status expire(DonationLifecycle ctx) {
        throw new IllegalStateException("Cannot expire a PICKED_UP donation");
    }
}