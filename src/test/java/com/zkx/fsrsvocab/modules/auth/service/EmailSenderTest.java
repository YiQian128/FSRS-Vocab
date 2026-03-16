package com.zkx.fsrsvocab.modules.auth.service;

import com.zkx.fsrsvocab.config.AppProperties;
import com.zkx.fsrsvocab.modules.auth.enums.EmailCodePurpose;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.autoconfigure.mail.MailProperties;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.mail.javamail.JavaMailSender;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailSenderTest {

    @Mock
    private JavaMailSender mailSender;

    private EmailSender emailSender;
    private AppProperties appProperties;
    private MailProperties mailProperties;

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        appProperties.getEmail().setFrom("FSRS Vocab <noreply@example.com>");
        appProperties.getEmail().setSubject("\u9a8c\u8bc1\u7801");
        appProperties.getEmail().setBrandName("FSRS Vocab");
        appProperties.getEmail().setSupportEmail("support@example.com");
        appProperties.getEmail().setSupportUrl("https://example.com/help");
        appProperties.getEmail().setTemplatePath("classpath:templates/email/verification.html");
        appProperties.getEmail().getRetry().setMaxAttempts(1);
        appProperties.getEmail().getRetry().setBackoffMs(1L);
        appProperties.getEmail().setAsyncEnabled(false);

        mailProperties = new MailProperties();
        mailProperties.setUsername("noreply@example.com");

        emailSender = new EmailSender(mailSender, new DefaultResourceLoader(), mailProperties, appProperties);
    }

    @Test
    void testSendVerificationCodeBuildsReadableUtf8Mail() throws Exception {
        MimeMessage message = new MimeMessage(Session.getInstance(new java.util.Properties()));
        when(mailSender.createMimeMessage()).thenReturn(message);

        emailSender.sendVerificationCode("user@example.com", "352917", EmailCodePurpose.CHANGE_EMAIL, 10);

        verify(mailSender).send(message);
        String html = (String) message.getContent();

        assertEquals("\u9a8c\u8bc1\u7801 - \u4fee\u6539\u90ae\u7bb1", message.getSubject());
        assertTrue(html.contains("\u4f60\u7684\u9a8c\u8bc1\u7801\u662f\uff1a"));
        assertTrue(html.contains("\u8be5\u9a8c\u8bc1\u7801\u7528\u4e8e <strong>\u4fee\u6539\u90ae\u7bb1</strong>"));
        assertTrue(html.contains("<a style=\"color:#2563eb;\" href=\"mailto:support@example.com\">support@example.com</a>"));
        assertTrue(html.contains(">\u5e2e\u52a9\u4e2d\u5fc3</a>"));
        assertFalse(html.contains("${app.email.subject"));
        assertFalse(html.contains("楠岃瘉"));
        assertFalse(html.contains("閼辨梻"));
    }
}
