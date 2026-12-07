package com.assessment.platform.service;

import com.assessment.platform.config.AuthenticatedPrincipal;
import com.assessment.platform.domain.*;
import com.assessment.platform.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AdminExportService {

    private final TestAttemptRepository testAttemptRepository;
    private final ResultRepository resultRepository;
    private final ReportRepository reportRepository;
    private final AnswerRepository answerRepository;
    private final QuestionFlagRepository questionFlagRepository;

    public AdminExportService(
            TestAttemptRepository testAttemptRepository,
            ResultRepository resultRepository,
            ReportRepository reportRepository,
            AnswerRepository answerRepository,
            QuestionFlagRepository questionFlagRepository
    ) {
        this.testAttemptRepository = testAttemptRepository;
        this.resultRepository = resultRepository;
        this.reportRepository = reportRepository;
        this.answerRepository = answerRepository;
        this.questionFlagRepository = questionFlagRepository;
    }

    /**
     * Minimal-PII cohort CSV: intentionally excludes names, emails, phones, and DOB.
     */
    @Transactional(readOnly = true)
    public String exportMinimalPiiCohortCsv(AuthenticatedPrincipal principal, Long schoolIdFilter) {
        Long effectiveSchoolId = AdminDashboardService.resolveEffectiveSchoolId(principal, schoolIdFilter);

        Map<Long, Result> resultsByAttempt = resultRepository.findAll().stream()
                .collect(Collectors.toMap(r -> r.getAttempt().getId(), Function.identity(), (a, b) -> a));
        Map<Long, Report> reportsByAttempt = reportRepository.findAll().stream()
                .collect(Collectors.toMap(r -> r.getAttempt().getId(), Function.identity(), (a, b) -> a));

        StringBuilder csv = new StringBuilder();
        csv.append("student_id,school_code,class_level,section,class_group,test_code,status,result_code,tmt_time_a,tmt_time_b,email_status\n");

        for (TestAttempt a : testAttemptRepository.findAll()) {
            Student s = a.getStudent();
            if (s.getDeletedAt() != null) continue;
            if (effectiveSchoolId != null && !s.getSchool().getId().equals(effectiveSchoolId)) continue;

            Result res = resultsByAttempt.get(a.getId());
            Report rep = reportsByAttempt.get(a.getId());
            String tmtA = "";
            String tmtB = "";
            if (res != null && "TMT-V1".equals(a.getTestDefinition().getCode()) && res.getScores() != null) {
                Object ta = res.getScores().get("time_A");
                Object tb = res.getScores().get("time_B");
                tmtA = ta == null ? "" : String.valueOf(ta);
                tmtB = tb == null ? "" : String.valueOf(tb);
            }

            csv.append(s.getId()).append(',')
                    .append(csvCell(s.getSchool().getCode())).append(',')
                    .append(s.getClassLevel()).append(',')
                    .append(csvCell(s.getSection())).append(',')
                    .append(csvCell(s.getClassGroup().getCode())).append(',')
                    .append(csvCell(a.getTestDefinition().getCode())).append(',')
                    .append(csvCell(a.getStatus())).append(',')
                    .append(csvCell(res == null ? "" : res.getResultCode())).append(',')
                    .append(csvCell(tmtA)).append(',')
                    .append(csvCell(tmtB)).append(',')
                    .append(csvCell(rep == null ? "" : rep.getEmailStatus()))
                    .append('\n');
        }
        return csv.toString();
    }

    /**
     * Pilot item-analysis CSV for psychometric reliability & confusing-item diagnostics.
     */
    @Transactional(readOnly = true)
    public String exportPilotItemAnalysisCsv(AuthenticatedPrincipal principal, Long schoolIdFilter) {
        Long effectiveSchoolId = AdminDashboardService.resolveEffectiveSchoolId(principal, schoolIdFilter);

        Set<String> flaggedKeys = questionFlagRepository.findAll().stream()
                .map(f -> f.getAttempt().getId() + ":" + f.getQuestion().getId())
                .collect(Collectors.toSet());

        StringBuilder csv = new StringBuilder();
        csv.append("student_id,class_level,attempt_id,external_item_id,dimension,block_number,shown_order,chosen_pole,response_time_ms,language_used,confusing_flag\n");

        for (Answer ans : answerRepository.findAll()) {
            TestAttempt attempt = ans.getAttempt();
            Student s = attempt.getStudent();
            if (s.getDeletedAt() != null) continue;
            if (effectiveSchoolId != null && !s.getSchool().getId().equals(effectiveSchoolId)) continue;

            boolean confusing = flaggedKeys.contains(attempt.getId() + ":" + ans.getQuestion().getId());
            csv.append(s.getId()).append(',')
                    .append(s.getClassLevel()).append(',')
                    .append(attempt.getId()).append(',')
                    .append(ans.getQuestion().getExternalItemId()).append(',')
                    .append(csvCell(ans.getQuestion().getDimension())).append(',')
                    .append(ans.getBlockNumber()).append(',')
                    .append(csvCell(ans.getShownOrder())).append(',')
                    .append(csvCell(ans.getChosenPole())).append(',')
                    .append(ans.getResponseTimeMs() == null ? 0 : ans.getResponseTimeMs()).append(',')
                    .append(csvCell(attempt.getLanguageUsed())).append(',')
                    .append(confusing)
                    .append('\n');
        }
        return csv.toString();
    }

    private String csvCell(String val) {
        if (val == null) return "";
        String escaped = val.replace("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
    }
}

