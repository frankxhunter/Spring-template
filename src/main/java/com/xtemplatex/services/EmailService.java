package com.xtemplatex.services;

import com.xtemplatex.models.User;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;
    private final String fromAddress;

    public EmailService(JavaMailSender mailSender,
                        TemplateEngine templateEngine,
                        @Value("${spring.mail.username:}") String fromAddress) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
        this.fromAddress = fromAddress;
    }

    @Async
    public void sendEmailConfirmation(User user, String token, String baseUrlFront) {
        String confirmUrl = baseUrlFront + "/confirm-email?token=" + token;
        Context context = new Context();
        context.setVariable("confirmUrl", confirmUrl);
        String html = templateEngine.process("email-confirmation", context);
        sendHtml(user.getEmail(), "Confirma tu correo en Xtemplatex", html, "confirmation");
    }

    @Async
    public void sendPasswordResetEmail(User user, String token, String baseUrlFront) {
        String resetUrl = baseUrlFront + "/reset-password?token=" + token;
        Context context = new Context();
        context.setVariable("resetUrl", resetUrl);
        String html = templateEngine.process("password-reset", context);
        sendHtml(user.getEmail(), "Restablece tu contraseña en Xtemplatex", html, "password reset");
    }

    private void sendHtml(String to, String subject, String html, String type) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            helper.setTo(to);
            if (!fromAddress.isEmpty()) {
                helper.setFrom(fromAddress);
            }
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
        } catch (MessagingException | RuntimeException ex) {
            log.warn("Could not send {} email to {}: {}", type, to, ex.getMessage());
        }
    }
}
