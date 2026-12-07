package com.assessment.platform.tmt;

import com.assessment.platform.domain.TmtLayout;
import com.assessment.platform.domain.TmtTap;
import com.assessment.platform.domain.TmtTrial;
import com.assessment.platform.domain.TestAttempt;
import com.assessment.platform.dto.TmtDtos.SubmitTmtTrialRequest;
import com.assessment.platform.dto.TmtDtos.TmtTapInput;
import com.assessment.platform.service.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class TmtValidationService {

    public static final double MIN_TAP_INTERVAL_MS = 100.0;
    public static final long MAX_TRIAL_MS = 300_000L;

    public record ValidatedTrial(TmtTrial trial, List<TmtTap> taps) {}

    public ValidatedTrial validateAndBuildTrial(TestAttempt attempt, TmtLayout layout, SubmitTmtTrialRequest req) {
        List<Map<String, Object>> nodes = layout.getNodes();
        if (nodes == null || nodes.isEmpty()) {
            throw new IllegalStateException("TMT layout has no nodes for " + layout.getPartType());
        }

        List<TmtTapInput> inputTaps = req.taps();
        if (inputTaps == null || inputTaps.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Empty TMT Sequence", "EMPTY_TMT_SEQUENCE",
                    "No tap events were recorded.");
        }

        boolean isPractice = req.partType().startsWith("PRACTICE_");
        if (isPractice && req.trialNumber() > 3) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Practice Limit Exceeded", "PRACTICE_LIMIT_EXCEEDED",
                    "Practice trials can be repeated at most 2 times.");
        }
        if (!isPractice && req.trialNumber() > 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Test Repeat Not Allowed", "TEST_REPEAT_NOT_ALLOWED",
                    "Test trials cannot be repeated.");
        }

        int expectedIdx = 0;
        int errorCount = 0;
        double prevTms = -1.0;
        Double firstTapTms = null;
        Double lastTapTms = null;

        TmtTrial trial = new TmtTrial();
        trial.setAttempt(attempt);
        trial.setPartType(req.partType());
        trial.setTrialNumber(req.trialNumber());
        trial.setDeviceType(req.deviceType());
        trial.setPointerType(req.pointerType());
        trial.setScreenWidth(req.screenWidth());
        trial.setScreenHeight(req.screenHeight());
        trial.setBrowser(req.browser());
        trial.setCompletedAt(Instant.now());

        List<TmtTap> tapEntities = new ArrayList<>();

        for (int i = 0; i < inputTaps.size(); i++) {
            TmtTapInput tap = inputTaps.get(i);
            if (tap.tMs() < 0) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid Timestamp", "NEGATIVE_TAP_TIME",
                        "Tap timestamps must be non-negative.");
            }
            double intervalMs = 0.0;
            if (i > 0) {
                intervalMs = tap.tMs() - prevTms;
                if (intervalMs < 0) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Non-monotonic Timestamp", "NON_MONOTONIC_TAPS",
                            "Tap timestamps must increase monotonically.");
                }
                if (intervalMs < MIN_TAP_INTERVAL_MS) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Impossible Tap Speed", "IMPOSSIBLE_TAP_SPEED",
                            "Consecutive taps cannot occur faster than 100ms (" + Math.round(intervalMs) + "ms).");
                }
            }
            prevTms = tap.tMs();
            if (firstTapTms == null) {
                firstTapTms = tap.tMs();
            }
            lastTapTms = tap.tMs();

            if (expectedIdx >= nodes.size()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Extra Taps", "EXTRA_TAPS_AFTER_COMPLETION",
                        "Received taps after final target was reached.");
            }

            Map<String, Object> expectedNode = nodes.get(expectedIdx);
            String expectedEn = String.valueOf(expectedNode.get("labelEn"));
            String expectedHi = String.valueOf(expectedNode.get("labelHi"));

            if (!matchesLabel(tap.target(), expectedEn, expectedHi)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Target Order Gap", "ORDER_GAP_DETECTED",
                        "Tap sequence has an order gap at index " + i + ": expected target " + expectedEn + " but received " + tap.target());
            }

            boolean isCorrectTap = matchesLabel(tap.tapped(), expectedEn, expectedHi);
            if (tap.correct() && !isCorrectTap) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Target Order Gap", "ORDER_GAP_DETECTED",
                        "Tap marked correct (" + tap.tapped() + ") does not match expected target " + expectedEn);
            }

            if (isCorrectTap) {
                expectedIdx++;
            } else {
                errorCount++;
            }

            TmtTap entity = new TmtTap();
            entity.setTrial(trial);
            entity.setTapIndex(i + 1);
            entity.setExpectedLabel(expectedEn);
            entity.setTappedLabel(tap.tapped());
            entity.setCorrect(isCorrectTap);
            entity.setTMs(tap.tMs());
            entity.setIntervalMs(intervalMs);
            entity.setX(tap.x());
            entity.setY(tap.y());
            tapEntities.add(entity);
        }

        long recomputedDurationMs = (firstTapTms != null && lastTapTms != null)
                ? Math.round(lastTapTms - firstTapTms)
                : 0L;
        if (recomputedDurationMs < 0) recomputedDurationMs = 0L;

        boolean completedAll = expectedIdx == nodes.size();
        boolean timedOut = req.timedOut() || recomputedDurationMs >= MAX_TRIAL_MS || !completedAll;

        trial.setDurationMs(Math.min(recomputedDurationMs, MAX_TRIAL_MS));
        trial.setErrorCount(errorCount);
        trial.setStatus(timedOut ? "INCOMPLETE_TIMEOUT" : "COMPLETED");

        return new ValidatedTrial(trial, tapEntities);
    }

    private boolean matchesLabel(String value, String en, String hi) {
        if (value == null) return false;
        String trimmed = value.trim();
        return trimmed.equalsIgnoreCase(en) || trimmed.equalsIgnoreCase(hi);
    }
}

