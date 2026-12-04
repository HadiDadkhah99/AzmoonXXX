package com.foc.exam.driver.model;

import java.util.List;

public class Question {
    public String id;
    public String category;
    public String scenarioType;
    public SceneConfig sceneConfig;
    public String question;
    public List<String> options;
    public int correctIndex;
    public String explanation;
}
