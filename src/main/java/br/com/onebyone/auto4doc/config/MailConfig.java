package br.com.onebyone.auto4doc.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;

@Component
public class MailConfig {

    @Value("${auto4doc.mail.from}")
    private String mailFrom;

    private final JavaMailSender emailSender;

    public MailConfig(JavaMailSender javaMailSender) {
        this.emailSender = javaMailSender;
    }

    public void send(String to, String subject, String text) {
        //SimpleMailMessage message = new SimpleMailMessage();

        MimeMessage message = emailSender.createMimeMessage();
        MimeMessageHelper helper = null;
        try {
            helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(mailFrom);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(text, true);
        } catch (MessagingException e) {
            e.printStackTrace();
        }
        emailSender.send(message);
    }
}
