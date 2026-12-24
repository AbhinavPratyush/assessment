package com.assessment.platform.service;

import com.assessment.platform.domain.Question;
import com.assessment.platform.domain.QuestionOption;
import com.assessment.platform.domain.TestDefinition;
import com.assessment.platform.repository.QuestionRepository;
import com.assessment.platform.repository.TestDefinitionRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class QuestionnaireSeedImporter implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(QuestionnaireSeedImporter.class);

    private final TestDefinitionRepository testDefinitionRepository;
    private final QuestionRepository questionRepository;
    private final ObjectMapper objectMapper;
    private final String seedPath;

    public QuestionnaireSeedImporter(
            TestDefinitionRepository testDefinitionRepository,
            QuestionRepository questionRepository,
            ObjectMapper objectMapper,
            @Value("${SEED_QUESTIONNAIRE_PATH:}") String seedPath
    ) {
        this.testDefinitionRepository = testDefinitionRepository;
        this.questionRepository = questionRepository;
        this.objectMapper = objectMapper;
        this.seedPath = seedPath;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        importSeed();
    }

    @Transactional
    public int importSeed() {
        try (InputStream is = openSeedStream()) {
            JsonNode root = objectMapper.readTree(is);
            String code = root.path("code").asText("PTI-DRAFT-2");
            TestDefinition def = testDefinitionRepository.findByCode(code)
                    .orElseThrow(() -> new IllegalStateException("Missing test_definition row for code=" + code));

            JsonNode items = root.path("items");
            if (def.getQuestionCount() >= items.size()
                    && questionRepository.countByTestDefinitionId(def.getId()) >= items.size()) {
                log.info("Questionnaire seed already present ({} items) for code={}; skipping re-import", items.size(), code);
                return items.size();
            }
            int count = 0;
            for (JsonNode item : items) {
                int itemId = item.path("id").asInt();
                String dim = item.path("dim").asText();
                int blockNumber = ((itemId - 1) / 30) + 1;

                Question question = questionRepository
                        .findByTestDefinitionIdAndExternalItemId(def.getId(), itemId)
                        .orElseGet(Question::new);
                question.setTestDefinition(def);
                question.setExternalItemId(itemId);
                question.setDimension(dim);
                question.setBlockNumber(blockNumber);
                question.setActive(true);
                question.setUpdatedAt(Instant.now());

                Map<String, QuestionOption> existingOptions = question.getOptions().stream()
                        .collect(Collectors.toMap(QuestionOption::getOptionKey, Function.identity()));

                upsertOption(question, existingOptions, "A", item.path("A"));
                upsertOption(question, existingOptions, "B", item.path("B"));

                questionRepository.save(question);
                count++;
            }

            def.setQuestionCount(count);
            testDefinitionRepository.save(def);
            log.info("Imported/verified {} questionnaire items for code={}", count, code);
            return count;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to import questionnaire seed", e);
        }
    }

    private void upsertOption(Question q, Map<String, QuestionOption> existing, String key, JsonNode node) {
        QuestionOption opt = existing.get(key);
        if (opt == null) {
            opt = new QuestionOption();
            opt.setQuestion(q);
            opt.setOptionKey(key);
            q.getOptions().add(opt);
        }
        opt.setPole(node.path("pole").asText());
        opt.setTextEn(node.path("en").asText());
        opt.setTextHi(node.path("hi").asText());
    }

    private InputStream openSeedStream() throws IOException {
        if (seedPath != null && !seedPath.isBlank()) {
            Path external = Path.of(seedPath);
            if (Files.exists(external)) {
                return Files.newInputStream(external);
            }
        }
        Path workspaceSeed = Path.of("questionnaire.seed.json");
        if (Files.exists(workspaceSeed)) {
            return Files.newInputStream(workspaceSeed);
        }
        return new ClassPathResource("seed/questionnaire.seed.json").getInputStream();
    }
}

