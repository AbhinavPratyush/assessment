package com.assessment.platform.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "consents")
public class Consent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Column(name = "parent_name", nullable = false)
    private String parentName;

    @Column(name = "text_version", nullable = false)
    private String textVersion;

    @Column(nullable = false)
    private String language;

    @Column(name = "accepted_at", nullable = false)
    private Instant acceptedAt;

    private String ip;

    @Column(name = "user_agent")
    private String userAgent;

    public Long getId() { return id; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public String getParentName() { return parentName; }
    public void setParentName(String parentName) { this.parentName = parentName; }
    public String getTextVersion() { return textVersion; }
    public void setTextVersion(String textVersion) { this.textVersion = textVersion; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public Instant getAcceptedAt() { return acceptedAt; }
    public void setAcceptedAt(Instant acceptedAt) { this.acceptedAt = acceptedAt; }
    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }
    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }
}

