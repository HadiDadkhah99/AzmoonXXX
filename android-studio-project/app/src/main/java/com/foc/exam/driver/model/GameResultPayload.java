package com.foc.exam.driver.model;

import java.util.List;

public class GameResultPayload {
    public String title;
    public String mode;
    public String category;
    public String delivery;
    public int correct;
    public int total;
    public boolean passed;
    public List<MistakeItem> mistakes;
    public long timestamp;
}
