package com.royalfare.service;

import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.util.Properties;

/** Sends the OTP e-mail through SMTP when configured; always prints the code to the console (as the original did). */
@Service
public class EmailService {
    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSenderImpl sender;
    private final String from;

    public EmailService(@Value("${app.mail.host:}") String host, @Value("${app.mail.port:587}") int port,
                        @Value("${app.mail.secure:false}") boolean secure, @Value("${app.mail.user:}") String user,
                        @Value("${app.mail.pass:}") String pass, @Value("${app.mail.from:}") String from) {
        this.from = from == null || from.isBlank() ? "\"CRAV\" <no-reply@crav.example>" : from;
        if (!host.isBlank() && !user.isBlank() && !pass.isBlank()) {
            JavaMailSenderImpl s = new JavaMailSenderImpl();
            s.setHost(host);
            s.setPort(port);
            s.setUsername(user);
            s.setPassword(pass);
            Properties p = s.getJavaMailProperties();
            p.put("mail.smtp.auth", "true");
            if (secure) p.put("mail.smtp.ssl.enable", "true"); else p.put("mail.smtp.starttls.enable", "true");
            this.sender = s;
        } else {
            this.sender = null;
        }
    }

    public void sendOtpEmail(String email, String otp, String firstName) {
        String name = firstName == null || firstName.isBlank() ? "Food Lover" : firstName;
        String html = """
            <div style="font-family: Arial, sans-serif; max-width: 600px; margin: 0 auto; padding: 24px; border: 1px solid #eee; border-radius: 12px; background-color: #ffffff;">
              <div style="text-align: center; margin-bottom: 24px;">
                <h1 style="color: #D90019; margin: 0; font-size: 28px; letter-spacing: 2px;">CRAV</h1>
                <p style="color: #8F1420; font-size: 14px; margin-top: 4px;">From Craving to Doorstep</p>
              </div>
              <div style="padding: 20px; background-color: #FFF9E9; border-radius: 8px; border-left: 4px solid #D90019; margin-bottom: 24px;">
                <h2 style="color: #080808; font-size: 18px; margin-top: 0;">Verify Your Email Address</h2>
                <p style="color: #444; font-size: 15px; line-height: 1.5;">Hello <strong>%s</strong>,</p>
                <p style="color: #444; font-size: 15px; line-height: 1.5;">Thank you for registering with CRAV. Use the verification code below to activate your account. This code is valid for <strong>5 minutes</strong>.</p>
                <div style="text-align: center; margin: 30px 0;">
                  <span style="display: inline-block; font-size: 32px; font-weight: bold; letter-spacing: 8px; color: #D90019; background: #ffffff; padding: 12px 28px; border-radius: 8px; border: 2px dashed #D90019;">%s</span>
                </div>
                <p style="color: #777; font-size: 13px; margin-bottom: 0;">If you did not request this code, you can safely ignore this email.</p>
              </div>
              <div style="text-align: center; color: #999; font-size: 12px; border-top: 1px solid #f0f0f0; padding-top: 16px;">
                &copy; 2026 CRAV. All rights reserved. &bull; Opening Hours: Every Day 11:00 AM - 11:00 PM
              </div>
            </div>
            """.formatted(escape(name), escape(otp));

        log.info("\n======================================================\n[CRAV OTP NOTIFICATION]\nSent to: {}\nVerification Code: {}\nExpires in: 5 minutes\n======================================================", email, otp);

        if (sender == null) return;
        try {
            MimeMessage msg = sender.createMimeMessage();
            MimeMessageHelper h = new MimeMessageHelper(msg, "UTF-8");
            h.setFrom(new InternetAddress(from));
            h.setTo(email);
            h.setSubject(otp + " is your CRAV verification code");
            h.setText(html, true);
            sender.send(msg);
            log.info("Real email successfully sent to {}", email);
        } catch (Exception e) {
            log.warn("SMTP error sending to {}: {}", email, e.getMessage());
        }
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
