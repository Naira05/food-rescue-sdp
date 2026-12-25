package StrategyDP;

/** Sends one real email to check mail.properties:  java -cp "out:lib/*" StrategyDP.EmailDemo someone@example.com */
public class EmailDemo {
    public static void main(String[] args) {
        if (args.length != 1) {
            System.out.println("Usage: EmailDemo <recipient email>");
            return;
        }
        SendResult result = new EmailStrategy().sendMessage(args[0], "Test message from Food Rescue. Email sending works.");
        System.out.println((result.isSuccess() ? "OK: " : "FAILED: ") + result.getDetails());
    }
}
