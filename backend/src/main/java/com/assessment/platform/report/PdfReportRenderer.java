package com.assessment.platform.report;

import com.openhtmltopdf.extend.FSStream;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import com.openhtmltopdf.svgsupport.BatikSVGDrawer;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.*;
import java.util.Optional;

@Component
public class PdfReportRenderer {

    private static final String FONT_DEVA_REG = "fonts/NotoSansDevanagari-Regular.ttf";
    private static final String FONT_DEVA_BOLD = "fonts/NotoSansDevanagari-Bold.ttf";
    private static final String FONT_LATIN_REG = "fonts/NotoSans-Regular.ttf";
    private static final String FONT_LATIN_BOLD = "fonts/NotoSans-Bold.ttf";

    private final BrandingAssetLoader brandingAssetLoader;

    public PdfReportRenderer() {
        this(new BrandingAssetLoader());
    }

    @Autowired
    public PdfReportRenderer(BrandingAssetLoader brandingAssetLoader) {
        this.brandingAssetLoader = brandingAssetLoader;
    }

    public byte[] renderPdf(String xhtml) {
        try (ByteArrayOutputStream rawOs = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.useSVGDrawer(new BatikSVGDrawer());

            Optional<byte[]> logoBytes = brandingAssetLoader.loadLogo();
            Optional<byte[]> logoSmallBytes = brandingAssetLoader.loadLogoSmall();

            builder.useProtocolsStreamImplementation(uri -> {
                byte[] bytes = switch (uri) {
                    case "branding://logo" -> logoBytes.orElse(null);
                    case "branding://logo-small" -> logoSmallBytes.orElse(null);
                    default -> null;
                };
                if (bytes == null)
                    return null;
                return new FSStream() {
                    @Override
                    public InputStream getStream() {
                        return new ByteArrayInputStream(bytes);
                    }

                    @Override
                    public Reader getReader() {
                        return null;
                    }
                };
            }, "branding");

            registerFont(builder, FONT_DEVA_REG, "Noto Sans Devanagari", 400);
            registerFont(builder, FONT_DEVA_BOLD, "Noto Sans Devanagari", 700);
            registerFont(builder, FONT_LATIN_REG, "Noto Sans", 400);
            registerFont(builder, FONT_LATIN_BOLD, "Noto Sans", 700);

            builder.withHtmlContent(xhtml, null);
            builder.toStream(rawOs);
            builder.run();

            byte[] pdfBytes = rawOs.toByteArray();
            Optional<byte[]> watermarkBytes = brandingAssetLoader.loadWatermark();
            if (watermarkBytes.isEmpty()) {
                return pdfBytes;
            }
            return applyWatermarkBehindPages(pdfBytes, watermarkBytes.get());
        } catch (Exception e) {
            throw new IllegalStateException("Failed to render bilingual PDF report", e);
        }
    }

    private byte[] applyWatermarkBehindPages(byte[] pdfBytes, byte[] watermarkPng) throws IOException {
        try (PDDocument doc = PDDocument.load(pdfBytes);
                ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDImageXObject watermarkImg = PDImageXObject.createFromByteArray(doc, watermarkPng, "org-logo-watermark");
            float aspect = (float) watermarkImg.getHeight() / Math.max(1f, (float) watermarkImg.getWidth());

            for (PDPage page : doc.getPages()) {
                float pageW = page.getMediaBox().getWidth();
                float pageH = page.getMediaBox().getHeight();
                float targetW = pageW * 0.60f;
                float targetH = targetW * aspect;
                float x = (pageW - targetW) / 2f;
                float y = (pageH - targetH) / 2f;
                try (PDPageContentStream cs = new PDPageContentStream(
                        doc, page, PDPageContentStream.AppendMode.PREPEND, true, true)) {
                    cs.drawImage(watermarkImg, x, y, targetW, targetH);
                }
            }
            doc.save(out);
            return out.toByteArray();
        }
    }

    private void registerFont(PdfRendererBuilder builder, String classpath, String family, int weight)
            throws IOException {
        byte[] bytes;
        try (InputStream is = new ClassPathResource(classpath).getInputStream()) {
            bytes = is.readAllBytes();
        }
        builder.useFont(() -> new ByteArrayInputStream(bytes), family, weight, PdfRendererBuilder.FontStyle.NORMAL,
                true);
    }
}
