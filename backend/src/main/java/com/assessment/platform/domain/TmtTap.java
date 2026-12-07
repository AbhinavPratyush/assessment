package com.assessment.platform.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "tmt_taps")
public class TmtTap {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trial_id", nullable = false)
    private TmtTrial trial;

    @Column(name = "tap_index", nullable = false)
    private int tapIndex;

    @Column(name = "expected_label", nullable = false)
    private String expectedLabel;

    @Column(name = "tapped_label", nullable = false)
    private String tappedLabel;

    @Column(nullable = false)
    private boolean correct;

    @Column(name = "t_ms", nullable = false)
    private double tMs;

    @Column(name = "interval_ms", nullable = false)
    private double intervalMs;

    @Column(nullable = false)
    private double x;

    @Column(nullable = false)
    private double y;

    public Long getId() { return id; }
    public TmtTrial getTrial() { return trial; }
    public void setTrial(TmtTrial trial) { this.trial = trial; }
    public int getTapIndex() { return tapIndex; }
    public void setTapIndex(int tapIndex) { this.tapIndex = tapIndex; }
    public String getExpectedLabel() { return expectedLabel; }
    public void setExpectedLabel(String expectedLabel) { this.expectedLabel = expectedLabel; }
    public String getTappedLabel() { return tappedLabel; }
    public void setTappedLabel(String tappedLabel) { this.tappedLabel = tappedLabel; }
    public boolean isCorrect() { return correct; }
    public void setCorrect(boolean correct) { this.correct = correct; }
    public double getTMs() { return tMs; }
    public void setTMs(double tMs) { this.tMs = tMs; }
    public double getIntervalMs() { return intervalMs; }
    public void setIntervalMs(double intervalMs) { this.intervalMs = intervalMs; }
    public double getX() { return x; }
    public void setX(double x) { this.x = x; }
    public double getY() { return y; }
    public void setY(double y) { this.y = y; }
}

