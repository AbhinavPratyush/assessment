package com.assessment.platform.scoring;

import com.assessment.platform.domain.Student;

public interface TestModule {
    String getTestCode();
    String getModuleType();
    void validateCanStart(Student student);
}

