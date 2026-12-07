package com.assessment.platform.service;

import com.assessment.platform.config.AppProperties;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final AppProperties props;

    public EmailService(JavaMailSender mailSender, AppProperties props) {
        this.mailSender = mailSender;
        this.props = props;
    }

    public void sendOtpEmail(String toEmail, String otp, String language) {
        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setFrom(props.getMailFrom());
        msg.setTo(toEmail);
        boolean isHi = "HI".equalsIgnoreCase(language);
        if (isHi) {
            msg.setSubject("आपका सत्यापन कोड (OTP) — व्यक्तित्व एवं एकाग्रता मूल्यांकन");
            msg.setText("""
                    नमस्ते,

                    आपका 6-अंकीय ईमेल सत्यापन कोड (OTP) है: %s

                    यह कोड %d मिनट के लिए मान्य है। कृपया इसे किसी के साथ साझा न करें।
                    """.formatted(otp, props.getOtp().getTtlMinutes()));
        } else {
            msg.setSubject("Your Verification Code (OTP) — Student Assessment Portal");
            msg.setText("""
                    Hello,

                    Your 6-digit email verification code (OTP) is: %s

                    This code is valid for %d minutes. Please do not share it with anyone.
                    """.formatted(otp, props.getOtp().getTtlMinutes()));
        }
        mailSender.send(msg);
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
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(props.getMailFrom());
            helper.setTo(new String[]{studentEmail, parentEmail});

            boolean hiOnly = "HI".equalsIgnoreCase(reportLanguage);
            String subject = hiOnly
                    ? "आपकी व्यक्तित्व एवं एकाग्रता मार्गदर्शन रिपोर्ट तैयार है"
                    : "Your Personality & Focus Guidance Report is Ready | आपकी मार्गदर्शन रिपोर्ट तैयार है";

            String body = """
                    Hello %s / नमस्ते,

                    Your non-diagnostic guidance report has been generated and is attached to this email as a PDF.
                    You may also download it using this expiring link (valid for %d hours):
                    %s

                    Important: This report is a guidance and screening-style summary, not a clinical diagnosis.

                    — School Assessment Portal
                    """.formatted(studentFirstName, props.getReport().getDownloadTtlHours(), downloadUrl);

            helper.setSubject(subject);
            helper.setText(body, false);
            helper.addAttachment(filename, new ByteArrayResource(pdfBytes), "application/pdf");
            mailSender.send(message);
            log.info("Dispatched bilingual PDF report email");
        } catch (MessagingException e) {
            throw new IllegalStateException("Failed to construct report email", e);
        }
    }
}
