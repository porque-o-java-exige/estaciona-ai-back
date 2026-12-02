package com.estaciona_ai.email;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendPasswordResetOtp(String toEmail, String userName, String otpCode) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom("EstacionaAI <" + fromEmail + ">");
            helper.setTo(toEmail);
            helper.setSubject("Código de recuperação de senha - EstacionaAI");

            String htmlContent = """
                    <div style="font-family: Arial, sans-serif; max-width: 480px; margin: 0 auto; padding: 24px; border: 1px solid #E2E8F0; border-radius: 12px;">
                        <h2 style="color: #1D56C8; margin-bottom: 8px;">EstacionaAI</h2>
                        <p style="color: #334155; font-size: 15px;">Olá, <strong>%s</strong>!</p>
                        <p style="color: #334155; font-size: 15px;">Use o código abaixo para redefinir sua senha. Ele expira em <strong>10 minutos</strong>:</p>
                        <div style="background-color: #F1F5F9; padding: 16px; border-radius: 8px; text-align: center; margin: 20px 0;">
                            <span style="font-size: 32px; font-weight: bold; letter-spacing: 8px; color: #0F172A;">%s</span>
                        </div>
                        <p style="color: #64748B; font-size: 13px;">Se você não solicitou essa alteração, ignore este e-mail.</p>
                    </div>
                    """.formatted(userName, otpCode);

            helper.setText(htmlContent, true);
            mailSender.send(message);
        } catch (MessagingException e) {
            throw new RuntimeException("Falha ao enviar e-mail de recuperação de senha.", e);
        }
    }
}