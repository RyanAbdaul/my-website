package com.ryan.personal_website_backend.shared;

import jakarta.mail.MessagingException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** Sends emails from the site's address. Works only when a mail server and a sender address are configured. */
@Component
public class SiteMailer {

    private final ObjectProvider<JavaMailSender> sender;
    private final String host;
    private final String from;

    SiteMailer(ObjectProvider<JavaMailSender> sender, @Value("${spring.mail.host:}") String host, @Value("${app.mail.from:}") String from) {
        this.sender = sender;
        this.host = host;
        this.from = from;
    }

    public boolean configured() {
        return StringUtils.hasText(host) && StringUtils.hasText(from) && sender.getIfAvailable() != null;
    }

    public void send(String to, String subject, String text) throws MailException {
        try {
            var message = sender.getObject().createMimeMessage();
            var mail = new MimeMessageHelper(message, "UTF-8");
            mail.setFrom(from);
            mail.setTo(to);
            mail.setSubject(subject);
            mail.setText(text);
            sender.getObject().send(message);
        } catch (MessagingException invalid) {
            throw new MailSendException("Could not write the email", invalid);
        }
    }
}
