package mx.uv.sgps.utils;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Properties;

import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

import mx.uv.sgps.model.pojo.TokenPurpose;

public class EmailService {
    
    private static final int END_OF_FILE = -1;
    private static final String TEMPLATE_PATH = 
            "/mx/uv/sgps/resources/templates/account-token.html";
    private static final String SMTP_PORT = "587";
    private static final String SMTP_TIMEOUT = "10000";
    private static final int BUFFER_SIZE = 4096;

    public void sendToken(String recipient, String token, TokenPurpose purpose)
            throws MessagingException, IOException {
        Objects.requireNonNull(recipient);
        Objects.requireNonNull(token);
        Objects.requireNonNull(purpose);
        
        validateConfiguration();
        
        sendMessage(recipient, token, purpose);
    }

    public void sendNotice(String recipient, String subject, String content)
            throws MessagingException {
        Objects.requireNonNull(recipient);
        Objects.requireNonNull(subject);
        Objects.requireNonNull(content);

        validateConfiguration();

        Session session = Session.getInstance(buildProperties());
        MimeMessage message = new MimeMessage(session);

        message.setFrom(new InternetAddress(System.getenv("SGPS_SMTP_USER")));
        message.setRecipient(Message.RecipientType.TO, new InternetAddress(recipient, true));
        message.setSubject("SGPS - " + subject, "UTF-8");
        message.setText(content, "UTF-8");

        try (Transport transport = session.getTransport("smtp")) {
            transport.connect(System.getenv("SGPS_SMTP_HOST"), System.getenv("SGPS_SMTP_USER"),
                    System.getenv("SGPS_SMTP_PASSWORD"));
            transport.sendMessage(message, message.getAllRecipients());
        }
    }

    private void validateConfiguration() throws MessagingException {
        String[] variables = {"SGPS_SMTP_HOST", "SGPS_SMTP_USER", "SGPS_SMTP_PASSWORD"};
        
        for (int i = 0; i < variables.length; i++) {
            String variable = variables[i];
            String value = System.getenv(variable);
            
            if (value == null || value.trim().isEmpty()) {
                throw new MessagingException("Configura las variables SMTP de SGPS.");
            }
        }
    }

    private Properties buildProperties() {
        Properties properties = new Properties();
        properties.setProperty("mail.smtp.host", System.getenv("SGPS_SMTP_HOST"));
        properties.setProperty("mail.smtp.port", SMTP_PORT);
        properties.setProperty("mail.smtp.auth", "true");
        properties.setProperty("mail.smtp.starttls.enable", "true");
        properties.setProperty("mail.smtp.starttls.required", "true");
        properties.setProperty("mail.smtp.ssl.checkserveridentity", "true");
        properties.setProperty("mail.smtp.connectiontimeout", SMTP_TIMEOUT);
        properties.setProperty("mail.smtp.timeout", SMTP_TIMEOUT);
        properties.setProperty("mail.smtp.writetimeout", SMTP_TIMEOUT);
        return properties;
    }

    private void sendMessage(String recipient, String token, TokenPurpose purpose)
            throws MessagingException, IOException {
        
        Session session = Session.getInstance(buildProperties());
        
        MimeMessage message = new MimeMessage(session);
        
        message.setFrom(new InternetAddress(System.getenv("SGPS_SMTP_USER")));
        message.setRecipient(Message.RecipientType.TO, new InternetAddress(recipient, true));
        message.setSubject("SGPS - " + getTitle(purpose), "UTF-8");
        message.setContent(buildHtmlContent(token, purpose), "text/html; charset=UTF-8");

        try (Transport transport = session.getTransport("smtp")) {
            transport.connect(System.getenv("SGPS_SMTP_HOST"), System.getenv("SGPS_SMTP_USER"),
                    System.getenv("SGPS_SMTP_PASSWORD"));
            transport.sendMessage(message, message.getAllRecipients());
        }
    }

    private String loadTemplate() throws IOException {
        InputStream stream = EmailService.class.getResourceAsStream(TEMPLATE_PATH);
        if (stream == null) {
            throw new IOException("No se encontró la plantilla de correo de SGPS.");
        }

        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            StringBuilder content = new StringBuilder();
            char[] buffer = new char[BUFFER_SIZE];
            int charactersRead;
            while ((charactersRead = reader.read(buffer)) != END_OF_FILE) {
                content.append(buffer, 0, charactersRead);
            }
            return content.toString();
        }
    }
    
    private String getTitle(TokenPurpose purpose) {
        if (purpose == TokenPurpose.ACTIVATION) {
            return "Activa tu cuenta en SGPS";
        }

        return "Recuperación de contraseña";
    }
    
    private String buildHtmlContent(String token, TokenPurpose purpose)
        throws IOException {

        boolean activation = purpose == TokenPurpose.ACTIVATION;

        String greeting = activation
                ? "¡Bienvenido(a) a SGPS!"
                : "Estimado(a) usuario(a),";

        String description = activation
                ? "Tu cuenta ha sido registrada en el sistema de gestión de prácticas "
                        + "profesionales y servicio social de la Unidad Médica de Enseñanza."
                : "Se ha recibido una solicitud para restablecer tu contraseña en SGPS.";

        String instructions = activation
                ? "Desde la pantalla de inicio de sesión, selecciona Activar cuenta. "
                        + "Ingresa tu correo institucional, el token de activación y "
                        + "establece tu contraseña."
                : "Desde la pantalla de inicio de sesión, selecciona ¿Olvidaste tu contraseña? "
                        + "Ingresa tu correo institucional, el token de recuperación y "
                        + "establece tu nueva contraseña.";

        String tokenLabel = activation
                ? "TOKEN DE ACTIVACIÓN"
                : "TOKEN DE RECUPERACIÓN";

        String expiration = activation ? "24 horas" : "1 hora";

        String securityNotice = activation
                ? "Si no reconoces este mensaje, no utilices el token."
                : "Si no solicitaste este cambio, ignora el correo y no utilices el token.";

        String escapedToken = token.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");

        return loadTemplate()
                .replace("{{TITLE}}", getTitle(purpose))
                .replace("{{GREETING}}", greeting)
                .replace("{{DESCRIPTION}}", description)
                .replace("{{INSTRUCTIONS}}", instructions)
                .replace("{{TOKEN_LABEL}}", tokenLabel)
                .replace("{{EXPIRATION}}", expiration)
                .replace("{{SECURITY_NOTICE}}", securityNotice)
                .replace("{{TOKEN}}", escapedToken);
    }
}