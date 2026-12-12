package com.xtemplatex.services;

import com.xtemplatex.models.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    @Autowired
    private JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String fromAddress;

    @Async
    public void sendEmailConfirmation(User user, String token, String baseUrlFront) {
        String confirmUrl = baseUrlFront + "/confirm-email?token=" + token;

        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(user.getEmail());
        if (!fromAddress.isEmpty()) {
            message.setFrom(fromAddress);
        }
        message.setSubject("Confirma tu correo en Xtemplatex");
        message.setText("Hola,\n\nPor favor, haz clic en el siguiente enlace para confirmar tu correo:\n"
                + confirmUrl + "\n\nSi no has solicitado esta cuenta, puedes ignorar este mensaje.");

        try {
            mailSender.send(message);
        } catch (RuntimeException ex) {
            log.warn("Could not send confirmation email for user {}: {}", user.getId(), ex.getMessage());
        }
    }

    @Async
    public void sendPasswordResetEmail(User user, String token, String baseUrlFront) {
        String resetUrl = baseUrlFront + "/reset-password?token=" + token;

        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(user.getEmail());
        if (!fromAddress.isEmpty()) {
            message.setFrom(fromAddress);
        }
        message.setSubject("Restablece tu contraseña en Xtemplatex");
        message.setText("Hola,\n\nHemos recibido una solicitud para restablecer tu contraseña. "
                + "Haz clic en el siguiente enlace para crear una nueva:\n"
                + resetUrl + "\n\nSi no has solicitado este cambio, puedes ignorar este mensaje.");

        try {
            mailSender.send(message);
        } catch (RuntimeException ex) {
            log.warn("Could not send password reset email for user {}: {}", user.getId(), ex.getMessage());
        }
    }
}

