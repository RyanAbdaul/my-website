package com.ryan.personal_website_backend.identity.internal;

import jakarta.mail.MessagingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.util.StringUtils;

/** Sends the reset link. Works only when a mail server and a sender address are configured. */
@Component
class PasswordResetMailer {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetMailer.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String host;
    private final String from;
    private final String siteUrl;

    PasswordResetMailer(ObjectProvider<JavaMailSender> mailSender, @Value("${spring.mail.host:}") String host,
                        @Value("${app.mail.from:}") String from, @Value("${app.public-site-url}") String siteUrl) {
        this.mailSender = mailSender;
        this.host = host;
        this.from = from;
        this.siteUrl = siteUrl.replaceAll("/+$", "");
    }

    boolean configured() {
        return StringUtils.hasText(host) && StringUtils.hasText(from) && mailSender.getIfAvailable() != null;
    }

    /** In the background, so a slow mail server can't show who has an account by answering later. */
    @Async
    @TransactionalEventListener
    void send(PasswordResetRequested event) {
        try {
            // After '#', so the secret never reaches server logs or other sites.
            String link = siteUrl + "/auth?mode=reset#token=" + event.token();
            Text text = event.arabic() ? Text.ARABIC : Text.ENGLISH;
            var message = mailSender.getObject().createMimeMessage();
            var mail = new MimeMessageHelper(message, true, "UTF-8");
            mail.setFrom(from);
            mail.setTo(event.email());
            mail.setSubject(text.subject);
            mail.setText(text.plain(link), text.html(link));
            mailSender.getObject().send(message);
        } catch (MailException | MessagingException exception) {
            log.error("Could not send a password reset email", exception);
        }
    }

    private enum Text {
        ENGLISH("ltr", "Reset your BashMobarmeg Academy password", "Choose a new password",
                "Someone asked to reset the password of your account. Use this link to choose a new one:",
                "The link works once, for %d minutes. If you didn't ask for it, ignore this email and nothing changes."),
        ARABIC("rtl", "تغيير كلمة السر في BashMobarmeg Academy", "اختر كلمة سر جديدة",
                "وصلنا طلب لتغيير كلمة السر لحسابك. استخدم هذا الرابط لاختيار كلمة سر جديدة:",
                "الرابط يعمل مرة واحدة ولمدة %d دقيقة. إذا لم تطلب ذلك، تجاهل هذه الرسالة ولن يتغير شيء.");

        private final String direction;
        private final String subject;
        private final String button;
        private final String intro;
        private final String note;

        Text(String direction, String subject, String button, String intro, String note) {
            this.direction = direction;
            this.subject = subject;
            this.button = button;
            this.intro = intro;
            this.note = note.formatted(PasswordResetService.VALID_FOR.toMinutes());
        }

        String plain(String link) {
            return intro + "\n\n" + link + "\n\n" + note + "\n\nBashMobarmeg Academy\n";
        }

        /** The link holds only our own address and a URL-safe token, so nothing needs escaping. */
        String html(String link) {
            return """
                    <div dir="%s" style="background:#1c0f3a;padding:32px 16px;font-family:Arial,sans-serif;color:#ffffff">
                      <div style="max-width:480px;margin:0 auto;background:#2b1759;border:4px solid #000000;padding:28px">
                        <p style="margin:0 0 20px;font-size:20px;font-weight:bold">BashMobarmeg <span style="color:#c9a6ff">Academy</span></p>
                        <p style="margin:0 0 24px;font-size:16px;line-height:1.6">%s</p>
                        <p style="margin:0 0 24px"><a href="%s" style="display:inline-block;background:#8328e6;border:4px solid #000000;color:#ffffff;font-size:18px;font-weight:bold;padding:12px 20px;text-decoration:none">%s</a></p>
                        <p style="margin:0;font-size:14px;line-height:1.6;color:#c5b8e2">%s</p>
                      </div>
                    </div>""".formatted(direction, intro, link, button, note);
        }
    }
}
