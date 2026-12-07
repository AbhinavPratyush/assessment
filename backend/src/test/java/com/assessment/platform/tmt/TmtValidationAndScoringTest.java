package com.assessment.platform.tmt;

import com.assessment.platform.domain.TestAttempt;
import com.assessment.platform.domain.TmtLayout;
import com.assessment.platform.dto.TmtDtos.SubmitTmtTrialRequest;
import com.assessment.platform.dto.TmtDtos.TmtTapInput;
import com.assessment.platform.service.exception.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TmtValidationAndScoringTest {

    private TmtValidationService validationService;
    private TmtLayout testALayout;

    @BeforeEach
    void setUp() {
        validationService = new TmtValidationService();
        testALayout = mock(TmtLayout.class);
        List<Map<String, Object>> nodes = new ArrayList<>();
        for (int i = 1; i <= 25; i++) {
            nodes.add(Map.of("seq", i, "labelEn", String.valueOf(i), "labelHi", String.valueOf(i), "x", i * 30, "y", 100));
        }
        when(testALayout.getPartType()).thenReturn("TEST_A");
        when(testALayout.getNodes()).thenReturn(nodes);
    }

    private SubmitTmtTrialRequest buildRequest(List<TmtTapInput> taps, boolean timedOut) {
        return new SubmitTmtTrialRequest(1L, "TEST_A", 1, timedOut, "desktop", "mouse", 1280, 800, "Chrome", taps);
    }

    @Test
    void validatesNormal25TapSequenceAndRecomputesDuration() {
        List<TmtTapInput> taps = new ArrayList<>();
        double t = 1000.0;
        for (int i = 1; i <= 25; i++) {
            taps.add(new TmtTapInput(String.valueOf(i), String.valueOf(i), true, t, i * 30, 100));
            t += 1500.0;
        }

        var result = validationService.validateAndBuildTrial(new TestAttempt(), testALayout, buildRequest(taps, false));
        assertThat(result.trial().getStatus()).isEqualTo("COMPLETED");
        assertThat(result.trial().getDurationMs()).isEqualTo(36000L);
        assertThat(result.trial().getErrorCount()).isEqualTo(0);
        assertThat(result.taps()).hasSize(25);
    }

    @Test
    void rejectsImpossibleTapSpeedUnder100ms() {
        List<TmtTapInput> taps = List.of(
                new TmtTapInput("1", "1", true, 1000.0, 30, 100),
                new TmtTapInput("2", "2", true, 1065.0, 60, 100)
        );
        assertThatThrownBy(() -> validationService.validateAndBuildTrial(new TestAttempt(), testALayout, buildRequest(taps, false)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("faster than 100ms");
    }

    @Test
    void rejectsOutOfOrderSequenceWithGap() {
        List<TmtTapInput> taps = List.of(
                new TmtTapInput("1", "1", true, 1000.0, 30, 100),
                new TmtTapInput("3", "3", true, 1500.0, 90, 100)
        );
        assertThatThrownBy(() -> validationService.validateAndBuildTrial(new TestAttempt(), testALayout, buildRequest(taps, false)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("order gap");
    }

    @Test
    void countsWrongTapsWhilePreservingClock() {
        List<TmtTapInput> taps = new ArrayList<>();
        double t = 500.0;
        taps.add(new TmtTapInput("1", "1", true, t, 30, 100));
        t += 600.0;
        // Wrong tap on "5" while target is "2"
        taps.add(new TmtTapInput("2", "5", false, t, 150, 100));
        t += 700.0;
        taps.add(new TmtTapInput("2", "2", true, t, 60, 100));
        for (int i = 3; i <= 25; i++) {
            t += 1000.0;
            taps.add(new TmtTapInput(String.valueOf(i), String.valueOf(i), true, t, i * 30, 100));
        }

        var result = validationService.validateAndBuildTrial(new TestAttempt(), testALayout, buildRequest(taps, false));
        assertThat(result.trial().getStatus()).isEqualTo("COMPLETED");
        assertThat(result.trial().getErrorCount()).isEqualTo(1);
        assertThat(result.trial().getDurationMs()).isEqualTo(24300L);
    }

    @Test
    void marksIncompleteTimeoutWhenCappedAt300s() {
        List<TmtTapInput> taps = List.of(
                new TmtTapInput("1", "1", true, 0.0, 30, 100),
                new TmtTapInput("2", "2", true, 300500.0, 60, 100)
        );
        var result = validationService.validateAndBuildTrial(new TestAttempt(), testALayout, buildRequest(taps, true));
        assertThat(result.trial().getStatus()).isEqualTo("INCOMPLETE_TIMEOUT");
        assertThat(result.trial().getDurationMs()).isEqualTo(300_000L);
    }
}

