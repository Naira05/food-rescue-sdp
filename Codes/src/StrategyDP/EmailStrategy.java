package StrategyDP;

import jakarta.mail.*;
import jakarta.mail.internet.*;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

public class EmailStrategy implements CommunicationStrategy {

    // The account is read from mail.properties (never committed) or from environment variables.
    private static final Properties CONFIG = loadConfig();
    private static final String SENDER = setting("mail.sender", "MAIL_SENDER");
    private static final String APP_PASSWORD = setting("mail.password", "MAIL_PASSWORD").replace(" ", "");

    private static Properties loadConfig() {
        Properties p = new Properties();
        // the program may be started from the root folder or from Codes/
        for (String file : List.of("mail.properties", "../mail.properties")) {
            Path path = Path.of(file);
            if (!Files.isRegularFile(path)) continue;
            try (Reader in = Files.newBufferedReader(path)) {
                p.load(in);
                break;
            } catch (IOException e) {
                System.err.println("[Email] Could not read " + path + ": " + e.getMessage());
            }
        }
        return p;
    }

    private static String setting(String key, String env) {
        String value = System.getenv(env);
        return (value == null || value.isBlank() ? CONFIG.getProperty(key, "") : value).trim();
    }

    @Override
    public SendResult sendMessage(String recipient, String message) {
        if (SENDER.isEmpty() || APP_PASSWORD.isEmpty()) {
            return new SendResult(false, "Email is not set up: copy mail.properties.example to mail.properties and fill it in");
        }
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", "smtp.gmail.com");
        props.put("mail.smtp.port", "587");
        // without these, an offline machine would make every donation action wait for the network
        props.put("mail.smtp.connectiontimeout", "5000");
        props.put("mail.smtp.timeout", "5000");
        props.put("mail.smtp.writetimeout", "5000");

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(SENDER, APP_PASSWORD);
            }
        });

        try {
            MimeMessage mail = new MimeMessage(session);
            mail.setFrom(new InternetAddress(SENDER));
            mail.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipient));
            mail.setSubject("Food Rescue Notification");
            mail.setText(message);
            Transport.send(mail);
            return new SendResult(true, "Email sent to " + recipient);
        } catch (MessagingException e) {
            return new SendResult(false, "Failed to send email: " + e.getMessage());
        }
    }
}