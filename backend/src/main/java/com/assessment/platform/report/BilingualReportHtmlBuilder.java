package com.assessment.platform.report;

import com.assessment.platform.config.AppProperties;
import com.assessment.platform.config.BrandingProperties;
import com.assessment.platform.domain.Result;
import com.assessment.platform.domain.Student;
import com.assessment.platform.report.SwotGenerator.SwotQuadrant;
import com.assessment.platform.report.SwotGenerator.SwotSnapshot;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Component
public class BilingualReportHtmlBuilder {

    private final ReportContentService contentService;
    private final SvgChartGenerator chartGenerator;
    private final SwotGenerator swotGenerator;
    private final AppProperties appProperties;
    private final BrandingProperties brandingProperties;
    private final BrandingAssetLoader brandingAssetLoader;

    public BilingualReportHtmlBuilder(
            ReportContentService contentService,
            SvgChartGenerator chartGenerator,
            AppProperties appProperties
    ) {
        this(contentService, chartGenerator, new SwotGenerator(), appProperties,
                new BrandingProperties(), new BrandingAssetLoader());
    }

    public BilingualReportHtmlBuilder(
            ReportContentService contentService,
            SvgChartGenerator chartGenerator,
            SwotGenerator swotGenerator,
            AppProperties appProperties
    ) {
        this(contentService, chartGenerator, swotGenerator, appProperties,
                new BrandingProperties(), new BrandingAssetLoader());
    }

    @Autowired
    public BilingualReportHtmlBuilder(
            ReportContentService contentService,
            SvgChartGenerator chartGenerator,
            SwotGenerator swotGenerator,
            AppProperties appProperties,
            BrandingProperties brandingProperties,
            BrandingAssetLoader brandingAssetLoader
    ) {
        this.contentService = contentService;
        this.chartGenerator = chartGenerator;
        this.swotGenerator = swotGenerator;
        this.appProperties = appProperties;
        this.brandingProperties = brandingProperties;
        this.brandingAssetLoader = brandingAssetLoader;
    }

