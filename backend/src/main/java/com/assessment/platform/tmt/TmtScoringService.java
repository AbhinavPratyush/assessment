package com.assessment.platform.tmt;

import com.assessment.platform.domain.*;
import com.assessment.platform.dto.TmtDtos.*;
import com.assessment.platform.repository.*;
import com.assessment.platform.report.ReportDispatchService;
import com.assessment.platform.service.exception.ApiException;
import com.assessment.platform.service.exception.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
public class TmtScoringService {

    private final TestAttemptRepository testAttemptRepository;
    private final TmtLayoutRepository tmtLayoutRepository;
    private final TmtTrialRepository tmtTrialRepository;
    private final TmtTapRepository tmtTapRepository;
    private final ResultRepository resultRepository;
    private final TmtValidationService validationService;
    private final TmtNormsService normsService;
    private final ReportDispatchService reportDispatchService;

    public TmtScoringService(
            TestAttemptRepository testAttemptRepository,
            TmtLayoutRepository tmtLayoutRepository,
            TmtTrialRepository tmtTrialRepository,
            TmtTapRepository tmtTapRepository,
            ResultRepository resultRepository,
            TmtValidationService validationService,
            TmtNormsService normsService,
            ReportDispatchService reportDispatchService
    ) {
        this.testAttemptRepository = testAttemptRepository;
        this.tmtLayoutRepository = tmtLayoutRepository;
        this.tmtTrialRepository = tmtTrialRepository;
        this.tmtTapRepository = tmtTapRepository;
        this.resultRepository = resultRepository;
        this.validationService = validationService;
        this.normsService = normsService;
        this.reportDispatchService = reportDispatchService;
    }

    @Transactional(readOnly = true)
    public List<TmtLayoutDto> getActiveLayouts() {
        return tmtLayoutRepository.findByActiveTrueOrderByIdAsc().stream()
                .map(layout -> new TmtLayoutDto(
                        layout.getPartType(),
                        layout.getVersion(),
                        layout.getCanvasWidth(),
                        layout.getCanvasHeight(),
                        layout.getNodes().stream().map(n -> new TmtNodeDto(
                                ((Number) n.get("seq")).intValue(),
                                String.valueOf(n.get("labelEn")),
                                String.valueOf(n.get("labelHi")),
                                ((Number) n.get("x")).doubleValue(),
                                ((Number) n.get("y")).doubleValue()
                        )).toList()
                ))
                .toList();
    }

    @Transactional
    public TmtTrialResponse recordTrial(Long studentId, SubmitTmtTrialRequest req) {
        TestAttempt attempt = loadOwnedTmtAttempt(studentId, req.attemptId());
        if (!"IN_PROGRESS".equals(attempt.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "Attempt Closed", "ATTEMPT_NOT_IN_PROGRESS",
                    "This TMT attempt has already been completed.");
        }

        TmtLayout layout = tmtLayoutRepository.findTopByPartTypeAndActiveTrueOrderByIdDesc(req.partType())
                .orElseThrow(() -> new ResourceNotFoundException("TMT layout not found: " + req.partType()));

        var validated = validationService.validateAndBuildTrial(attempt, layout, req);
        TmtTrial savedTrial = tmtTrialRepository.save(validated.trial());
        tmtTapRepository.saveAll(validated.taps());

        return new TmtTrialResponse(
                savedTrial.getId(),
                savedTrial.getPartType(),
                savedTrial.getStatus(),
                savedTrial.getDurationMs(),
                savedTrial.getErrorCount()
        );
    }

