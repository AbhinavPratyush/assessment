package com.assessment.platform.report;

import com.assessment.platform.config.AppProperties;
import com.assessment.platform.config.BrandingProperties;
import com.assessment.platform.domain.ClassGroup;
import com.assessment.platform.domain.Result;
import com.assessment.platform.domain.School;
import com.assessment.platform.domain.Student;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SvgChartAndPdfRendererTest {

    @Test
    void generatesAllThreeSvgsAndValidDevanagariBilingualPdfWithSwotAndImages() throws Exception {
        SvgChartGenerator svgGen = new SvgChartGenerator();
        ReportContentService contentService = new ReportContentService(new ObjectMapper());
        AppProperties props = new AppProperties();
        props.setPilotMode(true);
        BilingualReportHtmlBuilder builder = new BilingualReportHtmlBuilder(contentService, svgGen, new SwotGenerator(), props);
        PdfReportRenderer renderer = new PdfReportRenderer();

        School school = new School();
        school.setName("सैंपल पब्लिक स्कूल");
        ClassGroup cg = new ClassGroup();
        cg.setCode("STREAM_CHOICE");

        Student student = new Student();
        student.setFullName("Aarav Kumar");
        student.setClassLevel(9);
        student.setSection("B");
        student.setRollNo("23");
        student.setSchool(school);
        student.setClassGroup(cg);
        student.setPreferredLanguage("BOTH");

        Result pResult = new Result();
        pResult.setResultCode("ENFP");
        pResult.setScores(Map.of(
                "resultCode", "ENFP",
                "poleVotes", Map.of("E", 18, "I", 12, "S", 9, "N", 21, "T", 12, "F", 18, "J", 15, "P", 15),
                "dimensions", Map.of(
                        "EI", Map.of("pole1", "E", "pole2", "I", "winningPole", "E", "winningVotes", 18, "sharePct", 60.0, "band", "SLIGHT", "borderline", false),
                        "SN", Map.of("pole1", "S", "pole2", "N", "winningPole", "N", "winningVotes", 21, "sharePct", 70.0, "band", "CLEAR", "borderline", false),
                        "TF", Map.of("pole1", "T", "pole2", "F", "winningPole", "F", "winningVotes", 18, "sharePct", 60.0, "band", "SLIGHT", "borderline", false),
                        "JP", Map.of("pole1", "J", "pole2", "P", "winningPole", "P", "winningVotes", 15, "sharePct", 50.0, "band", "BALANCED", "borderline", true)
                )
        ));

        Result tmtResult = new Result();
        tmtResult.setResultCode("TMT_COMPLETE");
        tmtResult.setScores(Map.ofEntries(
                Map.entry("time_A", 41.0),
                Map.entry("time_B", 92.0),
                Map.entry("errors_A", 0),
                Map.entry("errors_B", 2),
                Map.entry("B_minus_A", 51.0),
                Map.entry("B_over_A", 2.2),
                Map.entry("completed_A", true),
                Map.entry("completed_B", true),
                Map.entry("normsAvailable", false),
                Map.entry("tapSeriesA", List.of(Map.of("tap", 1, "seconds", 1.2, "wrongTap", false), Map.of("tap", 2, "seconds", 1.8, "wrongTap", false))),
                Map.entry("tapSeriesB", List.of(Map.of("tap", 1, "seconds", 2.5, "wrongTap", false), Map.of("tap", 2, "seconds", 6.1, "wrongTap", true)))
        ));

        Path previewDir = Path.of("target/swot-preview");
        Files.createDirectories(previewDir);

        for (String mode : List.of("EN", "HI", "BOTH")) {
            student.setPreferredLanguage(mode);
            String xhtml = builder.buildXhtml(student, pResult, tmtResult, mode);
            byte[] pdf = renderer.renderPdf(xhtml);
            assertThat(pdf.length).isGreaterThan(5_000);
            assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");

            try (PDDocument doc = PDDocument.load(pdf)) {
                System.out.printf("BRANDED_PDF mode=%s pages=%d bytes=%d%n", mode, doc.getNumberOfPages(), pdf.length);
                String extracted = new PDFTextStripper().getText(doc);
                if ("EN".equals(mode) || "BOTH".equals(mode)) {
                    assertThat(extracted).contains("My Personality and Focus Report");
                    assertThat(extracted).contains("3. Your SWOT snapshot");
                    assertThat(extracted).contains("4. Thinking about your subject stream");
                    assertThat(extracted).contains("5. Trail Making Activity");
                    assertThat(extracted).doesNotContain("PILOT VERSION");
                    assertThat(extracted).doesNotContain("Pilot version");
                    int idx2 = extracted.indexOf("2. What this may mean for you");
                    int idx3 = extracted.indexOf("3. Your SWOT snapshot");
                    int idx4 = extracted.indexOf("4. Thinking about your subject stream");
                    int idx5 = extracted.indexOf("5. Trail Making Activity");
                    assertThat(idx2).isLessThan(idx3);
                    assertThat(idx3).isLessThan(idx4);
                    assertThat(idx4).isLessThan(idx5);
                }
                if ("HI".equals(mode) || "BOTH".equals(mode)) {
                    assertThat(extracted).contains("3.");
                    assertThat(extracted).contains("SWOT");
                    assertThat(extracted).contains("4.");
                    assertThat(extracted).contains("5.");
                    // Render Hindi & BOTH pages cleanly so visual PNGs can be inspected
                    PDFRenderer pdfRenderer = new PDFRenderer(doc);
                    for (int page = 0; page < doc.getNumberOfPages(); page++) {
                        BufferedImage img = pdfRenderer.renderImageWithDPI(page, 144);
                        ImageIO.write(img, "PNG", previewDir.resolve("report-" + mode.toLowerCase() + "-p" + (page + 1) + ".png").toFile());
                    }
                }
                if ("EN".equals(mode)) {
                    PDFRenderer pdfRenderer = new PDFRenderer(doc);
                    for (int page = 0; page < doc.getNumberOfPages(); page++) {
                        BufferedImage img = pdfRenderer.renderImageWithDPI(page, 144);
                        ImageIO.write(img, "PNG", previewDir.resolve("report-en-p" + (page + 1) + ".png").toFile());
                    }
                }
            }
        }

        // Graceful fallback when branding files are missing
        BrandingProperties missingProps = new BrandingProperties();
        missingProps.setOrgName("Test Org Placeholder");
        missingProps.setLogo("classpath:branding/non-existent.png");
        missingProps.setLogoSmall("classpath:branding/non-existent-small.png");
        missingProps.setWatermark("classpath:branding/non-existent-wm.png");
        BrandingAssetLoader missingLoader = new BrandingAssetLoader(new org.springframework.core.io.DefaultResourceLoader(), missingProps);
        BilingualReportHtmlBuilder fallbackBuilder = new BilingualReportHtmlBuilder(
                contentService, svgGen, new SwotGenerator(), props, missingProps, missingLoader
        );
        PdfReportRenderer fallbackRenderer = new PdfReportRenderer(missingLoader);
        String fallbackXhtml = fallbackBuilder.buildXhtml(student, pResult, tmtResult, "EN");
        assertThat(fallbackXhtml).contains("Test Org Placeholder").doesNotContain("branding://logo");
        byte[] fallbackPdf = fallbackRenderer.renderPdf(fallbackXhtml);
        assertThat(new String(fallbackPdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
    }
}
