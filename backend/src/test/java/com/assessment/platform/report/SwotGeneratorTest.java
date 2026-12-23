package com.assessment.platform.report;

import com.assessment.platform.domain.ClassGroup;
import com.assessment.platform.domain.Result;
import com.assessment.platform.domain.School;
import com.assessment.platform.domain.Student;
import com.assessment.platform.report.SwotGenerator.SwotQuadrant;
import com.assessment.platform.report.SwotGenerator.SwotSnapshot;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class SwotGeneratorTest {

    private static final List<String> BANNED_EN_WORDS = List.of(
            "adhd", "disorder", "disability", "deficit", "slow", "low intelligence",
            "fail", "failure", "lazy", "poor", "bad", "weak", "stupid", "dumb",
            "abnormal", "defective", "diagnosis", "diagnose", "clinical", "illness", "mental"
    );

    private static final List<String> BANNED_HI_WORDS = List.of(
            "विकार", "बीमारी", "कमज़ोर", "आलसी", "असफल", "फ़ेल", "मंद", "बुद्धिहीन", "निदान", "दोष", "ख़राब"
    );

    private final ReportContentService contentService = new ReportContentService(new ObjectMapper());
    private final SwotGenerator generator = new SwotGenerator();

    @Test
    void enfpProfileWithTmtIsDeterministicAndHasExpectedBullets() {
        Student student = makeStudent(9, "STREAM_CHOICE", null, "BOTH");
        Result enfp = makeEnfpResult();
        Result tmt = makeCompletedTmtResult();

        JsonNode swotEn = contentService.getContent("en").path("swot");
        SwotSnapshot snap1 = generator.generate(swotEn, student, enfp, tmt);
        SwotSnapshot snap2 = generator.generate(swotEn, student, enfp, tmt);

        assertThat(snap1).isEqualTo(snap2);
        assertThat(snap1.heading()).isEqualTo("3. Your SWOT snapshot");
        assertThat(snap1.weaknesses().subtitle()).isEqualTo("Areas to grow");
        assertThat(snap1.threats().subtitle()).isEqualTo("Things to watch out for");

        // Strengths: N, E, F, JP balanced scale, + factual TMT completion bullet = 5
        assertThat(snap1.strengths().bullets()).hasSize(5);
        assertThat(snap1.strengths().bullets())
                .contains("Completed both Trail Making parts with steady effort.");
        assertThat(snap1.weaknesses().bullets()).hasSize(3);
        assertThat(snap1.opportunities().bullets()).hasSize(4);
        assertThat(snap1.threats().bullets()).hasSize(4);

        assertValidQuadrants(snap1);

        // Hindi parity check on same ENFP profile
        SwotSnapshot snapHi = generator.generate(contentService.getContent("hi").path("swot"), student, enfp, tmt);
        assertThat(snapHi.heading()).isEqualTo("3. आपका SWOT सार");
        assertThat(snapHi.strengths().title()).contains("ताक़तें").contains("Strengths");
        assertThat(snapHi.weaknesses().title()).contains("कमज़ोरियाँ").contains("Weaknesses");
        assertThat(snapHi.opportunities().title()).contains("अवसर").contains("Opportunities");
        assertThat(snapHi.threats().title()).contains("ख़तरे").contains("Threats");
        assertThat(snapHi.strengths().bullets()).hasSize(5);
        assertValidQuadrants(snapHi);
    }

    @Test
    void fullyBalancedStudentAndSkippedTmtProduceValidNonEmptyBounds() {
        Student student = makeStudent(10, "STREAM_CHOICE", null, "EN");
        Result balanced = makeBalancedResult();

        SwotSnapshot balancedWithTmt = generator.generate(
                contentService.getContent("en").path("swot"), student, balanced, makeCompletedTmtResult()
        );
        assertThat(balancedWithTmt.strengths().bullets()).hasSize(5);
        assertValidQuadrants(balancedWithTmt);

        SwotSnapshot enfpNoTmt = generator.generate(
                contentService.getContent("en").path("swot"), student, makeEnfpResult(), null
        );
        assertThat(enfpNoTmt.strengths().bullets()).hasSize(4);
        assertThat(enfpNoTmt.strengths().bullets())
                .noneMatch(b -> b.contains("Trail Making"));
        assertValidQuadrants(enfpNoTmt);

        SwotSnapshot balancedNoTmt = generator.generate(
                contentService.getContent("en").path("swot"), student, balanced, null
        );
        assertThat(balancedNoTmt.strengths().bullets()).hasSize(4);
        assertValidQuadrants(balancedNoTmt);

        // Ensure TMT incomplete never adds TMT completion credit, and never produces TMT weakness/threat
        Result incompleteTmt = new Result();
        incompleteTmt.setResultCode("TMT_INCOMPLETE");
        incompleteTmt.setScores(Map.of("completed_A", true, "completed_B", false, "time_A", 40.0, "time_B", 299.0));
        SwotSnapshot withIncompleteTmt = generator.generate(
                contentService.getContent("en").path("swot"), student, makeEnfpResult(), incompleteTmt
        );
        assertThat(withIncompleteTmt.strengths().bullets()).hasSize(4);
        assertThat(withIncompleteTmt.weaknesses().bullets()).noneMatch(b -> b.toLowerCase(Locale.ROOT).contains("trail"));
        assertThat(withIncompleteTmt.threats().bullets()).noneMatch(b -> b.toLowerCase(Locale.ROOT).contains("trail"));
    }

    @Test
    void classGroupOpportunitiesRemainStrictlyIsolated() {
        Result enfp = makeEnfpResult();
        Result tmt = makeCompletedTmtResult();
        JsonNode swotEn = contentService.getContent("en").path("swot");

        Student class9 = makeStudent(9, "STREAM_CHOICE", null, "EN");
        SwotSnapshot c9 = generator.generate(swotEn, class9, enfp, tmt);
        assertThat(c9.opportunities().bullets())
                .anyMatch(b -> b.contains("Compare humanities, commerce, science and vocational streams"))
                .noneMatch(b -> b.contains("board exams") || b.contains("entrance"));

        Student class12Science = makeStudent(12, "STREAM_CHOSEN", "SCIENCE_PCM", "EN");
        SwotSnapshot c12 = generator.generate(swotEn, class12Science, enfp, tmt);
        assertThat(c12.opportunities().bullets())
                .anyMatch(b -> b.contains("engineering, computing, architecture"))
                .anyMatch(b -> b.contains("formula and error-log notebook"))
                .noneMatch(b -> b.contains("before selecting Class 11 subjects"));
    }

    @Test
    void enAndHiSwotJsonHaveIdenticalKeysBulletCountsAndDraftMarker() {
        JsonNode enSwot = contentService.getContent("en").path("swot");
        JsonNode hiSwot = contentService.getContent("hi").path("swot");

        assertThat(enSwot.path("status").asText()).containsIgnoringCase("DRAFT");
        assertThat(hiSwot.path("status").asText()).containsIgnoringCase("DRAFT");
        assertThat(enSwot.path("draftNotice").asText()).containsIgnoringCase("DRAFT");
        assertThat(hiSwot.path("draftNotice").asText()).containsIgnoringCase("DRAFT");

        assertSchemaAndCountsMatch(enSwot, hiSwot, "swot");
    }

    @Test
    void swotBulletsContainZeroBannedWordsStayUnder15WordsAndEndWithStop() {
        checkLocaleSwotWording("en", contentService.getContent("en").path("swot"), BANNED_EN_WORDS, ".");
        checkLocaleSwotWording("hi", contentService.getContent("hi").path("swot"), BANNED_HI_WORDS, "।");
    }

    private void checkLocaleSwotWording(String lang, JsonNode swot, List<String> bannedWords, String expectedStop) {
        List<Map.Entry<String, String>> bullets = new ArrayList<>();
        collectStringLeaves(swot.path("poles"), "poles", bullets);
        collectStringLeaves(swot.path("balancedScales"), "balancedScales", bullets);
        collectStringLeaves(swot.path("opportunitiesByClassGroup"), "opportunitiesByClassGroup", bullets);
        collectStringLeaves(swot.path("generalThreats"), "generalThreats", bullets);
        collectStringLeaves(swot.path("fallback"), "fallback", bullets);
        bullets.add(Map.entry("tmtCompletedBullet", swot.path("tmtCompletedBullet").asText()));

        assertThat(bullets).isNotEmpty();
        for (Map.Entry<String, String> entry : bullets) {
            String path = entry.getKey();
            String text = entry.getValue().trim();
            String[] words = text.split("\\s+");
            assertThat(words.length)
                    .withFailMessage("%s bullet %s has %d words (must be < 15): %s", lang, path, words.length, text)
                    .isLessThan(15);
            assertThat(text)
                    .withFailMessage("%s bullet %s must end with '%s': %s", lang, path, expectedStop, text)
                    .endsWith(expectedStop);

            String lower = text.toLowerCase(Locale.ROOT);
            for (String banned : bannedWords) {
                if ("en".equals(lang)) {
                    Pattern p = Pattern.compile("\\b" + Pattern.quote(banned.toLowerCase(Locale.ROOT)) + "\\b");
                    assertThat(p.matcher(lower).find())
                            .withFailMessage("Banned EN term '%s' found in %s: %s", banned, path, text)
                            .isFalse();
                } else {
                    assertThat(lower.contains(banned.toLowerCase(Locale.ROOT)))
                            .withFailMessage("Banned HI term '%s' found in %s: %s", banned, path, text)
                            .isFalse();
                }
            }
        }
    }

    private void collectStringLeaves(JsonNode node, String prefix, List<Map.Entry<String, String>> out) {
        if (node.isTextual()) {
            out.add(Map.entry(prefix, node.asText()));
        } else if (node.isArray()) {
            for (int i = 0; i < node.size(); i++) {
                collectStringLeaves(node.get(i), prefix + "[" + i + "]", out);
            }
        } else if (node.isObject()) {
            var it = node.fieldNames();
            while (it.hasNext()) {
                String f = it.next();
                collectStringLeaves(node.get(f), prefix + "." + f, out);
            }
        }
    }

    private void assertSchemaAndCountsMatch(JsonNode enNode, JsonNode hiNode, String path) {
        assertThat(hiNode.getNodeType())
                .withFailMessage("Node type mismatch at %s", path)
                .isEqualTo(enNode.getNodeType());
        if (enNode.isObject()) {
            Set<String> enKeys = new TreeSet<>();
            enNode.fieldNames().forEachRemaining(enKeys::add);
            Set<String> hiKeys = new TreeSet<>();
            hiNode.fieldNames().forEachRemaining(hiKeys::add);
            assertThat(hiKeys).withFailMessage("Key mismatch at %s", path).isEqualTo(enKeys);
            for (String k : enKeys) {
                assertSchemaAndCountsMatch(enNode.get(k), hiNode.get(k), path + "." + k);
            }
        } else if (enNode.isArray()) {
            assertThat(hiNode.size())
                    .withFailMessage("Bullet count mismatch at %s (en=%d, hi=%d)", path, enNode.size(), hiNode.size())
                    .isEqualTo(enNode.size());
        }
    }

    private void assertValidQuadrants(SwotSnapshot snap) {
        for (SwotQuadrant q : List.of(snap.strengths(), snap.weaknesses(), snap.opportunities(), snap.threats())) {
            assertThat(q.bullets()).hasSizeBetween(3, 5);
            assertThat(q.bullets()).doesNotHaveDuplicates();
            assertThat(q.bullets()).allSatisfy(b -> assertThat(b).isNotBlank());
        }
    }

    private Student makeStudent(int classLevel, String groupCode, String stream, String lang) {
        School school = new School();
        school.setName("Sample Public School");
        ClassGroup cg = new ClassGroup();
        cg.setCode(groupCode);
        Student s = new Student();
        s.setFullName("Aarav Kumar");
        s.setClassLevel(classLevel);
        s.setSection("B");
        s.setRollNo("23");
        s.setSchool(school);
        s.setClassGroup(cg);
        s.setStream(stream);
        s.setPreferredLanguage(lang);
        return s;
    }

    private Result makeEnfpResult() {
        Result r = new Result();
        r.setResultCode("ENFP");
        r.setScores(Map.of(
                "resultCode", "ENFP",
                "poleVotes", Map.of("E", 18, "I", 12, "S", 9, "N", 21, "T", 12, "F", 18, "J", 15, "P", 15),
                "dimensions", Map.of(
                        "EI", Map.of("pole1", "E", "pole2", "I", "winningPole", "E", "winningVotes", 18, "sharePct", 60.0, "band", "SLIGHT", "borderline", false),
                        "SN", Map.of("pole1", "S", "pole2", "N", "winningPole", "N", "winningVotes", 21, "sharePct", 70.0, "band", "CLEAR", "borderline", false),
                        "TF", Map.of("pole1", "T", "pole2", "F", "winningPole", "F", "winningVotes", 18, "sharePct", 60.0, "band", "SLIGHT", "borderline", false),
                        "JP", Map.of("pole1", "J", "pole2", "P", "winningPole", "P", "winningVotes", 15, "sharePct", 50.0, "band", "BALANCED", "borderline", true)
                )
        ));
        return r;
    }

    private Result makeBalancedResult() {
        Result r = new Result();
        r.setResultCode("INFP");
        r.setScores(Map.of(
                "resultCode", "INFP",
                "poleVotes", Map.of("E", 15, "I", 15, "S", 15, "N", 15, "T", 15, "F", 15, "J", 15, "P", 15),
                "dimensions", Map.of(
                        "EI", Map.of("pole1", "E", "pole2", "I", "winningPole", "I", "winningVotes", 15, "sharePct", 50.0, "band", "BALANCED", "borderline", true),
                        "SN", Map.of("pole1", "S", "pole2", "N", "winningPole", "N", "winningVotes", 15, "sharePct", 50.0, "band", "BALANCED", "borderline", true),
                        "TF", Map.of("pole1", "T", "pole2", "F", "winningPole", "F", "winningVotes", 15, "sharePct", 50.0, "band", "BALANCED", "borderline", true),
                        "JP", Map.of("pole1", "J", "pole2", "P", "winningPole", "P", "winningVotes", 15, "sharePct", 50.0, "band", "BALANCED", "borderline", true)
                )
        ));
        return r;
    }

    private Result makeCompletedTmtResult() {
        Result r = new Result();
        r.setResultCode("TMT_COMPLETE");
        r.setScores(Map.of("completed_A", true, "completed_B", true, "time_A", 41.0, "time_B", 92.0, "errors_A", 0, "errors_B", 2));
        return r;
    }
}

