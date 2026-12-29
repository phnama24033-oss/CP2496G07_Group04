package com.antravel.document.service;

import jakarta.ejb.Stateless;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

@Stateless
public class SmtpMailSender {

    // [EMAIL-AUTO][LOAN] Sender SMTP chung cho các biểu mẫu email nghiệp vụ. Loan
    // Cấu hình lấy từ JVM property antravel.mail.* hoặc biến môi trường ANTRAVEL_MAIL_*.
    private static final Logger LOGGER =
            Logger.getLogger(SmtpMailSender.class.getName());

    // [EMAIL-AUTO][LOAN] Gửi text UTF-8; false để caller ghi log mà không ảnh hưởng transaction nghiệp vụ.
    public boolean send(String recipient, String subject, String body) {
        if (recipient == null || recipient.trim().isEmpty()
                || subject == null || body == null) {
            LOGGER.log(Level.WARNING,
                    "Khong gui email vi thieu nguoi nhan, tieu de hoac noi dung.");
            return false;
        }

        String mailUser = setting("antravel.mail.user", "ANTRAVEL_MAIL_USER");
        String mailPassword = setting("antravel.mail.password",
                "ANTRAVEL_MAIL_PASSWORD");
        if (mailUser == null || mailPassword == null) {
            LOGGER.log(Level.WARNING,
                    "Chua cau hinh ANTRAVEL_MAIL_USER/ANTRAVEL_MAIL_PASSWORD.");
            return false;
        }

        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host",
                setting("antravel.mail.host", "ANTRAVEL_MAIL_HOST",
                        "smtp.gmail.com"));
        props.put("mail.smtp.port",
                setting("antravel.mail.port", "ANTRAVEL_MAIL_PORT", "587"));
        props.put("mail.smtp.ssl.protocols", "TLSv1.2 TLSv1.3");
        props.put("mail.smtp.ssl.checkserveridentity", "true");
        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "10000");

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(mailUser, mailPassword);
            }
        });
        try {
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(mailUser,
                    "An Travel and Events"));
            message.setRecipient(Message.RecipientType.TO,
                    new InternetAddress(recipient.trim()));
            message.setSubject(subject, "UTF-8");
            message.setText(body, "UTF-8");
            Transport.send(message);
            return true;
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE,
                    "Khong gui duoc email toi " + recipient, e);
            return false;
        }
    }

    private String setting(String propertyName, String environmentName) {
        return setting(propertyName, environmentName, null);
    }

    private String setting(String propertyName, String environmentName,
            String defaultValue) {
        String value = System.getProperty(propertyName);
        if (value == null || value.trim().isEmpty()) {
            value = System.getenv(environmentName);
        }
        if (value == null || value.trim().isEmpty()) {
            value = defaultValue;
        }
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }
}
