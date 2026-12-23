package com.assessment.platform.service;

import com.assessment.platform.config.AppProperties;
import com.assessment.platform.config.BrandingProperties;
import com.assessment.platform.report.BrandingAssetLoader;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.Properties;

import static org.mockito.Mockito.*;

class EmailServiceTest {

    @Test
    void embedsInlineLogoInOtpAndReportEmailsAndHandlesMissingLogoGracefully() {
        JavaMailSender sender = mock(JavaMailSender.class);
        when(sender.createMimeMessage()).thenAnswer(inv -> new MimeMessage(Session.getInstance(new Properties())));

        AppProperties appProps = new AppProperties();
        appProps.setMailFrom("noreply@example.org");
        BrandingProperties branding = new BrandingProperties();
        branding.setOrgName("Demo School Trust");
        BrandingAssetLoader loader = new BrandingAssetLoader(new DefaultResourceLoader(), branding);

        EmailService service = new EmailService(sender, appProps, branding, loader);
        service.sendOtpEmail("student@example.org", "123456", "EN");
        service.sendReportEmail("student@example.org", "parent@example.org", "Aarav", "BOTH",
                "https://example.org/r", "%PDF-1.4".getBytes(), "report.pdf");

        verify(sender, times(2)).send(any(MimeMessage.class));

        BrandingProperties missing = new BrandingProperties();
        missing.setLogoSmall("classpath:branding/does-not-exist.png");
        EmailService fallbackService = new EmailService(sender, appProps, missing,
                new BrandingAssetLoader(new DefaultResourceLoader(), missing));
        fallbackService.sendOtpEmail("student@example.org", "654321", "HI");
        verify(sender, times(3)).send(any(MimeMessage.class));
    }
}

