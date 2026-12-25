package FactoryDP.Product;

import DecoratorDP.BasicDonationOperation;
import DecoratorDP.ReceiptDecorator;
import DecoratorDP.TaxDocumentDecorator;
import MVC.donation.Donation;
import MVC.donation.DonationModel;

import java.time.LocalDate;

public interface DonationProcessor {

    // expiry date stored for donations that never expire (cash, goods)
    LocalDate NO_EXPIRY = LocalDate.of(9999, 12, 31);

    Donation process();

    /** Saves the donation and produces its receipt and document (Decorator pattern). */
    default Donation save(DonationModel model, Donation donation) {
        return new TaxDocumentDecorator(new ReceiptDecorator(new BasicDonationOperation(model))).execute(donation);
    }
}
