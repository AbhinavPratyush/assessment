package com.assessment.platform.service;

import com.assessment.platform.config.AppProperties;
import com.assessment.platform.config.BrandingProperties;
import com.assessment.platform.report.BrandingAssetLoader;
import com.assessment.platform.report.SvgChartGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final Duration HTTP_TIMEOUT = Duration.ofSeconds(15);

    private final JavaMailSender mailSender;
    private final AppProperties props;
    private final BrandingProperties brandingProperties;
    private final BrandingAssetLoader brandingAssetLoader;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public EmailService(JavaMailSender mailSender, AppProperties props) {
        this(mailSender, props, new BrandingProperties(), new BrandingAssetLoader());
    }

    public EmailService(
            JavaMailSender mailSender,
            AppProperties props,
            BrandingProperties brandingProperties,
            BrandingAssetLoader brandingAssetLoader
    ) {
        this(
                mailSender,
                props,
                brandingProperties,
                brandingAssetLoader,
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build(),
                new ObjectMapper()
        );
    }

    @Autowired
    public EmailService(
            JavaMailSender mailSender,
            AppProperties props,
            BrandingProperties brandingProperties,
            BrandingAssetLoader brandingAssetLoader,
            ObjectMapper objectMapper
    ) {
        this(
                mailSender,
                props,
                brandingProperties,
                brandingAssetLoader,
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build(),
                objectMapper
        );
    }

    EmailService(
            JavaMailSender mailSender,
            AppProperties props,
            BrandingProperties brandingProperties,
            BrandingAssetLoader brandingAssetLoader,
            HttpClient httpClient,
            ObjectMapper objectMapper
    ) {
        this.mailSender = mailSender;
        this.props = props;
        this.brandingProperties = brandingProperties;
        this.brandingAssetLoader = brandingAssetLoader;
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    public void sendOtpEmail(String toEmail, String otp, String language) {
        boolean isHi = "HI".equalsIgnoreCase(language);
        String subject = isHi
                ? "आपका सत्यापन कोड (OTP) — व्यक्तित्व एवं एकाग्रता मूल्यांकन"
                : "Your Verification Code (OTP) — Student Assessment Portal";

        String bodyHtml = isHi
                ? """
                  <p>नमस्ते,</p>
                  <p>आपका 6-अंकीय ईमेल सत्यापन कोड (OTP) है:</p>
                  <p style="font-size:24px;font-weight:700;letter-spacing:4px;color:#4f46e5;margin:12px 0;">%s</p>
                  <p>यह कोड %d मिनट के लिए मान्य है। कृपया इसे किसी के साथ साझा न करें।</p>
                  """.formatted(esc(otp), props.getOtp().getTtlMinutes())
                : """
                  <p>Hello,</p>
                  <p>Your 6-digit email verification code (OTP) is:</p>
                  <p style="font-size:24px;font-weight:700;letter-spacing:4px;color:#4f46e5;margin:12px 0;">%s</p>
                  <p>This code is valid for %d minutes. Please do not share it with anyone.</p>
                  """.formatted(esc(otp), props.getOtp().getTtlMinutes());

        if (isBrevoConfigured()) {
            sendViaBrevoApi(List.of(toEmail), subject, wrapEmailHtml(bodyHtml, resolveHttpLogoSrc()), null, null);
            log.info("Dispatched OTP email via Brevo API (lang={})", isHi ? "HI" : "EN");
            return;
        }

        Optional<byte[]> smallLogo = brandingAssetLoader.loadLogoSmall();
        String fullHtml = wrapEmailHtml(bodyHtml, smallLogo.isPresent() ? "cid:org-logo" : null);
        sendViaSmtp(new String[]{toEmail}, subject, fullHtml, smallLogo.orElse(null), null, null);
        log.info("Dispatched OTP email successfully (lang={})", isHi ? "HI" : "EN");
    }

    public void sendReportEmail(
            String studentEmail,
            String parentEmail,
            String studentFirstName,
            String reportLanguage,
            String downloadUrl,
            byte[] pdfBytes,
            String filename
    ) {
        boolean hiOnly = "HI".equalsIgnoreCase(reportLanguage);
        String subject = hiOnly
                ? "आपकी व्यक्तित्व एवं एकाग्रता मार्गदर्शन रिपोर्ट तैयार है"
                : "Your Personality & Focus Guidance Report is Ready | आपकी मार्गदर्शन रिपोर्ट तैयार है";

        String bodyHtml = """
                <p>Hello %s / नमस्ते,</p>
                <p>Your non-diagnostic guidance report has been generated and is attached to this email as a PDF.</p>
                <p>You may also download it using this expiring link (valid for %d hours):</p>
                <p><a href="%s" style="color:#4f46e5;">%s</a></p>
                <p style="font-size:12px;color:#6b7280;"><b>Important:</b> This report is a guidance and screening-style summary, not a clinical diagnosis.</p>
                """.formatted(
                esc(studentFirstName),
                props.getReport().getDownloadTtlHours(),
                esc(downloadUrl),
                esc(downloadUrl)
        );

        if (isBrevoConfigured()) {
            sendViaBrevoApi(
                    List.of(studentEmail, parentEmail),
                    subject,
                    wrapEmailHtml(bodyHtml, resolveHttpLogoSrc()),
                    pdfBytes,
                    filename
            );
            log.info("Dispatched bilingual PDF report email via Brevo API");
            return;
        }

        Optional<byte[]> smallLogo = brandingAssetLoader.loadLogoSmall();
        String fullHtml = wrapEmailHtml(bodyHtml, smallLogo.isPresent() ? "cid:org-logo" : null);
        sendViaSmtp(new String[]{studentEmail, parentEmail}, subject, fullHtml, smallLogo.orElse(null), pdfBytes, filename);
        log.info("Dispatched bilingual PDF report email");
    }

    private boolean isBrevoConfigured() {
        return props.getBrevoApiKey() != null && !props.getBrevoApiKey().isBlank();
    }

    private String resolveHttpLogoSrc() {
        String baseUrl = props.getBaseUrl();
        if (baseUrl != null && !baseUrl.isBlank()) {
            return baseUrl.replaceAll("/+$", "") + "/branding/org-logo-small.png";
        }
        return null;
    }

    private void sendViaSmtp(
            String[] recipients,
            String subject,
            String fullHtml,
            byte[] inlineLogoPng,
            byte[] attachmentBytes,
            String attachmentFilename
    ) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    message, MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED, StandardCharsets.UTF_8.name()
            );
            helper.setFrom(props.getMailFrom());
            helper.setTo(recipients);
            helper.setSubject(subject);
            helper.setText(fullHtml, true);
            if (inlineLogoPng != null) {
                helper.addInline("org-logo", new ByteArrayResource(inlineLogoPng), "image/png");
            }
            if (attachmentBytes != null && attachmentFilename != null) {
                helper.addAttachment(attachmentFilename, new ByteArrayResource(attachmentBytes), "application/pdf");
            }
            mailSender.send(message);
        } catch (MessagingException e) {
            throw new IllegalStateException("Failed to construct email", e);
        }
    }

    private void sendViaBrevoApi(
            List<String> recipients,
            String subject,
            String fullHtml,
            byte[] attachmentBytes,
            String attachmentFilename
    ) {
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            Map<String, String> sender = new LinkedHashMap<>();
            String orgName = brandingProperties.getOrgName();
            if (orgName != null && !orgName.isBlank() && !orgName.startsWith("[")) {
                sender.put("name", orgName);
            }
            sender.put("email", props.getMailFrom());
            payload.put("sender", sender);

            List<Map<String, String>> toList = new ArrayList<>();
            for (String email : recipients) {
                if (email != null && !email.isBlank()) {
                    toList.add(Map.of("email", email.trim()));
                }
            }
            payload.put("to", toList);
            payload.put("subject", subject);
            payload.put("htmlContent", fullHtml);

            if (attachmentBytes != null && attachmentFilename != null) {
                payload.put("attachment", List.of(Map.of(
                        "name", attachmentFilename,
                        "content", Base64.getEncoder().encodeToString(attachmentBytes)
                )));
            }

            String json = objectMapper.writeValueAsString(payload);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(props.getBrevoApiUrl()))
                    .timeout(HTTP_TIMEOUT)
                    .header("accept", "application/json")
                    .header("content-type", "application/json")
                    .header("api-key", props.getBrevoApiKey().trim())
                    .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Brevo email delivery failed with status "
                        + response.statusCode() + ": " + response.body());
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to call Brevo email API", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while calling Brevo email API", e);
        }
    }

    private String wrapEmailHtml(String contentHtml, String logoSrc) {
        String orgName = esc(brandingProperties.getOrgName());
        String headerLogo = logoSrc != null
                ? "<img src=\"%s\" alt=\"Organisation logo\" style=\"height:40px;width:auto;vertical-align:middle;margin-right:10px;\" />"
                        .formatted(esc(logoSrc))
                : "";
        return """
                <!doctype html>
                <html>
                <body style="font-family:Arial,sans-serif;color:#1f2937;line-height:1.5;margin:0;padding:16px;background:#f8fafc;">
                  <div style="max-width:600px;margin:0 auto;background:#ffffff;border:1px solid #e5e7eb;border-radius:8px;padding:20px;">
                    <div style="border-bottom:1px solid #e5e7eb;padding-bottom:12px;margin-bottom:16px;">
                      %s<span style="font-size:14px;font-weight:700;color:#4f46e5;vertical-align:middle;">%s</span>
                    </div>
                    %s
                  </div>
                </body>
                </html>
                """.formatted(headerLogo, orgName, contentHtml);
    }

    private String esc(String s) {
        return SvgChartGenerator.esc(s);
    }
}
