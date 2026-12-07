package com.assessment.platform.service;

import com.assessment.platform.domain.Question;
import com.assessment.platform.domain.QuestionOption;
import com.assessment.platform.domain.TestDefinition;
import com.assessment.platform.dto.AdminDtos.AdminQuestionDto;
import com.assessment.platform.dto.AdminDtos.AdminQuestionUpsertRequest;
import com.assessment.platform.repository.QuestionRepository;
import com.assessment.platform.repository.TestDefinitionRepository;
import com.assessment.platform.service.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class AdminQuestionService {

    private final QuestionRepository questionRepository;
    private final TestDefinitionRepository testDefinitionRepository;
    private final QuestionnaireSeedImporter seedImporter;

    public AdminQuestionService(
            QuestionRepository questionRepository,
            TestDefinitionRepository testDefinitionRepository,
            QuestionnaireSeedImporter seedImporter
    ) {
        this.questionRepository = questionRepository;
        this.testDefinitionRepository = testDefinitionRepository;
        this.seedImporter = seedImporter;
    }

    @Transactional(readOnly = true)
    public List<AdminQuestionDto> listAll() {
        TestDefinition def = testDefinitionRepository.findByCode("PTI-DRAFT-2")
                .orElseThrow(() -> new ResourceNotFoundException("Test definition PTI-DRAFT-2 not found."));
        return questionRepository.findByTestDefinitionIdOrderByExternalItemIdAsc(def.getId()).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public AdminQuestionDto create(AdminQuestionUpsertRequest req) {
        TestDefinition def = testDefinitionRepository.findByCode("PTI-DRAFT-2")
                .orElseThrow(() -> new ResourceNotFoundException("Test definition PTI-DRAFT-2 not found."));
        Question q = new Question();
        q.setTestDefinition(def);
        applyFields(q, req);
        return toDto(questionRepository.save(q));
    }

    @Transactional
    public AdminQuestionDto update(Long id, AdminQuestionUpsertRequest req) {
        Question q = questionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found: " + id));
        applyFields(q, req);
        return toDto(questionRepository.save(q));
    }

    @Transactional
    public int reimportSeed() {
        return seedImporter.importSeed();
    }

    private void applyFields(Question q, AdminQuestionUpsertRequest req) {
        q.setExternalItemId(req.externalItemId());
        q.setDimension(req.dimension());
        q.setBlockNumber(req.blockNumber());
        q.setActive(req.active());
        q.setUpdatedAt(Instant.now());

        QuestionOption optA = q.getOptions().stream().filter(o -> "A".equals(o.getOptionKey())).findFirst().orElseGet(() -> {
            QuestionOption o = new QuestionOption();
            o.setQuestion(q);
            o.setOptionKey("A");
            q.getOptions().add(o);
            return o;
        });
        optA.setPole(req.poleA());
        optA.setTextEn(req.textEnA());
        optA.setTextHi(req.textHiA());

        QuestionOption optB = q.getOptions().stream().filter(o -> "B".equals(o.getOptionKey())).findFirst().orElseGet(() -> {
            QuestionOption o = new QuestionOption();
            o.setQuestion(q);
            o.setOptionKey("B");
            q.getOptions().add(o);
            return o;
        });
        optB.setPole(req.poleB());
        optB.setTextEn(req.textEnB());
        optB.setTextHi(req.textHiB());
    }

    private AdminQuestionDto toDto(Question q) {
        QuestionOption a = q.getOptions().stream().filter(o -> "A".equals(o.getOptionKey())).findFirst().orElse(new QuestionOption());
        QuestionOption b = q.getOptions().stream().filter(o -> "B".equals(o.getOptionKey())).findFirst().orElse(new QuestionOption());
        return new AdminQuestionDto(
                q.getId(),
                q.getExternalItemId(),
                q.getDimension(),
                q.getBlockNumber(),
                q.isActive(),
                a.getPole(),
                a.getTextEn(),
                a.getTextHi(),
                b.getPole(),
                b.getTextEn(),
                b.getTextHi()
        );
    }
}

