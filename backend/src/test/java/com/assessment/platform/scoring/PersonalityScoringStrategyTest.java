package com.assessment.platform.scoring;

import com.assessment.platform.config.ScoringConfigProperties;
import com.assessment.platform.domain.Answer;
import com.assessment.platform.domain.TestAttempt;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PersonalityScoringStrategyTest {

    private PersonalityScoringStrategy strategy;

    @BeforeEach
    void setUp() {
        strategy = new PersonalityScoringStrategy(new ScoringConfigProperties());
    }

    private List<Answer> buildAnswers(int eCount, int sCount, int tCount, int jCount, boolean flipShownOrder) {
        List<Answer> answers = new ArrayList<>();
        addDim(answers, "E", "I", eCount, 30 - eCount, flipShownOrder);
        addDim(answers, "S", "N", sCount, 30 - sCount, flipShownOrder);
        addDim(answers, "T", "F", tCount, 30 - tCount, flipShownOrder);
        addDim(answers, "J", "P", jCount, 30 - jCount, flipShownOrder);
        return answers;
    }

    private void addDim(List<Answer> out, String pole1, String pole2, int count1, int count2, boolean flip) {
        for (int i = 0; i < count1; i++) {
            Answer a = new Answer();
            a.setChosenPole(pole1);
            a.setShownOrder(flip ? "BA" : "AB");
            out.add(a);
        }
        for (int i = 0; i < count2; i++) {
            Answer a = new Answer();
            a.setChosenPole(pole2);
            a.setShownOrder(flip ? "AB" : "BA");
            out.add(a);
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void scoresSampleReportEnfpProfileAndAllBandThresholds() {
        // Sample report profile: E=18 (60% SLIGHT), N=21 (70% CLEAR), F=18 (60% SLIGHT), P=15/15 (50% BALANCED borderline)
        List<Answer> answers = buildAnswers(18, 9, 12, 15, false);
        ScoringResult res = strategy.score(new TestAttempt(), answers);

        assertThat(res.resultCode()).isEqualTo("ENFP");
        Map<String, Integer> votes = (Map<String, Integer>) res.scores().get("poleVotes");
        assertThat(votes).containsEntry("E", 18).containsEntry("I", 12)
                .containsEntry("N", 21).containsEntry("S", 9)
                .containsEntry("F", 18).containsEntry("T", 12)
                .containsEntry("J", 15).containsEntry("P", 15);

        Map<String, Map<String, Object>> dims = (Map<String, Map<String, Object>>) res.scores().get("dimensions");
        assertThat(dims.get("EI")).containsEntry("band", "SLIGHT").containsEntry("borderline", false);
        assertThat(dims.get("SN")).containsEntry("band", "CLEAR").containsEntry("borderline", false);
        assertThat(dims.get("JP")).containsEntry("band", "BALANCED").containsEntry("borderline", true)
                .containsEntry("winningPole", "P");
    }

    @Test
    @SuppressWarnings("unchecked")
    void handlesAllFourTiesWithConfigurableDefaultPolesInfp() {
        List<Answer> allTies = buildAnswers(15, 15, 15, 15, false);
        ScoringResult res = strategy.score(new TestAttempt(), allTies);

        assertThat(res.resultCode()).isEqualTo("INFP");
        Map<String, Boolean> borderlines = (Map<String, Boolean>) res.scores().get("borderlineFlags");
        assertThat(borderlines).containsEntry("EI", true).containsEntry("SN", true)
                .containsEntry("TF", true).containsEntry("JP", true);
    }

    @Test
    void classifiesStrongAndBalancedNonTieBandsCorrectly() {
        // E=26/30 (86.67% STRONG), S=17/30 (56.67% BALANCED), T=21/30 (70% CLEAR), J=20/30 (66.67% SLIGHT)
        List<Answer> answers = buildAnswers(26, 17, 21, 20, false);
        ScoringResult res = strategy.score(new TestAttempt(), answers);
        assertThat(res.resultCode()).isEqualTo("ESTJ");

        @SuppressWarnings("unchecked")
        Map<String, Map<String, Object>> dims = (Map<String, Map<String, Object>>) res.scores().get("dimensions");
        assertThat(dims.get("EI")).containsEntry("band", "STRONG");
        assertThat(dims.get("SN")).containsEntry("band", "BALANCED").containsEntry("borderline", false);
        assertThat(dims.get("TF")).containsEntry("band", "CLEAR");
        assertThat(dims.get("JP")).containsEntry("band", "SLIGHT");
    }

    @Test
    void isStrictlyInvariantToShufflingAbDisplayOrder() {
        List<Answer> abOrder = buildAnswers(22, 8, 25, 10, false);
        List<Answer> baFlippedOrder = buildAnswers(22, 8, 25, 10, true);

        ScoringResult r1 = strategy.score(new TestAttempt(), abOrder);
        ScoringResult r2 = strategy.score(new TestAttempt(), baFlippedOrder);

        assertThat(r1.resultCode()).isEqualTo(r2.resultCode()).isEqualTo("ENTP");
        assertThat(r1.scores()).isEqualTo(r2.scores());
    }
}

