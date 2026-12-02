package mx.uv.sgps.utils;

import java.util.Properties;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import mx.uv.sgps.model.exception.DataAccessException;
import mx.uv.sgps.model.pojo.TokenPurpose;

public class EmailService {
    public void sendToken(String recipient, String token, TokenPurpose purpose)
            throws DataAccessException {
        String sender = System.getenv("SGPS_SMTP_USER");
        String password = System.getenv("SGPS_SMTP_PASSWORD");
        String host = System.getenv("SGPS_SMTP_HOST");
        if (sender == null || password == null || host == null) {
            throw new DataAccessException("Configura las variables SMTP de SGPS.", null);
        }
        sendMessage(recipient, token, purpose);
    }

    private Properties buildProperties() {
        Properties properties = new Properties();
        properties.setProperty("mail.smtp.host", System.getenv("SGPS_SMTP_HOST"));
        properties.setProperty("mail.smtp.port", "587");
        properties.setProperty("mail.smtp.auth", "true");
        properties.setProperty("mail.smtp.starttls.enable", "true");
        properties.setProperty("mail.smtp.starttls.required", "true");
        properties.setProperty("mail.smtp.ssl.checkserveridentity", "true");
        properties.setProperty("mail.smtp.connectiontimeout", "10000");
        properties.setProperty("mail.smtp.timeout", "10000");
        properties.setProperty("mail.smtp.writetimeout", "10000");
        return properties;
    }

    private void sendMessage(String recipient, String token, TokenPurpose purpose)
            throws DataAccessException {
        boolean activation = purpose == TokenPurpose.ACTIVATION;
        try {
            Session session = Session.getInstance(buildProperties());
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(System.getenv("SGPS_SMTP_USER")));
            message.setRecipient(Message.RecipientType.TO, new InternetAddress(recipient, true));
            message.setSubject(activation ? "SGPS - Activación de cuenta" : "SGPS - Recuperación de contraseña", "UTF-8");
            message.setText("Tu código es:\n\n" + token + "\n\nVigencia: "
                    + (activation ? "24 horas" : "1 hora") + ". No compartas este código.", "UTF-8");
            try (Transport transport = session.getTransport("smtp")) {
                transport.connect(System.getenv("SGPS_SMTP_HOST"),
                        System.getenv("SGPS_SMTP_USER"), System.getenv("SGPS_SMTP_PASSWORD"));
                transport.sendMessage(message, message.getAllRecipients());
            }
        } catch (MessagingException exception) {
            throw new DataAccessException("No se pudo enviar el correo. Intenta nuevamente.", exception);
        }
    }
}