    public String buildXhtml(Student student, Result personalityResult, Result tmtResult, String reportLanguage) {
        String langMode = reportLanguage == null ? "BOTH" : reportLanguage.toUpperCase(Locale.ROOT);
        boolean includeEn = "EN".equals(langMode) || "BOTH".equals(langMode);
        boolean includeHi = "HI".equals(langMode) || "BOTH".equals(langMode);

        StringBuilder html = new StringBuilder();
        html.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        html.append("<!DOCTYPE html PUBLIC \"-//W3C//DTD XHTML 1.0 Strict//EN\" \"http://www.w3.org/TR/xhtml1/DTD/xhtml1-strict.dtd\">\n");
        html.append("<html xmlns=\"http://www.w3.org/1999/xhtml\">\n<head>\n");
        html.append("<meta http-equiv=\"Content-Type\" content=\"text/html; charset=UTF-8\" />\n");
        html.append("<title>Assessment Report</title>\n");
        html.append("<style type=\"text/css\">\n");
        html.append("""
            @page { size: A4; margin: 14mm 15mm; }
            body { margin:0; color:#1f2937; font-family:'Noto Sans Devanagari','Noto Sans',sans-serif; font-size:13px; line-height:1.55; }
            .page { background:transparent; }
            .page-hi { page-break-before: always; }
            h1 { font-size:24px; margin:4px 0; color:#4f46e5; }
            h2 { font-size:17px; margin:20px 0 8px; color:#4f46e5; border-bottom:2px solid #eef2ff; padding-bottom:4px; }
            h3 { font-size:14px; margin:12px 0 4px; color:#1f2937; }
            .muted { color:#6b7280; font-size:12px; }
            .sample { background:#fef3c7; border:1px solid #fcd34d; padding:8px 12px; border-radius:6px; font-size:12px; margin-bottom:14px; }
            .cover { text-align:center; padding:24px 0 18px; }
            .cover .big { font-size:28px; font-weight:700; color:#4f46e5; margin:4px 0; }
            .meta-table { width:100%; border-collapse:collapse; margin:14px auto 0; font-size:12.5px; }
            .meta-table td { border:1px solid #e5e7eb; padding:6px 10px; width:50%; text-align:left; vertical-align:top; }
            .meta-label { color:#6b7280; font-size:11px; display:block; }
            .code { font-size:34px; letter-spacing:6px; font-weight:700; color:#4f46e5; text-align:center; margin:8px 0 4px; }
            .bar-row { margin:10px 0; }
            .bar-labels-table { width:100%; border-collapse:collapse; font-size:12px; margin-bottom:3px; }
            .bar-labels-table td { border:none; padding:0; }
            .bar { height:12px; background:#eef2ff; border-radius:6px; width:100%; position:relative; }
            .bar-fill { height:12px; background:#4f46e5; border-radius:6px; }
            .box { background:#eef2ff; border-radius:6px; padding:10px 14px; margin:10px 0; }
            .warn { background:#fff7ed; border:1px solid #fdba74; border-radius:6px; padding:8px 12px; font-size:12px; margin-top:12px; }
            ul { margin:6px 0 6px 18px; padding:0; }
            li { margin-bottom:3px; }
            table.data { border-collapse:collapse; width:100%; font-size:12.5px; margin:8px 0; }
            table.data th, table.data td { border:1px solid #e5e7eb; padding:6px 8px; text-align:left; }
            table.data th { background:#eef2ff; }
            .fig { margin:12px 0; page-break-inside:avoid; }
            .figtitle { font-size:12.5px; font-weight:700; margin-bottom:4px; color:#1f2937; }
            .figcap { font-size:11.5px; color:#6b7280; margin-top:4px; }
            .placeholder { font-style:italic; border:1px dashed #e5e7eb; border-radius:6px; padding:5px 8px; margin-top:6px; }
            .footer { margin-top:20px; border-top:1px solid #e5e7eb; padding-top:8px; font-size:11px; color:#6b7280; }
            .footer table { width:100%; border-collapse:collapse; }
            .footer td { border:none; padding:0; }
            .swot-wrap { page-break-inside:avoid; margin:6px 0; }
            .swot-table { width:100%; border-collapse:separate; border-spacing:8px; table-layout:fixed; margin:6px 0; }
            .swot-table tr { page-break-inside:avoid; }
            .swot-cell { width:50%; vertical-align:top; border:1px solid #e5e7eb; border-radius:8px; padding:9px 12px; page-break-inside:avoid; }
            .swot-cell h3 { margin:0 0 2px; font-size:13.5px; }
            .swot-sub { font-size:11px; color:#6b7280; margin:0 0 4px; }
            .swot-cell ul { margin:4px 0 2px 16px; padding:0; }
            .swot-cell li { margin:2px 0; font-size:11.5px; }
            .swot-s { background:#ecfdf5; border-color:#a7f3d0; } .swot-s h3 { color:#047857; }
            .swot-w { background:#fff7ed; border-color:#fed7aa; } .swot-w h3 { color:#c2410c; }
            .swot-o { background:#eef2ff; border-color:#c7d2fe; } .swot-o h3 { color:#4338ca; }
            .swot-t { background:#fef2f2; border-color:#fecaca; } .swot-t h3 { color:#b91c1c; }
            """);
        html.append("</style>\n</head>\n<body>\n");

        if (includeEn) {
            appendLanguageSection(html, "en", false, student, personalityResult, tmtResult, langMode);
        }
        if (includeHi) {
            appendLanguageSection(html, "hi", includeEn, student, personalityResult, tmtResult, langMode);
        }

        html.append("</body>\n</html>");
        return html.toString();
    }

