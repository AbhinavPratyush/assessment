package com.assessment.platform.report;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class SvgChartGenerator {

    private static final String FONT_FAMILY = "'Noto Sans Devanagari','Noto Sans','Segoe UI',Arial,sans-serif";
    private static final List<String> RADAR_ORDER = List.of("E", "N", "F", "P", "I", "S", "T", "J");

    public String buildRadarChartSvg(Map<String, Integer> poleVotes, Map<String, String> poleLabels, String ariaLabel) {
        double cx = 280.0;
        double cy = 190.0;
        double maxR = 120.0;

        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.US,
                "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 560 390\" width=\"100%%\" role=\"img\" aria-label=\"%s\" font-family=\"%s\">",
                esc(ariaLabel), FONT_FAMILY));

        // 4 concentric octagons (25%, 50%, 75%, 100%)
        for (int ring = 1; ring <= 4; ring++) {
            double r = maxR * (ring / 4.0);
            StringBuilder pts = new StringBuilder();
            for (int i = 0; i < 8; i++) {
                double angle = Math.toRadians(-90.0 + i * 45.0);
                double px = cx + r * Math.cos(angle);
                double py = cy + r * Math.sin(angle);
                if (i > 0) pts.append(' ');
                pts.append(fmt(px)).append(',').append(fmt(py));
            }
            sb.append(String.format(Locale.US,
                    "<polygon points=\"%s\" fill=\"none\" stroke=\"#e5e7eb\" stroke-width=\"1\"/>", pts));
        }

        StringBuilder polyPts = new StringBuilder();
        StringBuilder dots = new StringBuilder();

        for (int i = 0; i < 8; i++) {
            String pole = RADAR_ORDER.get(i);
            int votes = poleVotes.getOrDefault(pole, 0);
            int pct = (int) Math.round((votes * 100.0) / 30.0);
            double ratio = Math.max(0.0, Math.min(1.0, votes / 30.0));
            double angle = Math.toRadians(-90.0 + i * 45.0);
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);

            double axisX = cx + maxR * cos;
            double axisY = cy + maxR * sin;
            sb.append(String.format(Locale.US,
                    "<line x1=\"%s\" y1=\"%s\" x2=\"%s\" y2=\"%s\" stroke=\"#e5e7eb\"/>",
                    fmt(cx), fmt(cy), fmt(axisX), fmt(axisY)));

            double labelR = maxR + 34.0;
            double lx = cx + labelR * cos;
            double ly = cy + labelR * sin + 4.0;
            String anchor = Math.abs(cos) < 0.2 ? "middle" : (cos > 0 ? "start" : "end");
            String label = pole + " " + poleLabels.getOrDefault(pole, pole);
            sb.append(String.format(Locale.US,
                    "<text x=\"%s\" y=\"%s\" text-anchor=\"%s\" font-size=\"13\" fill=\"#1f2937\">%s</text>",
                    fmt(lx), fmt(ly), anchor, esc(label)));
            sb.append(String.format(Locale.US,
                    "<text x=\"%s\" y=\"%s\" text-anchor=\"%s\" font-size=\"12\" fill=\"#6b7280\">%d%%</text>",
                    fmt(lx), fmt(ly + 14.0), anchor, pct));

            double vx = cx + (maxR * ratio) * cos;
            double vy = cy + (maxR * ratio) * sin;
            if (i > 0) polyPts.append(' ');
            polyPts.append(fmt(vx)).append(',').append(fmt(vy));
            dots.append(String.format(Locale.US, "<circle cx=\"%s\" cy=\"%s\" r=\"4\" fill=\"#4f46e5\"/>", fmt(vx), fmt(vy)));
        }

        sb.append(String.format(Locale.US,
                "<polygon points=\"%s\" fill=\"#4f46e5\" fill-opacity=\"0.25\" stroke=\"#4f46e5\" stroke-width=\"2\"/>",
                polyPts));
        sb.append(dots);
        sb.append("</svg>");
        return sb.toString();
    }

    public String buildTmtBarsSvg(
            double timeA,
            double timeB,
            int errorsA,
            int errorsB,
            String partALabel,
            String partBLabel,
            String secShort,
            String wrongSuffix,
            String ariaLabel
    ) {
        double maxScale = Math.max(100.0, Math.max(timeA, timeB) * 1.15);
        double trackWidth = 400.0;
        double widthA = Math.max(6.0, Math.min(trackWidth, (timeA / maxScale) * trackWidth));
        double widthB = Math.max(6.0, Math.min(trackWidth, (timeB / maxScale) * trackWidth));

        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.US,
                "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 560 150\" width=\"100%%\" role=\"img\" aria-label=\"%s\" font-family=\"%s\">",
                esc(ariaLabel), FONT_FAMILY));

        sb.append(String.format(Locale.US,
                "<text x=\"0\" y=\"39\" font-size=\"14\" fill=\"#1f2937\">%s</text>" +
                        "<rect x=\"80\" y=\"20\" width=\"400\" height=\"28\" rx=\"6\" fill=\"#eef2ff\"/>" +
                        "<rect x=\"80\" y=\"20\" width=\"%s\" height=\"28\" rx=\"6\" fill=\"#0d9488\"/>" +
                        "<text x=\"%s\" y=\"39\" font-size=\"14\" fill=\"#1f2937\">%s %s</text>" +
                        "<text x=\"80\" y=\"64\" font-size=\"12\" fill=\"#6b7280\">%d %s</text>",
                esc(partALabel), fmt(widthA), fmt(80.0 + widthA + 8.0), fmt1(timeA), esc(secShort), errorsA, esc(wrongSuffix)));

        sb.append(String.format(Locale.US,
                "<text x=\"0\" y=\"91\" font-size=\"14\" fill=\"#1f2937\">%s</text>" +
                        "<rect x=\"80\" y=\"72\" width=\"400\" height=\"28\" rx=\"6\" fill=\"#eef2ff\"/>" +
                        "<rect x=\"80\" y=\"72\" width=\"%s\" height=\"28\" rx=\"6\" fill=\"#4f46e5\"/>" +
                        "<text x=\"%s\" y=\"91\" font-size=\"14\" fill=\"#1f2937\">%s %s</text>" +
                        "<text x=\"80\" y=\"116\" font-size=\"12\" fill=\"#6b7280\">%d %s</text>",
                esc(partBLabel), fmt(widthB), fmt(80.0 + widthB + 8.0), fmt1(timeB), esc(secShort), errorsB, esc(wrongSuffix)));

        sb.append("</svg>");
        return sb.toString();
    }

    public String buildTmtTapLineSvg(
            List<Map<String, Object>> seriesA,
            List<Map<String, Object>> seriesB,
            String partALabel,
            String partBLabel,
            String xAxisLabel,
            String ariaLabel
    ) {
        double maxSec = 8.0;
        for (var pt : seriesA) maxSec = Math.max(maxSec, ((Number) pt.get("seconds")).doubleValue());
        for (var pt : seriesB) maxSec = Math.max(maxSec, ((Number) pt.get("seconds")).doubleValue());
        double yTop = Math.ceil(maxSec / 2.0) * 2.0;

        double left = 44.0;
        double right = 544.0;
        double bottom = 216.0;
        double top = 16.0;
        double height = bottom - top;
        double width = right - left;

        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.US,
                "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 560 260\" width=\"100%%\" role=\"img\" aria-label=\"%s\" font-family=\"%s\">",
                esc(ariaLabel), FONT_FAMILY));

        for (int g = 0; g <= 4; g++) {
            double val = (yTop * g) / 4.0;
            double y = bottom - (height * g) / 4.0;
            sb.append(String.format(Locale.US,
                    "<line x1=\"%s\" y1=\"%s\" x2=\"%s\" y2=\"%s\" stroke=\"#e5e7eb\"/>" +
                            "<text x=\"38\" y=\"%s\" text-anchor=\"end\" font-size=\"11\" fill=\"#6b7280\">%s</text>",
                    fmt(left), fmt(y), fmt(right), fmt(y), fmt(y + 4.0), fmt0(val)));
        }

        for (int tick : List.of(1, 5, 10, 15, 20, 25)) {
            double x = left + ((tick - 1) / 24.0) * width;
            sb.append(String.format(Locale.US,
                    "<text x=\"%s\" y=\"232\" text-anchor=\"middle\" font-size=\"11\" fill=\"#6b7280\">%d</text>",
                    fmt(x), tick));
        }
        sb.append(String.format(Locale.US,
                "<text x=\"294\" y=\"254\" text-anchor=\"middle\" font-size=\"12\" fill=\"#6b7280\">%s</text>",
                esc(xAxisLabel)));

        appendPolyline(sb, seriesA, "#0d9488", left, width, bottom, height, yTop);
        appendPolyline(sb, seriesB, "#4f46e5", left, width, bottom, height, yTop);

        sb.append(String.format(Locale.US,
                "<rect x=\"394\" y=\"20\" width=\"12\" height=\"3\" fill=\"#0d9488\"/>" +
                        "<text x=\"412\" y=\"25\" font-size=\"12\" fill=\"#1f2937\">%s</text>" +
                        "<rect x=\"464\" y=\"20\" width=\"12\" height=\"3\" fill=\"#4f46e5\"/>" +
                        "<text x=\"482\" y=\"25\" font-size=\"12\" fill=\"#1f2937\">%s</text>",
                esc(partALabel), esc(partBLabel)));

        sb.append("</svg>");
        return sb.toString();
    }

    private void appendPolyline(
            StringBuilder sb,
            List<Map<String, Object>> series,
            String strokeColor,
            double left,
            double width,
            double bottom,
            double height,
            double yTop
    ) {
        if (series == null || series.isEmpty()) return;
        StringBuilder pts = new StringBuilder();
        StringBuilder errorDots = new StringBuilder();
        for (int i = 0; i < series.size(); i++) {
            Map<String, Object> pt = series.get(i);
            int tap = ((Number) pt.get("tap")).intValue();
            double sec = ((Number) pt.get("seconds")).doubleValue();
            boolean wrongTap = Boolean.TRUE.equals(pt.get("wrongTap"));

            double x = left + (Math.max(0, Math.min(24, tap - 1)) / 24.0) * width;
            double y = bottom - Math.min(1.0, sec / yTop) * height;
            if (i > 0) pts.append(' ');
            pts.append(fmt(x)).append(',').append(fmt(y));
            if (wrongTap) {
                errorDots.append(String.format(Locale.US,
                        "<circle cx=\"%s\" cy=\"%s\" r=\"5\" fill=\"#dc2626\"/>", fmt(x), fmt(y)));
            }
        }
        sb.append(String.format(Locale.US,
                "<polyline points=\"%s\" fill=\"none\" stroke=\"%s\" stroke-width=\"2.5\" stroke-linejoin=\"round\"/>",
                pts, strokeColor));
        sb.append(errorDots);
    }

    private String fmt(double v) { return String.format(Locale.US, "%.1f", v); }
    private String fmt1(double v) { return String.format(Locale.US, "%.1f", v); }
    private String fmt0(double v) { return String.format(Locale.US, "%.0f", v); }

    public static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}

