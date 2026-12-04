package StateDP;

import MVC.donation.Donation.Status;

public class AvailableState implements DonationState {
    @Override
    public Status claim(DonationLifecycle ctx)   { return Status.CLAIMED; }

    @Override
    public Status expire(DonationLifecycle ctx)  { return Status.EXPIRED; }

    @Override
    public Status pickUp(DonationLifecycle ctx)  {
        throw new IllegalStateException("Cannot pick up an AVAILABLE donation (claim it first)");
    }

    @Override
    public Status deliver(DonationLifecycle ctx) {
        throw new IllegalStateException("Cannot deliver an AVAILABLE donation");
    }
}