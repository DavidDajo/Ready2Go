package com.example.ready2gobackend.service.impl;

import com.example.ready2gobackend.service.EmailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;

import java.util.Map;

@Service
@Slf4j
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;
    private final ITemplateEngine templateEngine;
    private final boolean enabled;
    private final String from;

    public EmailServiceImpl(JavaMailSender mailSender,
                            ITemplateEngine templateEngine,
                            @Value("${app.mail.enabled}") boolean enabled,
                            @Value("${app.mail.from}") String from) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
        this.enabled = enabled;
        this.from = from;
    }

    @Override
    public void send(String to, String subject, String template, Map<String, Object> variables, Map<String, byte[]> inlineImages) {
        // Rendered even when sending is disabled, so a broken template shows up in dev too
        String html = templateEngine.process("email/" + template, new Context(null, variables));

        if (!enabled) {
            log.info("Email NOT sent (app.mail.enabled=false) to={} subject=\"{}\" template={}", to, subject, template);
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            // Inline parts must be added after setText
            for (Map.Entry<String, byte[]> image : inlineImages.entrySet()) {
                helper.addInline(image.getKey(), new ByteArrayResource(image.getValue()), "image/png");
            }
            mailSender.send(message);
            log.info("Email sent to={} subject=\"{}\"", to, subject);
        } catch (MessagingException e) {
            throw new MailSendException("Could not build email \"" + subject + "\"", e);
        }
    }
}
