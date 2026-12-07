package com.assessment.platform.report;

import com.assessment.platform.config.AppProperties;
import com.assessment.platform.domain.Result;
import com.assessment.platform.domain.Student;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Component
public class BilingualReportHtmlBuilder {

    private final ReportContentService contentService;
    private final SvgChartGenerator chartGenerator;
    private final AppProperties appProperties;

    public BilingualReportHtmlBuilder(
            ReportContentService contentService,
            SvgChartGenerator chartGenerator,
            AppProperties appProperties
    ) {
        this.contentService = contentService;
        this.chartGenerator = chartGenerator;
        this.appProperties = appProperties;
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
            .page { background:#ffffff; }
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

        if (appProperties.isPilotMode()) {
            html.append("<div class=\"sample\">").append(esc(c.path("pilotBanner").asText())).append("</div>\n");
        }

        JsonNode meta = c.path("meta");
        List<String> testsTaken = new ArrayList<>();
        if (personalityResult != null) testsTaken.add(meta.path("testPersonalityName").asText());
        if (tmtResult != null) testsTaken.add(meta.path("testTmtName").asText());
        String testsStr = testsTaken.isEmpty() ? "-" : String.join(", ", testsTaken);
        String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH));
        String langDisplay = meta.path("langNames").path(reportLangMode).asText(reportLangMode);

        html.append("<div class=\"cover\">\n");
        html.append("<div class=\"muted\">").append(esc(c.path("logoPlaceholder").asText())).append("</div>\n");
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

        // Section 3: Class Group Guidance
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

        String footerRight = appProperties.isPilotMode() ? c.path("footerPilotNote").asText() : c.path("footerStandardNote").asText();
        html.append("<div class=\"footer\"><table><tr><td>").append(esc(c.path("footerOrgPlaceholder").asText()))
                .append("</td><td style=\"text-align:right\">").append(esc(footerRight)).append("</td></tr></table></div>\n");
        html.append("</div>\n");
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
}

