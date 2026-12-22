package com.jobfinder.notification;

import com.jobfinder.config.AppProperties;
import jakarta.mail.internet.MimeMessage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

@Service
public class EmailDeliveryService {

    private static final Logger log = LoggerFactory.getLogger(EmailDeliveryService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final TemplateEngine templateEngine;
    private final AppProperties appProperties;

    public EmailDeliveryService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            TemplateEngine templateEngine,
            AppProperties appProperties
    ) {
        this.mailSenderProvider = mailSenderProvider;
        this.templateEngine = templateEngine;
        this.appProperties = appProperties;
    }

    public void sendVerificationEmail(String to, String fullName, String verifyUrl) {
        Context ctx = new Context();
        ctx.setVariable("appName", appProperties.name());
        ctx.setVariable("fullName", fullName);
        ctx.setVariable("actionUrl", verifyUrl);
        ctx.setVariable("heading", "Verify your email address");
        ctx.setVariable("bodyText", "Confirm your email to activate personalized skill-matched job alerts for Government and Private openings.");
        ctx.setVariable("buttonLabel", "Verify Email");
        String html = templateEngine.process("email/action-email", ctx);
        deliver(to, "[" + appProperties.name() + "] Verify your email", html);
    }

    public void sendPasswordResetEmail(String to, String fullName, String resetUrl) {
        Context ctx = new Context();
        ctx.setVariable("appName", appProperties.name());
        ctx.setVariable("fullName", fullName);
        ctx.setVariable("actionUrl", resetUrl);
        ctx.setVariable("heading", "Reset your password");
        ctx.setVariable("bodyText", "We received a request to reset your password. This link expires shortly.");
        ctx.setVariable("buttonLabel", "Reset Password");
        String html = templateEngine.process("email/action-email", ctx);
        deliver(to, "[" + appProperties.name() + "] Password Reset Request", html);
    }

    public void sendHtmlTemplate(String to, String subject, String templateName, Map<String, Object> variables) {
        Context ctx = new Context();
        ctx.setVariable("appName", appProperties.name());
        variables.forEach(ctx::setVariable);
        String html = templateEngine.process(templateName, ctx);
        deliver(to, subject, html);
    }

    private void deliver(String to, String subject, String htmlContent) {
        String mode = appProperties.mail().mode();
        if ("smtp".equalsIgnoreCase(mode)) {
            JavaMailSender sender = mailSenderProvider.getIfAvailable();
            if (sender == null) {
                throw new IllegalStateException("APP_MAIL_MODE=smtp but JavaMailSender is not configured.");
            }
            try {
                MimeMessage message = sender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
                helper.setFrom(appProperties.mail().from());
                helper.setTo(to);
                helper.setSubject(subject);
                helper.setText(htmlContent, true);
                sender.send(message);
                log.info("Sent email via SMTP to {} | subject='{}'", to, subject);
                return;
            } catch (Exception e) {
                throw new IllegalStateException("Failed to send SMTP email to " + to + ": " + e.getMessage(), e);
            }
        }

        // Safe dev preview mode: logs cleanly + writes HTML preview file if directory is writable
        log.info("[MAIL PREVIEW] To: {} | Subject: {}", to, subject);
        try {
            Path dir = Path.of(appProperties.mail().previewDir());
            Files.createDirectories(dir);
            String safeTo = to.replaceAll("[^a-zA-Z0-9._-]", "_");
            Path file = dir.resolve(Instant.now().toEpochMilli() + "_" + safeTo + ".html");
            Files.writeString(file, htmlContent, StandardCharsets.UTF_8);
            log.debug("[MAIL PREVIEW] Saved HTML preview to {}", file.toAbsolutePath());
        } catch (IOException e) {
            log.warn("Could not write mail preview file (safe to ignore on read-only FS): {}", e.getMessage());
        }
    }
}
