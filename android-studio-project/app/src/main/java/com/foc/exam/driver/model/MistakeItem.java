package com.foc.exam.driver.model;

import java.io.Serializable;

public class MistakeItem implements Serializable {
    public String question;
    public String chosen;
    public String correct;
    public String explanation;

    public MistakeItem() {
    }

    public MistakeItem(String question, String chosen, String correct, String explanation) {
        this.question = question;
        this.chosen = chosen;
        this.correct = correct;
        this.explanation = explanation;
    }
}
