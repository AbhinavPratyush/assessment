package com.assessment.platform.scoring;

import com.assessment.platform.config.ScoringConfigProperties;
import com.assessment.platform.domain.Answer;
import com.assessment.platform.domain.TestAttempt;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class PersonalityScoringStrategy implements ScoringStrategy {

    private static final List<String[]> DIMENSIONS = List.of(
            new String[]{"EI", "E", "I"},
            new String[]{"SN", "S", "N"},
            new String[]{"TF", "T", "F"},
            new String[]{"JP", "J", "P"}
    );

    private final ScoringConfigProperties config;

    public PersonalityScoringStrategy(ScoringConfigProperties config) {
        this.config = config;
    }

    @Override
    public String getTestCode() {
        return "PTI-DRAFT-2";
    }

    @Override
    public ScoringResult score(TestAttempt attempt, List<Answer> answers) {
        Map<String, Integer> poleVotes = new LinkedHashMap<>();
        for (String[] dim : DIMENSIONS) {
            poleVotes.put(dim[1], 0);
            poleVotes.put(dim[2], 0);
        }

        // Always score strictly by chosenPole, never by display order (shownOrder).
        for (Answer ans : answers) {
            String pole = ans.getChosenPole();
            if (pole != null && poleVotes.containsKey(pole)) {
                poleVotes.put(pole, poleVotes.get(pole) + 1);
            }
        }

        StringBuilder code = new StringBuilder();
        Map<String, Object> dimDetails = new LinkedHashMap<>();
        Map<String, Boolean> borderlineFlags = new LinkedHashMap<>();

        for (String[] dim : DIMENSIONS) {
            String dimCode = dim[0];
            String pole1 = dim[1];
            String pole2 = dim[2];
            int votes1 = poleVotes.get(pole1);
            int votes2 = poleVotes.get(pole2);
            int total = votes1 + votes2;
            int winningVotes = Math.max(votes1, votes2);
            double sharePct = total == 0 ? 50.0 : Math.round((winningVotes * 10000.0) / total) / 100.0;

            boolean isTie = votes1 == votes2;
            String winningPole;
            String band;
            boolean borderline;

            if (isTie) {
                winningPole = config.getDefaultPoles().getOrDefault(dimCode, pole2);
                band = "BALANCED";
                borderline = true;
            } else {
                winningPole = votes1 > votes2 ? pole1 : pole2;
                band = classifyBand(sharePct);
                borderline = false;
            }

            code.append(winningPole);
            borderlineFlags.put(dimCode, borderline);

            Map<String, Object> dimEntry = new LinkedHashMap<>();
            dimEntry.put("pole1", pole1);
            dimEntry.put("pole2", pole2);
            dimEntry.put("pole1Votes", votes1);
            dimEntry.put("pole2Votes", votes2);
            dimEntry.put("winningPole", winningPole);
            dimEntry.put("winningVotes", winningVotes);
            dimEntry.put("totalVotes", total);
            dimEntry.put("sharePct", sharePct);
            dimEntry.put("band", band);
            dimEntry.put("borderline", borderline);
            dimDetails.put(dimCode, dimEntry);
        }

        Map<String, Object> scores = new LinkedHashMap<>();
        scores.put("resultCode", code.toString());
        scores.put("poleVotes", poleVotes);
        scores.put("dimensions", dimDetails);
        scores.put("borderlineFlags", borderlineFlags);

        return new ScoringResult(code.toString(), scores);
    }

    private String classifyBand(double sharePct) {
        if (sharePct <= config.getBalancedMax()) {
            return "BALANCED";
        }
        if (sharePct <= config.getSlightMax()) {
            return "SLIGHT";
        }
        if (sharePct <= config.getClearMax()) {
            return "CLEAR";
        }
        return "STRONG";
    }
}

