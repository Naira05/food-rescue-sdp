package CommandDP;

import MVC.donation.Donation;
import MVC.donation.DonationModel;

// Changes a donation's status; undo restores the previous one
public class UpdateStatusCommand implements DonationCommand {
    private final DonationModel receiver;
    private final Donation donation;
    private Donation.Status oldStatus;
    private final Donation.Status newStatus;

    public UpdateStatusCommand(DonationModel receiver, Donation donation, Donation.Status newStatus) {
        this.receiver = receiver;
        this.donation = donation;
        this.newStatus = newStatus;
    }

    @Override
    public void execute() {
        oldStatus = donation.getSt();
        donation.setSt(newStatus);
        receiver.updateDonation(donation);
    }

    @Override
    public void undo() {
        donation.setSt(oldStatus);
        receiver.updateDonation(donation);
    }
}