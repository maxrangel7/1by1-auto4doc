package br.com.onebyone.auto4doc.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring5.SpringTemplateEngine;

import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.util.Map;
@Service
public class EmailSenderService {
    private final JavaMailSender emailSender;
    private final SpringTemplateEngine templateEngine;

    @Value("${auto4doc.mail.from}")
    private String mailFrom;

    public EmailSenderService(JavaMailSender emailSender, SpringTemplateEngine templateEngine) {
        this.emailSender = emailSender;
        this.templateEngine = templateEngine;
    }

    public void sendMessageUsingThymeleafTemplate(
            String mailTo,
            String subject,
            String template,
            Map<String, Object> templateModel) throws MessagingException {

        Context thymeleafContext = new Context();
        thymeleafContext.setVariables(templateModel);
        String htmlBody = templateEngine.process(template, thymeleafContext);

        sendHtmlMessage(mailTo, subject, htmlBody);
    }

    private void sendHtmlMessage(String mailTo, String subject, String htmlBody) throws MessagingException {
        MimeMessage message = emailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message,true, StandardCharsets.UTF_8.name());

        //helper.addAttachment("template-cover.png", new ClassPathResource("javabydeveloper-email.PNG"));

        helper.setFrom(mailFrom);
        helper.setTo(mailTo);
        helper.setSubject(subject);
        helper.setText(htmlBody, true);
        emailSender.send(message);
    }
}
