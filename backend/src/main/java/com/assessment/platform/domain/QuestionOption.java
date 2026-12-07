package com.assessment.platform.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "question_options")
public class QuestionOption {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Column(name = "option_key", nullable = false)
    private String optionKey;

    @Column(nullable = false)
    private String pole;

    @Column(name = "text_en", nullable = false)
    private String textEn;

    @Column(name = "text_hi", nullable = false)
    private String textHi;

    public Long getId() { return id; }
    public Question getQuestion() { return question; }
    public void setQuestion(Question question) { this.question = question; }
    public String getOptionKey() { return optionKey; }
    public void setOptionKey(String optionKey) { this.optionKey = optionKey; }
    public String getPole() { return pole; }
    public void setPole(String pole) { this.pole = pole; }
    public String getTextEn() { return textEn; }
    public void setTextEn(String textEn) { this.textEn = textEn; }
    public String getTextHi() { return textHi; }
    public void setTextHi(String textHi) { this.textHi = textHi; }
}

