package StateDP;

import MVC.donation.Donation;
import MVC.donation.Donation.Status;
import MVC.donation.DonationModel;

public class DonationLifecycle {
    private DonationState state;
    private final Donation donation;
    private final DonationModel model;

    public DonationLifecycle(Donation donation, DonationModel model) {
        this.donation = donation;
        this.model = model;
        this.state = stateFor(donation.getSt());
    }

    private static DonationState stateFor(Status s) {
        if (s == Status.AVAILABLE) return new AvailableState();
        if (s == Status.CLAIMED)   return new ClaimedState();
        if (s == Status.PICKED_UP) return new PickedUpState();
        if (s == Status.DELIVERED) return new DeliveredState();
        if (s == Status.EXPIRED)   return new ExpiredState();
        throw new IllegalArgumentException("Unknown status: " + s);
    }

    public void setState(DonationState state) { this.state = state; }
    public Donation getDonation() { return donation; }

    public void claim()    { apply(state.claim(this)); }
    public void pickUp()   { apply(state.pickUp(this)); }
    public void deliver()  { apply(state.deliver(this)); }
    public void expire()   { apply(state.expire(this)); }

    private void apply(Status newStatus) {
        Status old = donation.getSt();
        donation.setSt(newStatus);
        try {
            model.updateDonation(donation);
        } catch (RuntimeException e) {
            donation.setSt(old);
            throw e;
        }
        setState(stateFor(newStatus));
    }
}