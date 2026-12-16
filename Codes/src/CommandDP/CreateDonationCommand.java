package CommandDP;

import MVC.donation.Donation;
import MVC.donation.DonationModel;


//Saves a new donation; undo removes it
public class CreateDonationCommand implements DonationCommand {
    private final DonationModel receiver;
    private Donation donation;

    public CreateDonationCommand(DonationModel receiver, Donation donation) {
        this.receiver = receiver;
        this.donation = donation;
    }

    @Override
    public void execute() {
        donation = receiver.saveDonation(donation); // keeps the generated ID
    }

    @Override
    public void undo() {
        if (!receiver.removeDonation(donation.getDonationID())) {
            throw new IllegalStateException("Could not remove donation " + donation.getDonationID());
        }
    }
}