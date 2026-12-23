package com.assessment.platform.service;

import com.assessment.platform.config.AppProperties;
import com.assessment.platform.domain.*;
import com.assessment.platform.dto.AttemptDtos.*;
import com.assessment.platform.repository.*;
import com.assessment.platform.scoring.ScoringResult;
import com.assessment.platform.scoring.ScoringStrategy;
import com.assessment.platform.scoring.TestModule;
import com.assessment.platform.report.ReportDispatchService;
import com.assessment.platform.service.exception.ApiException;
import com.assessment.platform.service.exception.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AttemptService {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final SecureRandom RANDOM = new SecureRandom();

    private final StudentRepository studentRepository;
    private final TestDefinitionRepository testDefinitionRepository;
    private final TestAttemptRepository testAttemptRepository;
    private final QuestionRepository questionRepository;
    private final AnswerRepository answerRepository;
    private final QuestionFlagRepository questionFlagRepository;
    private final ResultRepository resultRepository;
    private final ReportDispatchService reportDispatchService;
    private final AppProperties appProperties;
    private final Map<String, TestModule> modulesByCode;
    private final Map<String, ScoringStrategy> strategiesByCode;

    public AttemptService(
            StudentRepository studentRepository,
            TestDefinitionRepository testDefinitionRepository,
            TestAttemptRepository testAttemptRepository,
            QuestionRepository questionRepository,
            AnswerRepository answerRepository,
            QuestionFlagRepository questionFlagRepository,
            ResultRepository resultRepository,
            ReportDispatchService reportDispatchService,
            AppProperties appProperties,
            List<TestModule> modules,
            List<ScoringStrategy> strategies
    ) {
        this.studentRepository = studentRepository;
        this.testDefinitionRepository = testDefinitionRepository;
        this.testAttemptRepository = testAttemptRepository;
        this.questionRepository = questionRepository;
        this.answerRepository = answerRepository;
        this.questionFlagRepository = questionFlagRepository;
        this.resultRepository = resultRepository;
        this.reportDispatchService = reportDispatchService;
        this.appProperties = appProperties;
        this.modulesByCode = modules.stream().collect(Collectors.toMap(TestModule::getTestCode, Function.identity()));
        this.strategiesByCode = strategies.stream().collect(Collectors.toMap(ScoringStrategy::getTestCode, Function.identity()));
    }

    @Transactional
    public AttemptStateResponse startOrResume(Long studentId, String testCode, String languageUsed) {
        Student student = studentRepository.findActiveById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student account not found."));
        TestDefinition def = testDefinitionRepository.findByCode(testCode)
                .filter(TestDefinition::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment not found: " + testCode));

        TestModule module = modulesByCode.get(testCode);
        if (module != null) {
            module.validateCanStart(student);
        }

        List<TestAttempt> existingAttempts = testAttemptRepository.findByStudentIdOrderByStartedAtDesc(studentId).stream()
                .filter(a -> a.getTestDefinition().getId().equals(def.getId()))
                .toList();

        Optional<TestAttempt> inProgress = existingAttempts.stream()
                .filter(a -> "IN_PROGRESS".equals(a.getStatus()))
                .findFirst();

        if (inProgress.isPresent()) {
            return buildStateResponse(inProgress.get());
        }

        if (existingAttempts.stream().anyMatch(a -> "SUBMITTED".equals(a.getStatus()))) {
            throw new ApiException(HttpStatus.CONFLICT, "Already Completed", "TEST_ALREADY_COMPLETED",
                    "You have already completed this assessment.");
        }

        if (!"TMT".equals(def.getModuleType())) {
            LocalDate todayIst = LocalDate.now(IST);
            long submittedToday = testAttemptRepository.countSubmittedBetween(
                    studentId,
                    todayIst.atStartOfDay(IST).toInstant(),
                    todayIst.plusDays(1).atStartOfDay(IST).toInstant()
            );
            if (submittedToday >= student.getSchool().getMaxTestsPerDay()) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Daily Limit Reached", "DAILY_LIMIT_REACHED",
                        "Daily assessment limit reached for today. Please continue tomorrow.");
            }
        }

        TestAttempt attempt = new TestAttempt();
        attempt.setStudent(student);
        attempt.setTestDefinition(def);
        attempt.setStatus("IN_PROGRESS");
        attempt.setLanguageUsed(languageUsed == null ? "EN" : languageUsed);
        attempt.setStartedAt(Instant.now());

        if ("QUESTIONNAIRE".equals(def.getModuleType())) {
            List<Question> questions = questionRepository.findActiveWithOptionsByTestDefinitionId(def.getId());
            if (questions.isEmpty()) {
                throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Questions Unavailable", "NO_ACTIVE_QUESTIONS",
                        "Assessment items have not been loaded yet.");
            }
            attempt.setMetadata(Map.of("deck", buildShuffledDeck(questions)));
        } else {
            attempt.setMetadata(Map.of());
        }

        attempt = testAttemptRepository.save(attempt);
        return buildStateResponse(attempt);
    }

    @Transactional(readOnly = true)
    public AttemptStateResponse getAttemptState(Long studentId, Long attemptId) {
        TestAttempt attempt = loadOwnedAttempt(studentId, attemptId);
        return buildStateResponse(attempt);
    }

    @Transactional
    public SavedAnswerDto saveAnswer(Long studentId, Long attemptId, SaveAnswerRequest req) {
        TestAttempt attempt = loadOwnedAttempt(studentId, attemptId);
        if (!"IN_PROGRESS".equals(attempt.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "Attempt Closed", "ATTEMPT_NOT_IN_PROGRESS",
                    "This assessment attempt has already been submitted.");
        }

        Map<String, Object> deckEntry = findDeckEntry(attempt, req.questionId())
                .orElseThrow(() -> new ResourceNotFoundException("Question is not part of this attempt."));

        Question question = questionRepository.findById(req.questionId())
                .orElseThrow(() -> new ResourceNotFoundException("Question not found."));
        QuestionOption chosen = question.getOptions().stream()
                .filter(o -> o.getId().equals(req.chosenOptionId()))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid Option", "INVALID_OPTION",
                        "Selected option does not belong to this question."));

        Answer answer = answerRepository.findByAttemptIdAndQuestionId(attemptId, req.questionId())
                .orElseGet(Answer::new);
        answer.setAttempt(attempt);
        answer.setQuestion(question);
        answer.setChosenOption(chosen);
        answer.setChosenPole(chosen.getPole());
        answer.setShownOrder(String.valueOf(deckEntry.get("shownOrder")));
        answer.setBlockNumber(((Number) deckEntry.get("blockNumber")).intValue());
        answer.setDisplayIndex(((Number) deckEntry.get("displayIndex")).intValue());
        answer.setResponseTimeMs(Math.max(0L, req.responseTimeMs()));
        answer.setAnsweredAt(Instant.now());
        answerRepository.save(answer);

        if (req.languageUsed() != null) {
            attempt.setLanguageUsed(req.languageUsed());
            testAttemptRepository.save(attempt);
        }

        return new SavedAnswerDto(chosen.getId(), answer.getShownOrder(), answer.getResponseTimeMs());
    }

    @Transactional
    public void flagQuestion(Long studentId, Long attemptId, FlagQuestionRequest req) {
        if (!appProperties.isPilotMode()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Pilot Disabled", "PILOT_MODE_DISABLED",
                    "Question flagging is only available in pilot mode.");
        }
        TestAttempt attempt = loadOwnedAttempt(studentId, attemptId);
        Question question = questionRepository.findById(req.questionId())
                .orElseThrow(() -> new ResourceNotFoundException("Question not found."));

        QuestionFlag flag = questionFlagRepository.findByAttemptIdAndQuestionId(attemptId, req.questionId())
                .orElseGet(QuestionFlag::new);
        flag.setAttempt(attempt);
        flag.setQuestion(question);
        flag.setStudent(attempt.getStudent());
        flag.setLanguageUsed(req.languageUsed() == null ? attempt.getLanguageUsed() : req.languageUsed());
        flag.setNote(req.note());
        questionFlagRepository.save(flag);
    }

    @Transactional
    public SubmitAttemptResponse submitAttempt(Long studentId, Long attemptId) {
        TestAttempt attempt = loadOwnedAttempt(studentId, attemptId);
        if ("SUBMITTED".equals(attempt.getStatus())) {
            int count = (int) answerRepository.countByAttemptId(attemptId);
            return new SubmitAttemptResponse(attempt.getId(), "SUBMITTED", count, true);
        }

        List<Map<String, Object>> deck = extractDeck(attempt);
        List<Answer> answers = answerRepository.findByAttemptIdWithDetails(attemptId);
        if (answers.size() < deck.size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Incomplete Questionnaire", "INCOMPLETE_ANSWERS",
                    "Please answer all " + deck.size() + " questions before submitting (" + answers.size() + " answered).");
        }

        String testCode = attempt.getTestDefinition().getCode();
        ScoringStrategy strategy = Optional.ofNullable(strategiesByCode.get(testCode))
                .orElseThrow(() -> new IllegalStateException("No ScoringStrategy registered for testCode=" + testCode));

        ScoringResult scoringResult = strategy.score(attempt, answers);

        Result result = resultRepository.findByAttemptId(attemptId).orElseGet(Result::new);
        result.setAttempt(attempt);
        result.setStudent(attempt.getStudent());
        result.setTestDefinition(attempt.getTestDefinition());
        result.setResultCode(scoringResult.resultCode());
        result.setScores(scoringResult.scores());
        resultRepository.save(result);

        Instant now = Instant.now();
        attempt.setStatus("SUBMITTED");
        attempt.setSubmittedAt(now);
        attempt.setDurationSeconds((int) Math.max(1, Duration.between(attempt.getStartedAt(), now).getSeconds()));
        testAttemptRepository.save(attempt);

        reportDispatchService.enqueueReportGeneration(attemptId);

        return new SubmitAttemptResponse(attempt.getId(), "SUBMITTED", answers.size(), true);
    }

    private TestAttempt loadOwnedAttempt(Long studentId, Long attemptId) {
        TestAttempt attempt = testAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment attempt not found."));
        if (!attempt.getStudent().getId().equals(studentId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Forbidden", "ATTEMPT_ACCESS_DENIED",
                    "You do not have access to this assessment attempt.");
        }
        return attempt;
    }

    private List<Map<String, Object>> buildShuffledDeck(List<Question> questions) {
        Map<Integer, List<Question>> byBlock = questions.stream()
                .collect(Collectors.groupingBy(Question::getBlockNumber, TreeMap::new, Collectors.toList()));

        List<Map<String, Object>> deck = new ArrayList<>();
        int displayIndex = 0;
        for (Map.Entry<Integer, List<Question>> entry : byBlock.entrySet()) {
            List<Question> blockItems = new ArrayList<>(entry.getValue());
            Collections.shuffle(blockItems, RANDOM);
            for (Question q : blockItems) {
                String shownOrder = RANDOM.nextBoolean() ? "AB" : "BA";
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("questionId", q.getId());
                item.put("blockNumber", entry.getKey());
                item.put("displayIndex", displayIndex++);
                item.put("shownOrder", shownOrder);
                deck.add(item);
            }
        }
        return deck;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> extractDeck(TestAttempt attempt) {
        if (attempt.getMetadata() == null || !attempt.getMetadata().containsKey("deck")) {
            return List.of();
        }
        return (List<Map<String, Object>>) attempt.getMetadata().get("deck");
    }

    private Optional<Map<String, Object>> findDeckEntry(TestAttempt attempt, Long questionId) {
        return extractDeck(attempt).stream()
                .filter(m -> ((Number) m.get("questionId")).longValue() == questionId)
                .findFirst();
    }

    private AttemptStateResponse buildStateResponse(TestAttempt attempt) {
        List<Map<String, Object>> deck = extractDeck(attempt);
        Map<Long, Question> questionsById = questionRepository
                .findActiveWithOptionsByTestDefinitionId(attempt.getTestDefinition().getId())
                .stream()
                .collect(Collectors.toMap(Question::getId, Function.identity()));

        List<AttemptQuestionDto> items = new ArrayList<>();
        for (Map<String, Object> entry : deck) {
            Long qId = ((Number) entry.get("questionId")).longValue();
            Question q = questionsById.get(qId);
            if (q == null) continue;
            String shownOrder = String.valueOf(entry.get("shownOrder"));
            QuestionOption optA = q.getOptions().stream().filter(o -> "A".equals(o.getOptionKey())).findFirst().orElseThrow();
            QuestionOption optB = q.getOptions().stream().filter(o -> "B".equals(o.getOptionKey())).findFirst().orElseThrow();
            List<QuestionOption> ordered = "BA".equals(shownOrder) ? List.of(optB, optA) : List.of(optA, optB);
            List<OptionDisplayDto> optionDtos = ordered.stream()
                    .map(o -> new OptionDisplayDto(o.getId(), o.getTextEn(), o.getTextHi()))
                    .toList();
            items.add(new AttemptQuestionDto(
                    q.getId(),
                    ((Number) entry.get("blockNumber")).intValue(),
                    ((Number) entry.get("displayIndex")).intValue(),
                    shownOrder,
                    optionDtos
            ));
        }

        Map<Long, SavedAnswerDto> saved = answerRepository.findByAttemptIdWithDetails(attempt.getId()).stream()
                .collect(Collectors.toMap(
                        a -> a.getQuestion().getId(),
                        a -> new SavedAnswerDto(a.getChosenOption().getId(), a.getShownOrder(), a.getResponseTimeMs())
                ));

        List<Long> flaggedIds = questionFlagRepository.findByAttemptId(attempt.getId()).stream()
                .map(f -> f.getQuestion().getId())
                .toList();

        return new AttemptStateResponse(
                attempt.getId(),
                attempt.getTestDefinition().getCode(),
                attempt.getStatus(),
                attempt.getLanguageUsed(),
                items.size(),
                items,
                saved,
                flaggedIds
        );
    }
}
