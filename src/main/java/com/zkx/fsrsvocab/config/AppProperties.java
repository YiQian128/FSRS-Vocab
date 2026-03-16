package com.zkx.fsrsvocab.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private final Swagger swagger = new Swagger();
    private final Cors cors = new Cors();
    private final Ws ws = new Ws();
    private final Email email = new Email();

    @Getter
    @Setter
    public static class Swagger {
        private boolean enabled;
    }

    @Getter
    @Setter
    public static class Cors {
        private List<String> allowedOriginPatterns =
                new ArrayList<>(List.of("http://localhost:*", "http://127.0.0.1:*"));
    }

    @Getter
    @Setter
    public static class Ws {
        private List<String> allowedOriginPatterns =
                new ArrayList<>(List.of("http://localhost:*", "http://127.0.0.1:*"));
        private boolean allowQueryToken;
    }

    @Getter
    @Setter
    public static class Email {
        private String from = "";
        private String subject = "\u9a8c\u8bc1\u7801";
        private String brandName = "FSRS Vocab";
        private String supportEmail = "";
        private String supportUrl = "";
        private String templatePath = "classpath:templates/email/verification.html";
        private boolean asyncEnabled;
        private final Retry retry = new Retry();
    }

    @Getter
    @Setter
    public static class Retry {
        private int maxAttempts = 3;
        private long backoffMs = 600L;
    }
}
