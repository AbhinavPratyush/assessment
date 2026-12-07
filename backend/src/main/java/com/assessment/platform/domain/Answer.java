package com.assessment.platform.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "answers")
public class Answer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attempt_id", nullable = false)
    private TestAttempt attempt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "chosen_option_id", nullable = false)
    private QuestionOption chosenOption;

    @Column(name = "chosen_pole", nullable = false)
    private String chosenPole;

    @Column(name = "shown_order", nullable = false)
    private String shownOrder;

    @Column(name = "block_number", nullable = false)
    private int blockNumber;

    @Column(name = "display_index", nullable = false)
    private int displayIndex;

    @Column(name = "response_time_ms")
    private Long responseTimeMs;

    @Column(name = "answered_at", nullable = false)
    private Instant answeredAt = Instant.now();

    public Long getId() { return id; }
    public TestAttempt getAttempt() { return attempt; }
    public void setAttempt(TestAttempt attempt) { this.attempt = attempt; }
    public Question getQuestion() { return question; }
    public void setQuestion(Question question) { this.question = question; }
    public QuestionOption getChosenOption() { return chosenOption; }
    public void setChosenOption(QuestionOption chosenOption) { this.chosenOption = chosenOption; }
    public String getChosenPole() { return chosenPole; }
    public void setChosenPole(String chosenPole) { this.chosenPole = chosenPole; }
    public String getShownOrder() { return shownOrder; }
    public void setShownOrder(String shownOrder) { this.shownOrder = shownOrder; }
    public int getBlockNumber() { return blockNumber; }
    public void setBlockNumber(int blockNumber) { this.blockNumber = blockNumber; }
    public int getDisplayIndex() { return displayIndex; }
    public void setDisplayIndex(int displayIndex) { this.displayIndex = displayIndex; }
    public Long getResponseTimeMs() { return responseTimeMs; }
    public void setResponseTimeMs(Long responseTimeMs) { this.responseTimeMs = responseTimeMs; }
    public Instant getAnsweredAt() { return answeredAt; }
    public void setAnsweredAt(Instant answeredAt) { this.answeredAt = answeredAt; }
}