    @Transactional
    public TmtCompleteResponse completeAttempt(Long studentId, Long attemptId) {
        TestAttempt attempt = loadOwnedTmtAttempt(studentId, attemptId);

        TmtTrial trialA = tmtTrialRepository.findTopByAttemptIdAndPartTypeOrderByIdDesc(attemptId, "TEST_A")
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Missing Part A", "MISSING_TEST_A",
                        "Part A test trial must be submitted before completion."));
        TmtTrial trialB = tmtTrialRepository.findTopByAttemptIdAndPartTypeOrderByIdDesc(attemptId, "TEST_B")
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Missing Part B", "MISSING_TEST_B",
                        "Part B test trial must be submitted before completion."));

        double timeASec = round2(trialA.getDurationMs() / 1000.0);
        double timeBSec = round2(trialB.getDurationMs() / 1000.0);
        double bMinusA = round2(timeBSec - timeASec);
        double bOverA = timeASec > 0 ? round2(timeBSec / timeASec) : 0.0;
        boolean completedA = "COMPLETED".equals(trialA.getStatus());
        boolean completedB = "COMPLETED".equals(trialB.getStatus());

        List<Map<String, Object>> tapSeriesA = buildTapSeries(tmtTapRepository.findByTrialIdOrderByTapIndexAsc(trialA.getId()));
        List<Map<String, Object>> tapSeriesB = buildTapSeries(tmtTapRepository.findByTrialIdOrderByTapIndexAsc(trialB.getId()));

        TmtNormEvaluation normEval = (completedA && completedB)
                ? normsService.evaluateForStudent(attempt.getStudent(), timeASec, timeBSec)
                : new TmtNormEvaluation(false, null, null, null, null, null, "Typical range for your age will appear once age norms are available");

        Map<String, Object> scores = new LinkedHashMap<>();
        scores.put("time_A", timeASec);
        scores.put("time_B", timeBSec);
        scores.put("errors_A", trialA.getErrorCount());
        scores.put("errors_B", trialB.getErrorCount());
        scores.put("B_minus_A", bMinusA);
        scores.put("B_over_A", bOverA);
        scores.put("completed_A", completedA);
        scores.put("completed_B", completedB);
        scores.put("tapSeriesA", tapSeriesA);
        scores.put("tapSeriesB", tapSeriesB);
        scores.put("normsAvailable", normEval.normsAvailable());
        if (normEval.band() != null) scores.put("normBand", normEval.band());
        if (normEval.zScoreA() != null) scores.put("zScoreA", normEval.zScoreA());
        if (normEval.zScoreB() != null) scores.put("zScoreB", normEval.zScoreB());
        if (normEval.sampleSizeN() != null) scores.put("normSampleN", normEval.sampleSizeN());
        scores.put("normNote", normEval.note());

        String resultCode = (completedA && completedB) ? "TMT_COMPLETE" : "TMT_INCOMPLETE";
        Result result = resultRepository.findByAttemptId(attemptId).orElseGet(Result::new);
        result.setAttempt(attempt);
        result.setStudent(attempt.getStudent());
        result.setTestDefinition(attempt.getTestDefinition());
        result.setResultCode(resultCode);
        result.setScores(scores);
        resultRepository.save(result);

        Instant now = Instant.now();
        attempt.setStatus("SUBMITTED");
        attempt.setSubmittedAt(now);
        attempt.setDurationSeconds((int) Math.max(1, Duration.between(attempt.getStartedAt(), now).getSeconds()));
        testAttemptRepository.save(attempt);

        reportDispatchService.enqueueReportGeneration(attemptId);

        return new TmtCompleteResponse(
                attemptId,
                "SUBMITTED",
                timeASec,
                timeBSec,
                trialA.getErrorCount(),
                trialB.getErrorCount(),
                bMinusA,
                bOverA,
                completedA,
                completedB,
                normEval
        );
    }

    private List<Map<String, Object>> buildTapSeries(List<TmtTap> taps) {
        List<Map<String, Object>> points = new ArrayList<>();
        int step = 0;
        double accumulatedWrongSec = 0.0;
        boolean hadWrongBeforeStep = false;
        for (TmtTap tap : taps) {
            double sec = round3(tap.getIntervalMs() / 1000.0);
            if (tap.isCorrect()) {
                step++;
                Map<String, Object> pt = new LinkedHashMap<>();
                pt.put("tap", step);
                pt.put("seconds", round3(sec + accumulatedWrongSec));
                pt.put("wrongTap", hadWrongBeforeStep);
                points.add(pt);
                accumulatedWrongSec = 0.0;
                hadWrongBeforeStep = false;
            } else {
                accumulatedWrongSec += sec;
                hadWrongBeforeStep = true;
            }
        }
        return points;
    }

    private TestAttempt loadOwnedTmtAttempt(Long studentId, Long attemptId) {
        TestAttempt attempt = testAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("TMT attempt not found."));
        if (!attempt.getStudent().getId().equals(studentId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Forbidden", "ATTEMPT_ACCESS_DENIED",
                    "You do not have access to this TMT attempt.");
        }
        return attempt;
    }

    private double round2(double v) { return Math.round(v * 100.0) / 100.0; }
    private double round3(double v) { return Math.round(v * 1000.0) / 1000.0; }
}
