package com.trustlens.notification.service;

import com.trustlens.exception.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class MailServiceImpl implements MailService {

    private static final Logger log = LoggerFactory.getLogger(MailServiceImpl.class);

    private final JavaMailSender mailSender;

    @Value("${trustlens.mail.enabled:false}")
    private boolean mailEnabled;

    @Value("${trustlens.mail.from:no-reply@trustlens.com}")
    private String fromEmail;

    public MailServiceImpl(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public boolean isMailConfigured() {
        return mailEnabled;
    }

    @Override
    public void sendVerificationEmail(String toEmail, String token) {
        if (!mailEnabled) {
            log.warn("Attempted to send verification email to {}, but email service is not configured (MAIL_ENABLED=false)", toEmail);
            throw new ServiceUnavailableException("Email verification service is currently unconfigured or unavailable. Please contact the administrator.");
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject("TrustLens Account Verification");
            message.setText("Welcome to TrustLens.\n\nPlease verify your account using the following token:\n" + token +
                    "\n\nThis token will expire in 24 hours.\n\n- The TrustLens Security Team");
            mailSender.send(message);
            log.info("Sent verification email to {}", toEmail);
        } catch (Exception e) {
            log.error("Failed to deliver verification email to {}: {}", toEmail, e.getMessage());
            throw new ServiceUnavailableException("Failed to deliver email: " + e.getMessage());
        }
    }

    @Override
    public void sendPasswordResetEmail(String toEmail, String token) {
        if (!mailEnabled) {
            log.warn("Attempted to send password reset email to {}, but email service is not configured (MAIL_ENABLED=false)", toEmail);
            throw new ServiceUnavailableException("Email password reset service is currently unconfigured or unavailable. Please contact the administrator.");
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject("TrustLens Password Reset Request");
            message.setText("A password reset request was received for your TrustLens account.\n\n" +
                    "Use the following token to reset your password:\n" + token +
                    "\n\nThis token will expire in 30 minutes. If you did not request this, please disregard.\n\n- The TrustLens Security Team");
            mailSender.send(message);
            log.info("Sent password reset email to {}", toEmail);
        } catch (Exception e) {
            log.error("Failed to deliver password reset email to {}: {}", toEmail, e.getMessage());
            throw new ServiceUnavailableException("Failed to deliver email: " + e.getMessage());
        }
    }
}
