package com.zkx.fsrsvocab.modules.auth.service;

import com.zkx.fsrsvocab.config.AppProperties;
import com.zkx.fsrsvocab.modules.auth.enums.EmailCodePurpose;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.mail.MailProperties;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailSender {

    private static final String DEFAULT_SUBJECT = "\u9a8c\u8bc1\u7801";
    private static final String DEFAULT_BRAND = "FSRS Vocab";
    private static final String DEFAULT_TEMPLATE_PATH = "classpath:templates/email/verification.html";

    private final JavaMailSender mailSender;
    private final ResourceLoader resourceLoader;
    private final MailProperties mailProperties;
    private final AppProperties appProperties;

    private volatile String templateCache;

    public void sendVerificationCode(String to, String code, EmailCodePurpose purpose, int expireMinutes) {
        String recipient = requireNonBlank(to, "email");
        String verificationCode = requireNonBlank(code, "code");
        if (emailProperties().isAsyncEnabled()) {
            sendVerificationCodeAsync(recipient, verificationCode, purpose, expireMinutes);
            return;
        }
        sendWithRetry(recipient, verificationCode, purpose, expireMinutes);
    }

    @Async("emailTaskExecutor")
    public void sendVerificationCodeAsync(String to, String code, EmailCodePurpose purpose, int expireMinutes) {
        try {
            sendWithRetry(to, code, purpose, expireMinutes);
        } catch (Exception ex) {
            log.error("Async email failed after retries: purpose={}, email={}", purpose, to, ex);
        }
    }

    private void sendWithRetry(String to, String code, EmailCodePurpose purpose, int expireMinutes) {
        String recipient = requireNonBlank(to, "email");
        String verificationCode = requireNonBlank(code, "code");
        String subjectLine = requireNonBlank(buildSubject(purpose), "subject");
        String htmlBody = requireNonBlank(buildHtml(verificationCode, purpose, expireMinutes), "html");
        String senderAddress = requireNonBlank(resolveFrom(), "email sender");
        int maxAttempts = retryProperties().getMaxAttempts();

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            MimeMessage message = mailSender.createMimeMessage();
            try {
                MimeMessageHelper helper = new MimeMessageHelper(message, StandardCharsets.UTF_8.name());
                helper.setTo(recipient);
                helper.setFrom(senderAddress);
                helper.setSubject(subjectLine);
                helper.setText(htmlBody, true);
                mailSender.send(message);
                log.info("Email sent: purpose={}, email={}, attempt={}", purpose, recipient, attempt);
                return;
            } catch (MailException | jakarta.mail.MessagingException ex) {
                log.warn("Email send attempt failed: purpose={}, email={}, attempt={}, cause={}",
                        purpose, recipient, attempt, ex.getMessage());
                if (attempt >= maxAttempts) {
                    throw new IllegalStateException("Failed to send email after retries", ex);
                }
                long backoffMs = retryProperties().getBackoffMs();
                sleepSilently(Duration.ofMillis(backoffMs * attempt));
            }
        }
    }

    private @NonNull String buildSubject(@Nullable EmailCodePurpose purpose) {
        return safeText(emailProperties().getSubject(), DEFAULT_SUBJECT) + " - " + purposeLabel(purpose);
    }

    private @NonNull String resolveFrom() {
        String username = safeText(mailProperties.getUsername(), "");
        String resolved = safeText(emailProperties().getFrom(), username);
        if (!resolved.contains("@") && StringUtils.hasText(username) && username.contains("@")) {
            resolved = resolved + " <" + username + ">";
        }
        return requireNonBlank(resolved, "email sender");
    }

    private @NonNull String purposeLabel(@Nullable EmailCodePurpose purpose) {
        if (purpose == null) {
            return "\u8d26\u53f7\u5b89\u5168\u64cd\u4f5c";
        }
        return switch (purpose) {
            case REGISTER -> "\u6ce8\u518c\u8d26\u53f7";
            case RESET_PWD -> "\u91cd\u7f6e\u5bc6\u7801";
            case CHANGE_PWD -> "\u4fee\u6539\u5bc6\u7801";
            case CHANGE_EMAIL -> "\u4fee\u6539\u90ae\u7bb1";
        };
    }

    private @NonNull String buildHtml(@NonNull String code, @Nullable EmailCodePurpose purpose, int expireMinutes) {
        String template = loadTemplate();
        String html = template
                .replace("{{brandName}}", safeText(emailProperties().getBrandName(), DEFAULT_BRAND))
                .replace("{{purposeLabel}}", purposeLabel(purpose))
                .replace("{{code}}", code)
                .replace("{{expireMinutes}}", String.valueOf(expireMinutes))
                .replace("{{supportBlock}}", buildSupportBlock());
        return requireNonNullValue(html, "html");
    }

    private @NonNull String buildSupportBlock() {
        String supportEmail = safeText(emailProperties().getSupportEmail(), "");
        String supportUrl = safeText(emailProperties().getSupportUrl(), "");
        boolean hasEmail = !supportEmail.isBlank();
        boolean hasUrl = !supportUrl.isBlank();
        if (!hasEmail && !hasUrl) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("<div style=\"margin-top:16px;font-size:12px;color:#64748b;line-height:1.8;\">");
        sb.append("\u82e5\u5728\u4f7f\u7528\u4e2d\u9047\u5230\u95ee\u9898\uff0c\u8bf7");
        if (hasEmail) {
            sb.append("\u8054\u7cfb\u90ae\u7bb1 ");
            sb.append("<a style=\"color:#2563eb;\" href=\"mailto:")
                    .append(supportEmail)
                    .append("\">")
                    .append(supportEmail)
                    .append("</a>");
        }
        if (hasUrl) {
            if (hasEmail) {
                sb.append(" \u6216 ");
            } else {
                sb.append("\u8bbf\u95ee ");
            }
            sb.append("<a style=\"color:#2563eb;\" href=\"")
                    .append(supportUrl)
                    .append("\">\u5e2e\u52a9\u4e2d\u5fc3</a>");
        }
        sb.append("\u3002</div>");
        return requireNonNullValue(sb.toString(), "supportBlock");
    }

    private @NonNull String loadTemplate() {
        if (templateCache != null) {
            return templateCache;
        }
        synchronized (this) {
            if (templateCache != null) {
                return templateCache;
            }
            String path = requireNonBlank(
                    safeText(emailProperties().getTemplatePath(), DEFAULT_TEMPLATE_PATH),
                    "templatePath");
            Resource resource = resourceLoader.getResource(path);
            Charset charset = requireNonNullValue(StandardCharsets.UTF_8, "charset");
            try {
                String template = StreamUtils.copyToString(resource.getInputStream(), charset);
                templateCache = template;
                return template;
            } catch (IOException e) {
                throw new IllegalStateException("Failed to load email template: " + path, e);
            }
        }
    }

    private void sleepSilently(Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private @NonNull AppProperties.Email emailProperties() {
        return requireNonNullValue(appProperties.getEmail(), "app.email");
    }

    private @NonNull AppProperties.Retry retryProperties() {
        return requireNonNullValue(emailProperties().getRetry(), "app.email.retry");
    }

    private static @NonNull String safeText(@Nullable String value, @Nullable String fallback) {
        if (value != null && !value.isBlank()) {
            return value;
        }
        return fallback != null ? fallback : "";
    }

    private static @NonNull String requireNonBlank(@Nullable String value, @NonNull String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is blank");
        }
        return value;
    }

    @NonNull
    private static <T> T requireNonNullValue(@Nullable T value, @NonNull String name) {
        if (value == null) {
            throw new IllegalStateException(name + " is null");
        }
        return value;
    }
}
