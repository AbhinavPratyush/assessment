package com.assessment.platform.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "schools")
public class School {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String code;

    private String city;

    private String board = "CBSE";

    @Column(name = "is_custom", nullable = false)
    private boolean custom = false;

    @Column(name = "max_tests_per_day", nullable = false)
    private int maxTestsPerDay = 1;

    @Column(name = "tmt_retake_days", nullable = false)
    private int tmtRetakeDays = 30;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getBoard() { return board; }
    public void setBoard(String board) { this.board = board; }
    public boolean isCustom() { return custom; }
    public void setCustom(boolean custom) { this.custom = custom; }
    public int getMaxTestsPerDay() { return maxTestsPerDay; }
    public void setMaxTestsPerDay(int maxTestsPerDay) { this.maxTestsPerDay = maxTestsPerDay; }
    public int getTmtRetakeDays() { return tmtRetakeDays; }
    public void setTmtRetakeDays(int tmtRetakeDays) { this.tmtRetakeDays = tmtRetakeDays; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Instant getCreatedAt() { return createdAt; }
}

