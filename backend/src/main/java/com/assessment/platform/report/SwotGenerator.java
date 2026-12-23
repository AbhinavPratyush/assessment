package com.assessment.platform.report;

import com.assessment.platform.domain.Result;
import com.assessment.platform.domain.Student;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class SwotGenerator {

    private static final List<String> CANONICAL_DIMS = List.of("EI", "SN", "TF", "JP");
    private static final Map<String, String> DEFAULT_POLES = Map.of(
            "EI", "I",
            "SN", "N",
            "TF", "F",
            "JP", "P"
    );
    private static final Map<String, List<String>> DIM_POLES = Map.of(
            "EI", List.of("E", "I"),
            "SN", List.of("S", "N"),
            "TF", List.of("T", "F"),
            "JP", List.of("J", "P")
    );

    public record SwotQuadrant(
            String title,
            String subtitle,
            List<String> bullets
    ) {}

    public record SwotSnapshot(
            String heading,
            String intro,
            String draftNotice,
            SwotQuadrant strengths,
            SwotQuadrant weaknesses,
            SwotQuadrant opportunities,
            SwotQuadrant threats
    ) {}

    private record RankedDim(
            int canonicalIndex,
            String dimKey,
            String winningPole,
            double sharePct,
            boolean balanced
    ) {}

    public SwotSnapshot generate(JsonNode swotNode, Student student, Result personalityResult, Result tmtResult) {
        JsonNode quadrants = swotNode.path("quadrants");
        boolean hasPersonality = personalityResult != null && personalityResult.getScores() != null;
        List<RankedDim> ranked = hasPersonality ? rankDimensions(personalityResult.getScores()) : List.of();
        boolean tmtCompleted = isTmtCompleted(tmtResult);

        List<String> strengthBullets = buildStrengths(swotNode, ranked, tmtCompleted);
        List<String> weaknessBullets = buildWeaknesses(swotNode, ranked);
        List<String> opportunityBullets = buildOpportunities(swotNode, student, ranked);
        List<String> threatBullets = buildThreats(swotNode, ranked);

        return new SwotSnapshot(
                swotNode.path("heading").asText(),
                swotNode.path("intro").asText(),
                swotNode.path("draftNotice").asText("DRAFT for psychologist review"),
                new SwotQuadrant(
                        quadrants.path("strengths").path("title").asText("Strengths"),
                        quadrants.path("strengths").path("subtitle").asText("What you do well"),
                        strengthBullets
                ),
                new SwotQuadrant(
                        quadrants.path("weaknesses").path("title").asText("Weaknesses"),
                        quadrants.path("weaknesses").path("subtitle").asText("Areas to grow"),
                        weaknessBullets
                ),
                new SwotQuadrant(
                        quadrants.path("opportunities").path("title").asText("Opportunities"),
                        quadrants.path("opportunities").path("subtitle").asText("What is open to you"),
                        opportunityBullets
                ),
                new SwotQuadrant(
                        quadrants.path("threats").path("title").asText("Threats"),
                        quadrants.path("threats").path("subtitle").asText("Things to watch out for"),
                        threatBullets
                )
        );
    }

    private List<String> buildStrengths(JsonNode swotNode, List<RankedDim> ranked, boolean tmtCompleted) {
        LinkedHashSet<String> items = new LinkedHashSet<>();
        if (!ranked.isEmpty()) {
            List<RankedDim> nonBalanced = ranked.stream().filter(d -> !d.balanced()).toList();
            List<RankedDim> balanced = ranked.stream().filter(RankedDim::balanced).toList();

            int poleLimit = Math.min(nonBalanced.size(), tmtCompleted && balanced.isEmpty() ? 4 : 4);
            for (int i = 0; i < poleLimit; i++) {
                addFirstMatching(items, swotNode.path("poles").path(nonBalanced.get(i).winningPole()).path("strengths"), 1);
            }
            for (RankedDim dim : balanced) {
                String balText = swotNode.path("balancedScales").path(dim.dimKey()).asText("");
                if (!balText.isBlank()) {
                    items.add(balText);
                }
            }
            if (tmtCompleted) {
                String tmtText = swotNode.path("tmtCompletedBullet").asText("");
                if (!tmtText.isBlank()) {
                    items.add(tmtText);
                }
            }
            if (items.size() < 4 && !nonBalanced.isEmpty()) {
                addFirstMatching(items, swotNode.path("poles").path(nonBalanced.get(0).winningPole()).path("strengths"), 3);
            }
        } else {
            addFirstMatching(items, swotNode.path("fallback").path("strengths"), 3);
            if (tmtCompleted) {
                String tmtText = swotNode.path("tmtCompletedBullet").asText("");
                if (!tmtText.isBlank()) {
                    items.add(tmtText);
                }
            }
        }
        topUpFromArray(items, swotNode.path("fallback").path("strengths"), 3);
        return items.stream().limit(5).toList();
    }

    private List<String> buildWeaknesses(JsonNode swotNode, List<RankedDim> ranked) {
        LinkedHashSet<String> items = new LinkedHashSet<>();
        if (!ranked.isEmpty()) {
            for (RankedDim dim : ranked) {
                if (items.size() >= 3) break;
                addFirstMatching(items, swotNode.path("poles").path(dim.winningPole()).path("growth"), 1);
            }
            if (items.size() < 3) {
                for (RankedDim dim : ranked) {
                    if (items.size() >= 3) break;
                    addFirstMatching(items, swotNode.path("poles").path(dim.winningPole()).path("growth"), 3);
                }
            }
        }
        topUpFromArray(items, swotNode.path("fallback").path("growth"), 3);
        return items.stream().limit(3).toList();
    }

    private List<String> buildOpportunities(JsonNode swotNode, Student student, List<RankedDim> ranked) {
        LinkedHashSet<String> items = new LinkedHashSet<>();
        JsonNode classGroupNode = resolveClassGroupOpportunities(swotNode.path("opportunitiesByClassGroup"), student);
        int classQuota = ranked.isEmpty() ? 3 : 2;
        addFirstMatching(items, classGroupNode, classQuota);

        if (!ranked.isEmpty()) {
            int poleOppAdded = 0;
            for (RankedDim dim : ranked) {
                if (poleOppAdded >= 2) break;
                int before = items.size();
                addFirstMatching(items, swotNode.path("poles").path(dim.winningPole()).path("opportunities"), 1);
                if (items.size() > before) poleOppAdded++;
            }
        }
        topUpFromArray(items, classGroupNode, 4);
        topUpFromArray(items, swotNode.path("fallback").path("opportunities"), 3);
        return items.stream().limit(4).toList();
    }

    private List<String> buildThreats(JsonNode swotNode, List<RankedDim> ranked) {
        LinkedHashSet<String> items = new LinkedHashSet<>();
        if (!ranked.isEmpty()) {
            List<RankedDim> nonBalanced = ranked.stream().filter(d -> !d.balanced()).toList();
            for (int i = 0; i < Math.min(2, nonBalanced.size()); i++) {
                addFirstMatching(items, swotNode.path("poles").path(nonBalanced.get(i).winningPole()).path("threats"), 1);
            }
        }
        topUpFromArray(items, swotNode.path("generalThreats"), 4);
        return items.stream().limit(4).toList();
    }

    private JsonNode resolveClassGroupOpportunities(JsonNode oppRoot, Student student) {
        String groupCode = (student != null && student.getClassGroup() != null && student.getClassGroup().getCode() != null)
                ? student.getClassGroup().getCode()
                : (student != null && student.getClassLevel() >= 11 ? "STREAM_CHOSEN" : "STREAM_CHOICE");

        if ("STREAM_CHOSEN".equals(groupCode)) {
            JsonNode byStream = oppRoot.path("STREAM_CHOSEN");
            String streamKey = student != null && student.getStream() != null
                    ? student.getStream().trim().toUpperCase(Locale.ROOT)
                    : "GENERAL";
            JsonNode selected = byStream.path(streamKey);
            if (!selected.isArray() || selected.isEmpty()) {
                selected = byStream.path("GENERAL");
            }
            return selected;
        }
        return oppRoot.path("STREAM_CHOICE");
    }

    @SuppressWarnings("unchecked")
    private List<RankedDim> rankDimensions(Map<String, Object> scores) {
        Map<String, Map<String, Object>> dims = (Map<String, Map<String, Object>>) scores.get("dimensions");
        Map<String, Object> poleVotes = (Map<String, Object>) scores.get("poleVotes");

        List<RankedDim> ranked = new ArrayList<>();
        for (int idx = 0; idx < CANONICAL_DIMS.size(); idx++) {
            String dimKey = CANONICAL_DIMS.get(idx);
            if (dims != null && dims.containsKey(dimKey)) {
                Map<String, Object> d = dims.get(dimKey);
                String winPole = String.valueOf(d.getOrDefault("winningPole", DEFAULT_POLES.get(dimKey)));
                double sharePct = ((Number) d.getOrDefault("sharePct", 50.0)).doubleValue();
                String band = String.valueOf(d.getOrDefault("band", ""));
                boolean balanced = Boolean.TRUE.equals(d.get("borderline")) || "BALANCED".equalsIgnoreCase(band);
                ranked.add(new RankedDim(idx, dimKey, winPole, sharePct, balanced));
            } else if (poleVotes != null) {
                List<String> poles = DIM_POLES.get(dimKey);
                int v1 = ((Number) poleVotes.getOrDefault(poles.get(0), 15)).intValue();
                int v2 = ((Number) poleVotes.getOrDefault(poles.get(1), 15)).intValue();
                int total = Math.max(1, v1 + v2);
                String winPole = v1 == v2 ? DEFAULT_POLES.get(dimKey) : (v1 > v2 ? poles.get(0) : poles.get(1));
                double sharePct = (Math.max(v1, v2) * 100.0) / total;
                boolean balanced = (v1 == v2) || sharePct < 57.0;
                ranked.add(new RankedDim(idx, dimKey, winPole, sharePct, balanced));
            }
        }

        ranked.sort((a, b) -> {
            if (a.balanced() != b.balanced()) {
                return a.balanced() ? 1 : -1;
            }
            int shareCmp = Double.compare(b.sharePct(), a.sharePct());
            if (shareCmp != 0) return shareCmp;
            return Integer.compare(a.canonicalIndex(), b.canonicalIndex());
        });
        return ranked;
    }

    private boolean isTmtCompleted(Result tmtResult) {
        if (tmtResult == null) return false;
        if ("TMT_COMPLETE".equals(tmtResult.getResultCode())) return true;
        Map<String, Object> scores = tmtResult.getScores();
        return scores != null
                && Boolean.TRUE.equals(scores.get("completed_A"))
                && Boolean.TRUE.equals(scores.get("completed_B"));
    }

    private void addFirstMatching(LinkedHashSet<String> target, JsonNode arrayNode, int maxToAdd) {
        if (arrayNode == null || !arrayNode.isArray() || maxToAdd <= 0) return;
        int added = 0;
        for (JsonNode item : arrayNode) {
            if (added >= maxToAdd) break;
            String text = item.asText("").trim();
            if (!text.isEmpty() && target.add(text)) {
                added++;
            }
        }
    }

    private void topUpFromArray(LinkedHashSet<String> target, JsonNode arrayNode, int desiredTotal) {
        if (arrayNode == null || !arrayNode.isArray()) return;
        for (JsonNode item : arrayNode) {
            if (target.size() >= desiredTotal) break;
            String text = item.asText("").trim();
            if (!text.isEmpty()) {
                target.add(text);
            }
        }
    }
}

