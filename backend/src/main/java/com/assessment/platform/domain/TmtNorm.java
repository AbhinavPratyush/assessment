package com.assessment.platform.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "tmt_norms")
public class TmtNorm {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "age_years", nullable = false)
    private int ageYears;

    @Column(nullable = false)
    private String metric;

    @Column(nullable = false)
    private double mean;

    @Column(nullable = false)
    private double sd;

    @Column(nullable = false)
    private int n;

    @Column(nullable = false)
    private String scale = "raw";

    @Column(nullable = false)
    private String source;

    @Column(nullable = false)
    private String version;

    @Column(name = "imported_at", nullable = false)
    private Instant importedAt = Instant.now();

    public Long getId() { return id; }
    public int getAgeYears() { return ageYears; }
    public void setAgeYears(int ageYears) { this.ageYears = ageYears; }
    public String getMetric() { return metric; }
    public void setMetric(String metric) { this.metric = metric; }
    public double getMean() { return mean; }
    public void setMean(double mean) { this.mean = mean; }
    public double getSd() { return sd; }
    public void setSd(double sd) { this.sd = sd; }
    public int getN() { return n; }
    public void setN(int n) { this.n = n; }
    public String getScale() { return scale; }
    public void setScale(String scale) { this.scale = scale; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }
    public Instant getImportedAt() { return importedAt; }
    public void setImportedAt(Instant importedAt) { this.importedAt = importedAt; }
}

