package com.assessment.platform.service;

import com.assessment.platform.config.AppProperties;
import com.assessment.platform.config.BrandingProperties;
import com.assessment.platform.report.BrandingAssetLoader;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.mail.javamail.JavaMailSender;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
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

    @Test
    @SuppressWarnings("unchecked")
    void sendsOtpAndPdfReportViaBrevoHttpsApiWhenApiKeyConfigured() throws Exception {
        JavaMailSender sender = mock(JavaMailSender.class);
        HttpClient httpClient = mock(HttpClient.class);
        HttpResponse<String> okResponse = mock(HttpResponse.class);
        when(okResponse.statusCode()).thenReturn(201);
        when(okResponse.body()).thenReturn("{\"messageId\":\"<abc@brevo>\"}");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(okResponse);

        AppProperties appProps = new AppProperties();
        appProps.setMailFrom("smartfoundationmeghalaya@gmail.com");
        appProps.setBaseUrl("https://frontend-assessment-site.onrender.com");
        appProps.setBrevoApiKey("xkeysib-test-key");

        BrandingProperties branding = new BrandingProperties();
        branding.setOrgName("Smart Foundation Meghalaya");
        BrandingAssetLoader loader = new BrandingAssetLoader(new DefaultResourceLoader(), branding);

        EmailService service = new EmailService(sender, appProps, branding, loader, httpClient, new ObjectMapper());
        service.sendOtpEmail("student@example.org", "778899", "EN");
        service.sendReportEmail("student@example.org", "parent@example.org", "Aarav", "BOTH",
                "https://backend.example.com/dl", "%PDF-1.4".getBytes(), "report.pdf");

        ArgumentCaptor<HttpRequest> captor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(httpClient, times(2)).send(captor.capture(), any());
        verifyNoInteractions(sender);

        HttpRequest otpReq = captor.getAllValues().get(0);
        assertEquals("https://api.brevo.com/v3/smtp/email", otpReq.uri().toString());
        assertEquals("xkeysib-test-key", otpReq.headers().firstValue("api-key").orElse(null));
    }
}
