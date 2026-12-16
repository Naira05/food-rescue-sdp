package CommandDP;

import MVC.donation.Donation;
import MVC.donation.DonationModel;

// Removes a donation; undo saves it again
public class DeleteDonationCommand implements DonationCommand {
    private final DonationModel receiver;
    private Donation donation;

    public DeleteDonationCommand(DonationModel receiver, Donation donation) {
        this.receiver = receiver;
        this.donation = donation;
    }

    @Override
    public void execute() {
        if (!receiver.removeDonation(donation.getDonationID())) {
            throw new IllegalStateException("Could not remove donation " + donation.getDonationID());
        }
    }

    @Override
    public void undo() {
        donation = receiver.saveDonation(donation);
    }
}