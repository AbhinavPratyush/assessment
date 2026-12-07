package com.assessment.platform.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "test_definitions")
public class TestDefinition {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(name = "module_type", nullable = false)
    private String moduleType;

    @Column(nullable = false)
    private String version;

    @Column(name = "name_en", nullable = false)
    private String nameEn;

    @Column(name = "name_hi", nullable = false)
    private String nameHi;

    @Column(name = "description_en", nullable = false)
    private String descriptionEn;

    @Column(name = "description_hi", nullable = false)
    private String descriptionHi;

    @Column(name = "estimated_minutes", nullable = false)
    private int estimatedMinutes;

    @Column(name = "question_count", nullable = false)
    private int questionCount;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getModuleType() { return moduleType; }
    public String getVersion() { return version; }
    public String getNameEn() { return nameEn; }
    public String getNameHi() { return nameHi; }
    public String getDescriptionEn() { return descriptionEn; }
    public String getDescriptionHi() { return descriptionHi; }
    public int getEstimatedMinutes() { return estimatedMinutes; }
    public int getQuestionCount() { return questionCount; }
    public void setQuestionCount(int questionCount) { this.questionCount = questionCount; }
    public boolean isActive() { return active; }
}