    @SuppressWarnings("unchecked")
    private void appendLanguageSection(
            StringBuilder html,
            String lang,
            boolean pageBreakBefore,
            Student student,
            Result personalityResult,
            Result tmtResult,
            String reportLangMode
    ) {
        JsonNode c = contentService.getContent(lang);
        String pageCls = pageBreakBefore ? "page page-hi" : "page";
        html.append("<div class=\"").append(pageCls).append("\" lang=\"").append(lang).append("\">\n");

        JsonNode meta = c.path("meta");
        List<String> testsTaken = new ArrayList<>();
        if (personalityResult != null) testsTaken.add(meta.path("testPersonalityName").asText());
        if (tmtResult != null) testsTaken.add(meta.path("testTmtName").asText());
        String testsStr = testsTaken.isEmpty() ? "-" : String.join(", ", testsTaken);
        String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH));
        String langDisplay = meta.path("langNames").path(reportLangMode).asText(reportLangMode);

        html.append("<div class=\"cover\">\n");
        if (brandingAssetLoader.loadLogo().isPresent()) {
            html.append("<div style=\"margin-bottom:8px;\"><img src=\"branding://logo\" alt=\"Organisation logo\" style=\"height:120px;width:auto;\" /></div>\n");
        }
        html.append("<h1>").append(esc(c.path("title").asText())).append("</h1>\n");
        html.append("<div class=\"big\">").append(esc(student.getFullName())).append("</div>\n");
        html.append("<table class=\"meta-table\">\n");
        html.append("<tr><td><span class=\"meta-label\">").append(esc(meta.path("classLabel").asText())).append("</span>")
                .append(student.getClassLevel()).append(" - ").append(esc(student.getSection())).append("</td>");
        html.append("<td><span class=\"meta-label\">").append(esc(meta.path("rollLabel").asText())).append("</span>")
                .append(esc(student.getRollNo())).append("</td></tr>\n");
        html.append("<tr><td><span class=\"meta-label\">").append(esc(meta.path("schoolLabel").asText())).append("</span>")
                .append(esc(student.getSchool().getName())).append("</td>");
        html.append("<td><span class=\"meta-label\">").append(esc(meta.path("dateLabel").asText())).append("</span>")
                .append(esc(dateStr)).append("</td></tr>\n");
        html.append("<tr><td><span class=\"meta-label\">").append(esc(meta.path("testsLabel").asText())).append("</span>")
                .append(esc(testsStr)).append("</td>");
        html.append("<td><span class=\"meta-label\">").append(esc(meta.path("languageLabel").asText())).append("</span>")
                .append(esc(langDisplay)).append("</td></tr>\n");
        html.append("</table>\n</div>\n");

        // Section 1 & 2: Personality Preferences
        JsonNode s1 = c.path("section1");
        html.append("<h2>").append(esc(s1.path("heading").asText())).append("</h2>\n");
        html.append("<p class=\"muted\">").append(esc(s1.path("intro").asText())).append("</p>\n");

        if (personalityResult == null) {
            html.append("<div class=\"box\">").append(esc(s1.path("pendingNote").asText())).append("</div>\n");
        } else {
            Map<String, Object> scores = personalityResult.getScores();
            String code = String.valueOf(scores.getOrDefault("resultCode", personalityResult.getResultCode()));
            String spacedCode = String.join(" ", code.split(""));
            JsonNode typeInfo = c.path("types").path(code);

            html.append("<div class=\"code\">").append(esc(spacedCode)).append("</div>\n");
            html.append("<p style=\"text-align:center;margin-top:0\"><b>").append(esc(typeInfo.path("styleName").asText()))
                    .append("</b> - ").append(esc(typeInfo.path("tagline").asText())).append("</p>\n");

            Map<String, Integer> poleVotes = (Map<String, Integer>) scores.get("poleVotes");
            Map<String, Map<String, Object>> dims = (Map<String, Map<String, Object>>) scores.get("dimensions");
            JsonNode polesJson = s1.path("poles");
            JsonNode bandsJson = s1.path("bands");

            for (String dimKey : List.of("EI", "SN", "TF", "JP")) {
                Map<String, Object> d = dims.get(dimKey);
                String p1 = String.valueOf(d.get("pole1"));
                String p2 = String.valueOf(d.get("pole2"));
                String winPole = String.valueOf(d.get("winningPole"));
                int winVotes = ((Number) d.get("winningVotes")).intValue();
                int shareInt = (int) Math.round(((Number) d.get("sharePct")).doubleValue());
                String band = String.valueOf(d.get("band"));
                boolean borderline = Boolean.TRUE.equals(d.get("borderline"));
                boolean rightSide = winPole.equals(p2);

                String leftLabel = polesJson.path(p1).asText() + " (" + p1 + ")";
                String rightLabel = polesJson.path(p2).asText() + " (" + p2 + ")";
                String winName = polesJson.path(winPole).asText();
                String bandText = bandsJson.path(band).asText(band);
                String summary = borderline
                        ? s1.path("balancedSuffix").asText().replace("{{pole}}", winName)
                        : String.format("%d%% %s (%s %d) - %s", shareInt, winName, s1.path("of30").asText(), winVotes, bandText);

                html.append("<div class=\"bar-row\">");
                html.append("<table class=\"bar-labels-table\"><tr><td>").append(esc(leftLabel))
                        .append("</td><td style=\"text-align:right\">").append(esc(rightLabel)).append("</td></tr></table>");
                html.append("<div class=\"bar\"><div class=\"bar-fill\" style=\"width:").append(shareInt).append("%;")
                        .append(rightSide ? "margin-left:" + (100 - shareInt) + "%;" : "").append("\"></div></div>");
                html.append("<div class=\"muted\" style=\"text-align:center\">").append(esc(summary)).append("</div>");
                html.append("</div>\n");
            }

            Map<String, String> poleLabels = new LinkedHashMap<>();
            for (String p : List.of("E", "N", "F", "P", "I", "S", "T", "J")) {
                poleLabels.put(p, polesJson.path(p).asText(p));
            }
            String fig1Title = s1.path("fig1Title").asText();
            html.append("<div class=\"fig\"><div class=\"figtitle\">").append(esc(fig1Title)).append("</div>");
            html.append(chartGenerator.buildRadarChartSvg(poleVotes, poleLabels, fig1Title));
            html.append("</div>\n");

            JsonNode s2 = c.path("section2");
            html.append("<h2>").append(esc(s2.path("heading").asText())).append("</h2>\n");
            appendListSection(html, s2.path("strengthsTitle").asText(), typeInfo.path("strengths"), false);
            appendListSection(html, s2.path("growthTitle").asText(), typeInfo.path("growth"), false);
            appendListSection(html, s2.path("studyHabitsTitle").asText(), typeInfo.path("studyHabits"), true);
        }

        // Section 3: SWOT Snapshot
        SwotSnapshot swot = swotGenerator.generate(c.path("swot"), student, personalityResult, tmtResult);
        appendSwotSection(html, swot);

        // Section 4: Class Group Guidance
        JsonNode s3 = c.path("section3");
        String groupCode = student.getClassGroup().getCode();
        if ("STREAM_CHOSEN".equals(groupCode)) {
            String streamName = student.getStream() == null ? "General" : student.getStream();
            html.append("<h2>").append(esc(s3.path("streamChosenHeading").asText().replace("{{stream}}", streamName))).append("</h2>\n");
            html.append("<p class=\"muted\">").append(esc(s3.path("streamChosenNote").asText().replace("{{classLevel}}", String.valueOf(student.getClassLevel())))).append("</p>\n");
            JsonNode streamData = s3.path("streamChosenByStream").path(streamName);
            if (streamData.isMissingNode()) {
                streamData = s3.path("streamChosenByStream").path("SCIENCE_PCM");
            }
            appendListSection(html, "Pathways", streamData.path("pathways"), false);
            appendListSection(html, s2TitleOrDefault(lang), streamData.path("examHabits"), true);
        } else {
            html.append("<h2>").append(esc(s3.path("streamChoiceHeading").asText().replace("{{classLevel}}", String.valueOf(student.getClassLevel())))).append("</h2>\n");
            html.append("<p class=\"muted\">").append(esc(s3.path("streamChoiceNote").asText())).append("</p>\n");
            html.append("<table class=\"data\"><tr><th>").append(esc(s3.path("directionHeader").asText()))
                    .append("</th><th>").append(esc(s3.path("fitHeader").asText())).append("</th></tr>\n");
            for (JsonNode row : s3.path("streamChoiceRows")) {
                html.append("<tr><td><b>").append(esc(row.path("direction").asText())).append("</b></td><td>")
                        .append(esc(row.path("fit").asText())).append("</td></tr>\n");
            }
            html.append("</table>\n");
            appendListSection(html, s3.path("actionHeader").asText(), s3.path("streamChoiceActions"), false);
        }

        // Section 4: Trail Making Activity
        JsonNode s4 = c.path("section4");
        html.append("<h2>").append(esc(s4.path("heading").asText())).append("</h2>\n");
        html.append("<p class=\"muted\">").append(esc(s4.path("intro").asText())).append("</p>\n");

        if (tmtResult == null) {
            html.append("<div class=\"box\">").append(esc(s4.path("pendingNote").asText())).append("</div>\n");
        } else {
            Map<String, Object> tmt = tmtResult.getScores();
            double timeA = ((Number) tmt.getOrDefault("time_A", 0)).doubleValue();
            double timeB = ((Number) tmt.getOrDefault("time_B", 0)).doubleValue();
            double bMinusA = ((Number) tmt.getOrDefault("B_minus_A", 0)).doubleValue();
            double bOverA = ((Number) tmt.getOrDefault("B_over_A", 0)).doubleValue();
            int errA = ((Number) tmt.getOrDefault("errors_A", 0)).intValue();
            int errB = ((Number) tmt.getOrDefault("errors_B", 0)).intValue();
            boolean normsAvailable = Boolean.TRUE.equals(tmt.get("normsAvailable"));

            html.append("<table class=\"data\"><tr><th></th><th>").append(esc(s4.path("colTime").asText()))
                    .append("</th><th>").append(esc(s4.path("colWrong").asText())).append("</th></tr>\n");
            html.append("<tr><td>").append(esc(s4.path("partARow").asText())).append("</td><td>")
                    .append(String.format(Locale.US, "%.1f %s", timeA, esc(s4.path("secondsUnit").asText()))).append("</td><td>").append(errA).append("</td></tr>\n");
            html.append("<tr><td>").append(esc(s4.path("partBRow").asText())).append("</td><td>")
                    .append(String.format(Locale.US, "%.1f %s", timeB, esc(s4.path("secondsUnit").asText()))).append("</td><td>").append(errB).append("</td></tr>\n");
            html.append("<tr><td>").append(esc(s4.path("bMinusARow").asText())).append("</td><td>")
                    .append(String.format(Locale.US, "%.1f %s", bMinusA, esc(s4.path("secondsUnit").asText()))).append("</td><td></td></tr>\n");
            html.append("</table>\n");

            String fig2Title = s4.path("fig2Title").asText();
            html.append("<div class=\"fig\"><div class=\"figtitle\">").append(esc(fig2Title)).append("</div>");
            html.append(chartGenerator.buildTmtBarsSvg(
                    timeA, timeB, errA, errB,
                    s4.path("partALabel").asText(), s4.path("partBLabel").asText(),
                    s4.path("secondsShort").asText(), s4.path("wrongTapsSuffix").asText(), fig2Title
            ));
            html.append("<div class=\"figcap\">").append(esc(s4.path("fig2RatioNote").asText().replace("{{ratio}}", String.format(Locale.US, "%.1f", bOverA)))).append("</div>");

            if (normsAvailable) {
                String bandKey = String.valueOf(tmt.getOrDefault("normBand", "TYPICAL"));
                String bandDesc = s4.path("normsBands").path(bandKey).asText(bandKey);
                String readyTitle = s4.path("normsReadyTitle").asText()
                        .replace("{{age}}", String.valueOf(tmt.getOrDefault("ageYears", "")))
                        .replace("{{n}}", String.valueOf(tmt.getOrDefault("normSampleN", "")));
                html.append("<div class=\"box\"><b>").append(esc(readyTitle)).append("</b> ").append(esc(bandDesc)).append("</div>");
            } else {
                html.append("<div class=\"figcap placeholder\">").append(esc(s4.path("normsPlaceholder").asText())).append("</div>");
                html.append("<div class=\"warn\"><b>").append(esc(s4.path("normsMissingTitle").asText())).append("</b> ")
                        .append(esc(s4.path("normsMissingBody").asText())).append("</div>");
            }
            html.append("</div>\n");

            List<Map<String, Object>> seriesA = (List<Map<String, Object>>) tmt.getOrDefault("tapSeriesA", List.of());
            List<Map<String, Object>> seriesB = (List<Map<String, Object>>) tmt.getOrDefault("tapSeriesB", List.of());
            String fig3Title = s4.path("fig3Title").asText();
            html.append("<div class=\"fig\"><div class=\"figtitle\">").append(esc(fig3Title)).append("</div>");
            html.append(chartGenerator.buildTmtTapLineSvg(
                    seriesA, seriesB, s4.path("partALabel").asText(), s4.path("partBLabel").asText(),
                    s4.path("tapNumberAxis").asText(), fig3Title
            ));
            html.append("</div>\n");

            html.append("<h3>").append(esc(s4.path("whatThisTellsTitle").asText())).append("</h3>\n");
            html.append("<p>").append(esc(s4.path("whatThisTellsBody").asText())).append("</p>\n");
            appendListSection(html, s4.path("tipsTitle").asText(), s4.path("tips"), false);
        }

        JsonNode disc = c.path("disclaimer");
        html.append("<div class=\"warn\"><b>").append(esc(disc.path("title").asText())).append("</b> ")
                .append(esc(disc.path("body").asText())).append("</div>\n");

        String footerRight = c.path("footerStandardNote").asText();
        String orgName = brandingProperties.getOrgName();
        String footerLogoHtml = brandingAssetLoader.loadLogoSmall().isPresent()
                ? "<img src=\"branding://logo-small\" alt=\"Organisation logo\" style=\"height:18px;width:auto;vertical-align:middle;margin-right:6px;\" />"
                : "";
        html.append("<div class=\"footer\"><table><tr><td>")
                .append(footerLogoHtml)
                .append("<span style=\"vertical-align:middle;\">").append(esc(orgName)).append("</span>")
                .append("</td><td style=\"text-align:right;vertical-align:middle;\">").append(esc(footerRight)).append("</td></tr></table></div>\n");
        html.append("</div>\n");
    }

    private void appendSwotSection(StringBuilder html, SwotSnapshot swot) {
        html.append("<div class=\"swot-wrap\">\n");
        html.append("<h2>").append(esc(swot.heading())).append("</h2>\n");
        html.append("<p class=\"muted\">").append(esc(swot.intro())).append("</p>\n");
        html.append("<table class=\"swot-table\">\n");
        html.append("<tr>\n");
        appendSwotCell(html, "swot-s", swot.strengths());
        appendSwotCell(html, "swot-w", swot.weaknesses());
        html.append("</tr>\n<tr>\n");
        appendSwotCell(html, "swot-o", swot.opportunities());
        appendSwotCell(html, "swot-t", swot.threats());
        html.append("</tr>\n</table>\n");
        html.append("</div>\n");
    }

    private void appendSwotCell(StringBuilder html, String cls, SwotQuadrant q) {
        html.append("<td class=\"swot-cell ").append(cls).append("\">");
        html.append("<h3>").append(esc(q.title())).append("</h3>");
        html.append("<p class=\"swot-sub\">").append(esc(q.subtitle())).append("</p>");
        html.append("<ul>");
        for (String bullet : q.bullets()) {
            html.append("<li>").append(esc(bullet)).append("</li>");
        }
        html.append("</ul></td>\n");
    }

    private String s2TitleOrDefault(String lang) {
        return "hi".equalsIgnoreCase(lang) ? "परीक्षा तैयारी की आदतें" : "Exam preparation habits";
    }

    private void appendListSection(StringBuilder html, String heading, JsonNode items, boolean boxed) {
        html.append("<h3>").append(esc(heading)).append("</h3>\n");
        if (boxed) html.append("<div class=\"box\">\n");
        html.append("<ul>\n");
        if (items != null && items.isArray()) {
            for (JsonNode item : items) {
                html.append("<li>").append(esc(item.asText())).append("</li>\n");
            }
        }
        html.append("</ul>\n");
        if (boxed) html.append("</div>\n");
    }

    private String esc(String s) {
        return SvgChartGenerator.esc(s);
    }

    public record ScaleBarDto(String leftLabel, String rightLabel, int sharePct, boolean rightSide, String summaryText) {}
    public record StreamRowDto(String direction, String fit) {}
    public record LanguageSummaryDto(
            String lang,
            String title,
            String section1Heading,
            String section1Intro,
            String personalityPendingNote,
            String typeCode,
            String styleName,
            String tagline,
            List<ScaleBarDto> scaleBars,
            String section2Heading,
            String strengthsTitle,
            List<String> section2Strengths,
            String growthTitle,
            List<String> section2Growth,
            String studyHabitsTitle,
            List<String> studyHabits,
            SwotSnapshot section3Swot,
            String section4Heading,
            String section4Note,
            boolean streamChosenMode,
            String directionHeader,
            String fitHeader,
            List<StreamRowDto> streamChoiceRows,
            String actionHeader,
            List<String> streamChoiceActions,
            List<String> streamChosenPathways,
            String streamChosenHabitsTitle,
            List<String> streamChosenHabits,
            String section5Heading,
            String section5Intro,
            String tmtPendingNote,
            Double timeA,
            Double timeB,
            Double bMinusA,
            Integer errorsA,
            Integer errorsB,
            String tmtWhatThisTellsTitle,
            String tmtWhatThisTellsBody
    ) {}

    public List<LanguageSummaryDto> buildOnScreenSummary(
            Student student,
            Result personalityResult,
            Result tmtResult,
            String reportLanguage
    ) {
        String langMode = reportLanguage == null ? "BOTH" : reportLanguage.toUpperCase(Locale.ROOT);
        List<LanguageSummaryDto> sections = new ArrayList<>();
        if ("EN".equals(langMode) || "BOTH".equals(langMode)) {
            sections.add(buildSingleLanguageSummary("en", student, personalityResult, tmtResult));
        }
        if ("HI".equals(langMode) || "BOTH".equals(langMode)) {
            sections.add(buildSingleLanguageSummary("hi", student, personalityResult, tmtResult));
        }
        return sections;
    }

    @SuppressWarnings("unchecked")
    private LanguageSummaryDto buildSingleLanguageSummary(
            String lang,
            Student student,
            Result personalityResult,
            Result tmtResult
    ) {
        JsonNode c = contentService.getContent(lang);
        JsonNode s1 = c.path("section1");
        JsonNode s2 = c.path("section2");
        JsonNode s3 = c.path("section3");
        JsonNode s4 = c.path("section4");

        String typeCode = null;
        String styleName = null;
        String tagline = null;
        List<ScaleBarDto> bars = new ArrayList<>();
        List<String> sec2Strengths = List.of();
        List<String> sec2Growth = List.of();
        List<String> sec2Habits = List.of();

        if (personalityResult != null && personalityResult.getScores() != null) {
            Map<String, Object> scores = personalityResult.getScores();
            typeCode = String.valueOf(scores.getOrDefault("resultCode", personalityResult.getResultCode()));
            JsonNode typeInfo = c.path("types").path(typeCode);
            styleName = typeInfo.path("styleName").asText("");
            tagline = typeInfo.path("tagline").asText("");
            sec2Strengths = toStringList(typeInfo.path("strengths"));
            sec2Growth = toStringList(typeInfo.path("growth"));
            sec2Habits = toStringList(typeInfo.path("studyHabits"));

            Map<String, Map<String, Object>> dims = (Map<String, Map<String, Object>>) scores.get("dimensions");
            JsonNode polesJson = s1.path("poles");
            JsonNode bandsJson = s1.path("bands");
            if (dims != null) {
                for (String dimKey : List.of("EI", "SN", "TF", "JP")) {
                    Map<String, Object> d = dims.get(dimKey);
                    if (d == null) continue;
                    String p1 = String.valueOf(d.get("pole1"));
                    String p2 = String.valueOf(d.get("pole2"));
                    String winPole = String.valueOf(d.get("winningPole"));
                    int winVotes = ((Number) d.get("winningVotes")).intValue();
                    int shareInt = (int) Math.round(((Number) d.get("sharePct")).doubleValue());
                    String band = String.valueOf(d.get("band"));
                    boolean borderline = Boolean.TRUE.equals(d.get("borderline"));
                    String winName = polesJson.path(winPole).asText();
                    String summary = borderline
                            ? s1.path("balancedSuffix").asText().replace("{{pole}}", winName)
                            : String.format("%d%% %s (%s %d) - %s", shareInt, winName, s1.path("of30").asText(), winVotes, bandsJson.path(band).asText(band));
                    bars.add(new ScaleBarDto(
                            polesJson.path(p1).asText() + " (" + p1 + ")",
                            polesJson.path(p2).asText() + " (" + p2 + ")",
                            shareInt,
                            winPole.equals(p2),
                            summary
                    ));
                }
            }
        }

        SwotSnapshot swot = swotGenerator.generate(c.path("swot"), student, personalityResult, tmtResult);

        String groupCode = (student != null && student.getClassGroup() != null)
                ? student.getClassGroup().getCode()
                : (student != null && student.getClassLevel() >= 11 ? "STREAM_CHOSEN" : "STREAM_CHOICE");
        boolean chosenMode = "STREAM_CHOSEN".equals(groupCode);
        String streamHeading;
        String streamNote;
        List<StreamRowDto> rows = List.of();
        List<String> actions = List.of();
        List<String> pathways = List.of();
        List<String> examHabits = List.of();
        if (chosenMode) {
            String streamName = (student != null && student.getStream() != null) ? student.getStream() : "GENERAL";
            streamHeading = s3.path("streamChosenHeading").asText().replace("{{stream}}", streamName);
            streamNote = s3.path("streamChosenNote").asText()
                    .replace("{{classLevel}}", String.valueOf(student != null ? student.getClassLevel() : 11));
            JsonNode streamData = s3.path("streamChosenByStream").path(streamName);
            if (streamData.isMissingNode()) {
                streamData = s3.path("streamChosenByStream").path("SCIENCE_PCM");
            }
            pathways = toStringList(streamData.path("pathways"));
            examHabits = toStringList(streamData.path("examHabits"));
        } else {
            streamHeading = s3.path("streamChoiceHeading").asText()
                    .replace("{{classLevel}}", String.valueOf(student != null ? student.getClassLevel() : 9));
            streamNote = s3.path("streamChoiceNote").asText();
            List<StreamRowDto> rList = new ArrayList<>();
            for (JsonNode row : s3.path("streamChoiceRows")) {
                rList.add(new StreamRowDto(row.path("direction").asText(), row.path("fit").asText()));
            }
            rows = rList;
            actions = toStringList(s3.path("streamChoiceActions"));
        }

        Double timeA = null;
        Double timeB = null;
        Double bMinusA = null;
        Integer errA = null;
        Integer errB = null;
        if (tmtResult != null && tmtResult.getScores() != null) {
            Map<String, Object> tmt = tmtResult.getScores();
            timeA = ((Number) tmt.getOrDefault("time_A", 0)).doubleValue();
            timeB = ((Number) tmt.getOrDefault("time_B", 0)).doubleValue();
            bMinusA = ((Number) tmt.getOrDefault("B_minus_A", 0)).doubleValue();
            errA = ((Number) tmt.getOrDefault("errors_A", 0)).intValue();
            errB = ((Number) tmt.getOrDefault("errors_B", 0)).intValue();
        }

        return new LanguageSummaryDto(
                lang,
                c.path("title").asText(),
                s1.path("heading").asText(),
                s1.path("intro").asText(),
                s1.path("pendingNote").asText(),
                typeCode,
                styleName,
                tagline,
                bars,
                s2.path("heading").asText(),
                s2.path("strengthsTitle").asText(),
                sec2Strengths,
                s2.path("growthTitle").asText(),
                sec2Growth,
                s2.path("studyHabitsTitle").asText(),
                sec2Habits,
                swot,
                streamHeading,
                streamNote,
                chosenMode,
                s3.path("directionHeader").asText(),
                s3.path("fitHeader").asText(),
                rows,
                s3.path("actionHeader").asText(),
                actions,
                pathways,
                s2TitleOrDefault(lang),
                examHabits,
                s4.path("heading").asText(),
                s4.path("intro").asText(),
                s4.path("pendingNote").asText(),
                timeA,
                timeB,
                bMinusA,
                errA,
                errB,
                s4.path("whatThisTellsTitle").asText(),
                s4.path("whatThisTellsBody").asText()
        );
    }

    private List<String> toStringList(JsonNode arrayNode) {
        List<String> out = new ArrayList<>();
        if (arrayNode != null && arrayNode.isArray()) {
            for (JsonNode n : arrayNode) {
                out.add(n.asText(""));
            }
        }
        return out;
    }
}

