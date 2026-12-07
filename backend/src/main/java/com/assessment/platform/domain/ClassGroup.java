package com.assessment.platform.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "class_groups")
public class ClassGroup {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(name = "min_class", nullable = false)
    private int minClass;

    @Column(name = "max_class", nullable = false)
    private int maxClass;

    @Column(nullable = false)
    private String description;

    public Long getId() { return id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public int getMinClass() { return minClass; }
    public void setMinClass(int minClass) { this.minClass = minClass; }
    public int getMaxClass() { return maxClass; }
    public void setMaxClass(int maxClass) { this.maxClass = maxClass; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}

