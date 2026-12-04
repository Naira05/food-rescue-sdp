package StateDP;

import MVC.donation.Donation.Status;

public interface DonationState {
    Status claim(DonationLifecycle ctx);
    Status pickUp(DonationLifecycle ctx);
    Status deliver(DonationLifecycle ctx);
    Status expire(DonationLifecycle ctx);
}
