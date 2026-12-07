package com.assessment.platform.report;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import com.openhtmltopdf.svgsupport.BatikSVGDrawer;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

@Component
public class PdfReportRenderer {

    private static final String FONT_DEVA_REG = "fonts/NotoSansDevanagari-Regular.ttf";
    private static final String FONT_DEVA_BOLD = "fonts/NotoSansDevanagari-Bold.ttf";
    private static final String FONT_LATIN_REG = "fonts/NotoSans-Regular.ttf";
    private static final String FONT_LATIN_BOLD = "fonts/NotoSans-Bold.ttf";

    public byte[] renderPdf(String xhtml) {
        try (ByteArrayOutputStream os = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.useSVGDrawer(new BatikSVGDrawer());

            registerFont(builder, FONT_DEVA_REG, "Noto Sans Devanagari", 400);
            registerFont(builder, FONT_DEVA_BOLD, "Noto Sans Devanagari", 700);
            registerFont(builder, FONT_LATIN_REG, "Noto Sans", 400);
            registerFont(builder, FONT_LATIN_BOLD, "Noto Sans", 700);

            builder.withHtmlContent(xhtml, null);
            builder.toStream(os);
            builder.run();
            return os.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to render bilingual PDF report", e);
        }
    }

    private void registerFont(PdfRendererBuilder builder, String classpath, String family, int weight) throws IOException {
        byte[] bytes;
        try (InputStream is = new ClassPathResource(classpath).getInputStream()) {
            bytes = is.readAllBytes();
        }
        builder.useFont(() -> new ByteArrayInputStream(bytes), family, weight, PdfRendererBuilder.FontStyle.NORMAL, true);
    }
}

