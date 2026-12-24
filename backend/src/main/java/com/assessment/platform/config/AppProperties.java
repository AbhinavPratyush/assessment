package com.assessment.platform.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private boolean pilotMode = false;
    private String baseUrl = "";
    private String apiBaseUrl = "";
    private String mailFrom = "";
    private String brevoApiKey = "";
    private String brevoApiUrl = "https://api.brevo.com/v3/smtp/email";
    private List<String> corsAllowedOrigins = List.of();
    private int dataRetentionDays = 365;
    private String consentTextVersion = "DPDP-2026-v1";
    private boolean requireHttps = false;
    private Jwt jwt = new Jwt();
    private Otp otp = new Otp();
    private Report report = new Report();

    public static class Jwt {
        private String secret;
        private long accessTtlMinutes = 15;
        private long refreshTtlDays = 7;

        public String getSecret() { return secret; }
        public void setSecret(String secret) { this.secret = secret; }
        public long getAccessTtlMinutes() { return accessTtlMinutes; }
        public void setAccessTtlMinutes(long accessTtlMinutes) { this.accessTtlMinutes = accessTtlMinutes; }
        public long getRefreshTtlDays() { return refreshTtlDays; }
        public void setRefreshTtlDays(long refreshTtlDays) { this.refreshTtlDays = refreshTtlDays; }
    }

    public static class Otp {
        private int ttlMinutes = 10;
        private int maxAttempts = 5;
        private int rateLimitMaxRequests = 3;
        private int rateLimitWindowMinutes = 15;

        public int getTtlMinutes() { return ttlMinutes; }
        public void setTtlMinutes(int ttlMinutes) { this.ttlMinutes = ttlMinutes; }
        public int getMaxAttempts() { return maxAttempts; }
        public void setMaxAttempts(int maxAttempts) { this.maxAttempts = maxAttempts; }
        public int getRateLimitMaxRequests() { return rateLimitMaxRequests; }
        public void setRateLimitMaxRequests(int rateLimitMaxRequests) { this.rateLimitMaxRequests = rateLimitMaxRequests; }
        public int getRateLimitWindowMinutes() { return rateLimitWindowMinutes; }
        public void setRateLimitWindowMinutes(int rateLimitWindowMinutes) { this.rateLimitWindowMinutes = rateLimitWindowMinutes; }
    }

    public static class Report {
        private String signingSecret;
        private String storageDir = "./reports";
        private int downloadTtlHours = 72;

        public String getSigningSecret() { return signingSecret; }
        public void setSigningSecret(String signingSecret) { this.signingSecret = signingSecret; }
        public String getStorageDir() { return storageDir; }
        public void setStorageDir(String storageDir) { this.storageDir = storageDir; }
        public int getDownloadTtlHours() { return downloadTtlHours; }
        public void setDownloadTtlHours(int downloadTtlHours) { this.downloadTtlHours = downloadTtlHours; }
    }

    public boolean isPilotMode() { return pilotMode; }
    public void setPilotMode(boolean pilotMode) { this.pilotMode = pilotMode; }
    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getApiBaseUrl() { return apiBaseUrl; }
    public void setApiBaseUrl(String apiBaseUrl) { this.apiBaseUrl = apiBaseUrl; }
    public String getMailFrom() { return mailFrom; }
    public void setMailFrom(String mailFrom) { this.mailFrom = mailFrom; }
    public String getBrevoApiKey() { return brevoApiKey; }
    public void setBrevoApiKey(String brevoApiKey) { this.brevoApiKey = brevoApiKey; }
    public String getBrevoApiUrl() { return brevoApiUrl; }
    public void setBrevoApiUrl(String brevoApiUrl) { this.brevoApiUrl = brevoApiUrl; }
    public List<String> getCorsAllowedOrigins() { return corsAllowedOrigins; }
    public void setCorsAllowedOrigins(List<String> corsAllowedOrigins) { this.corsAllowedOrigins = corsAllowedOrigins; }
    public int getDataRetentionDays() { return dataRetentionDays; }
    public void setDataRetentionDays(int dataRetentionDays) { this.dataRetentionDays = dataRetentionDays; }
    public String getConsentTextVersion() { return consentTextVersion; }
    public void setConsentTextVersion(String consentTextVersion) { this.consentTextVersion = consentTextVersion; }
    public boolean isRequireHttps() { return requireHttps; }
    public void setRequireHttps(boolean requireHttps) { this.requireHttps = requireHttps; }
    public Jwt getJwt() { return jwt; }
    public void setJwt(Jwt jwt) { this.jwt = jwt; }
    public Otp getOtp() { return otp; }
    public void setOtp(Otp otp) { this.otp = otp; }
    public Report getReport() { return report; }
    public void setReport(Report report) { this.report = report; }
}

