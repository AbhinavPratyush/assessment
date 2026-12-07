package com.assessment.platform.scoring;

import com.assessment.platform.domain.Student;
import org.springframework.stereotype.Component;

@Component
public class QuestionnaireTestModule implements TestModule {

    @Override
    public String getTestCode() {
        return "PTI-DRAFT-2";
    }

    @Override
    public String getModuleType() {
        return "QUESTIONNAIRE";
    }

    @Override
    public void validateCanStart(Student student) {
        // Questionnaire is available for all verified students in classes 8-12.
    }
}

