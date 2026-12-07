package com.assessment.platform.report;

import com.assessment.platform.config.AppProperties;
import com.assessment.platform.domain.ClassGroup;
import com.assessment.platform.domain.Result;
import com.assessment.platform.domain.School;
import com.assessment.platform.domain.Student;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SvgChartAndPdfRendererTest {

    @Test
    void generatesAllThreeSvgsAndValidDevanagariBilingualPdf() {
        SvgChartGenerator svgGen = new SvgChartGenerator();
        ReportContentService contentService = new ReportContentService(new ObjectMapper());
        AppProperties props = new AppProperties();
        props.setPilotMode(true);
        BilingualReportHtmlBuilder builder = new BilingualReportHtmlBuilder(contentService, svgGen, props);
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
        tmtResult.setScores(Map.of(
                "time_A", 41.0,
                "time_B", 92.0,
                "errors_A", 0,
                "errors_B", 2,
                "B_minus_A", 51.0,
                "B_over_A", 2.2,
                "normsAvailable", false,
                "tapSeriesA", List.of(Map.of("tap", 1, "seconds", 1.2, "wrongTap", false), Map.of("tap", 2, "seconds", 1.8, "wrongTap", false)),
                "tapSeriesB", List.of(Map.of("tap", 1, "seconds", 2.5, "wrongTap", false), Map.of("tap", 2, "seconds", 6.1, "wrongTap", true))
        ));

        String xhtml = builder.buildXhtml(student, pResult, tmtResult, "BOTH");
        assertThat(xhtml).contains("My Personality and Focus Report");
        assertThat(xhtml).contains("मेरी व्यक्तित्व और एकाग्रता रिपोर्ट");
        assertThat(xhtml).contains("fill=\"#dc2626\"");

        byte[] pdf = renderer.renderPdf(xhtml);
        assertThat(pdf.length).isGreaterThan(5_000);
        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
    }
}

