package com.foc.exam.driver.model;

public class SignCatalogItem {
    public String signKey;
    public String shape;
    public String group;
    public String title;
    public String explanation;
    public String question;

    public SignCatalogItem(String signKey, String shape, String group, String title, String explanation, String question) {
        this.signKey = signKey;
        this.shape = shape;
        this.group = group;
        this.title = title;
        this.explanation = explanation;
        this.question = question;
    }
}
