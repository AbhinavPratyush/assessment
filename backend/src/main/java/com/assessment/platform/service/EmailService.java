package com.assessment.platform.service;

import com.assessment.platform.config.AppProperties;
import com.assessment.platform.config.BrandingProperties;
import com.assessment.platform.report.BrandingAssetLoader;
import com.assessment.platform.report.SvgChartGenerator;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final AppProperties props;
    private final BrandingProperties brandingProperties;
    private final BrandingAssetLoader brandingAssetLoader;

    public EmailService(JavaMailSender mailSender, AppProperties props) {
        this(mailSender, props, new BrandingProperties(), new BrandingAssetLoader());
    }

    @Autowired
    public EmailService(
            JavaMailSender mailSender,
            AppProperties props,
            BrandingProperties brandingProperties,
            BrandingAssetLoader brandingAssetLoader
    ) {
        this.mailSender = mailSender;
        this.props = props;
        this.brandingProperties = brandingProperties;
        this.brandingAssetLoader = brandingAssetLoader;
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

        Optional<byte[]> smallLogo = brandingAssetLoader.loadLogoSmall();
        String fullHtml = wrapEmailHtml(bodyHtml, smallLogo.isPresent());

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    message, MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED, StandardCharsets.UTF_8.name()
            );
            helper.setFrom(props.getMailFrom());
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(fullHtml, true);
            if (smallLogo.isPresent()) {
                helper.addInline("org-logo", new ByteArrayResource(smallLogo.get()), "image/png");
            }
            mailSender.send(message);
            log.info("Dispatched OTP email successfully (lang={})", isHi ? "HI" : "EN");
        } catch (MessagingException e) {
            throw new IllegalStateException("Failed to construct OTP email", e);
        }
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
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    message, MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED, StandardCharsets.UTF_8.name()
            );
            helper.setFrom(props.getMailFrom());
            helper.setTo(new String[]{studentEmail, parentEmail});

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

            Optional<byte[]> smallLogo = brandingAssetLoader.loadLogoSmall();
            String fullHtml = wrapEmailHtml(bodyHtml, smallLogo.isPresent());

            helper.setSubject(subject);
            helper.setText(fullHtml, true);
            if (smallLogo.isPresent()) {
                helper.addInline("org-logo", new ByteArrayResource(smallLogo.get()), "image/png");
            }
            helper.addAttachment(filename, new ByteArrayResource(pdfBytes), "application/pdf");
            mailSender.send(message);
            log.info("Dispatched bilingual PDF report email");
        } catch (MessagingException e) {
            throw new IllegalStateException("Failed to construct report email", e);
        }
    }

    private String wrapEmailHtml(String contentHtml, boolean hasLogo) {
        String orgName = esc(brandingProperties.getOrgName());
        String headerLogo = hasLogo
                ? "<img src=\"cid:org-logo\" alt=\"Organisation logo\" style=\"height:40px;width:auto;vertical-align:middle;margin-right:10px;\" />"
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
