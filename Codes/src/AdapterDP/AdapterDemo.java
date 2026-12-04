package AdapterDP;

import MVC.donation.Donation;

import java.time.LocalDate;

public class AdapterDemo {

    public static void main(String[] args) {
        Donation cash = new Donation(1, 1, "CASH", 500, "EGP", null, LocalDate.now(),
                Donation.Status.AVAILABLE, "Cash donation for charity");

        PaymentService service = new PaymentService(new CardPaymentAdapter(new BankCardAPI()));

        System.out.println("--- Paying by bank card ---");
        Payment byCard = service.pay(cash, 500, "4111 1111 1111 1111");
        System.out.println(byCard);
        System.out.println(service.pay(cash, 500, "1234 5678 9012 3456"));

        System.out.println("--- Same service, switched to an e-wallet ---");
        service.setGateway(new EWalletPaymentAdapter(new EWalletAPI()));
        Payment byWallet = service.pay(cash, 500, "01012345678");
        System.out.println(byWallet);
        System.out.println(service.pay(cash, 20000, "01012345678"));
        System.out.println(service.pay(cash, 100, "12345"));

        System.out.println("--- Refunds go back through the provider that took the payment ---");
        System.out.println("Refund card payment:   " + service.refund(byCard.getPaymentId()));
        System.out.println("Refund wallet payment: " + service.refund(byWallet.getPaymentId()));
        System.out.println("Refund it again:       " + service.refund(byWallet.getPaymentId()));

        System.out.println("--- Payment history for donor 1 ---");
        service.getPaymentHistory(1).forEach(System.out::println);
    }
}
