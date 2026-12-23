package com.foc.exam.driver.model;

public class EnterCodeModel {

    private char s1 = '•', s2 = '•', s3 = '•', s4 = '•';
    private String text="";

    public void fix(String text) {
        String safe = text != null ? text : "";
        //save last text
        this.text = safe;

        //clear
        clear();

        if (safe.length() > 4 || safe.isEmpty())
            return;


        for (int i = 0; i < text.length(); i++) {

            if (i == 0)
                s1 = text.charAt(i);
            else if (i == 1)
                s2 = text.charAt(i);
            else if (i == 2)
                s3 = text.charAt(i);
            else if (i == 3)
                s4 = text.charAt(i);

        }


    }

    private void clear() {
        s1 = '•';
        s2 = '•';
        s3 = '•';
        s4 = '•';
    }


    public String getS1() {
        return String.valueOf(s1);
    }

    public String getS2() {
        return String.valueOf(s2);
    }

    public String getS3() {
        return String.valueOf(s3);
    }


    public String getS4() {
        return String.valueOf(s4);
    }

    public String getText() {
        return text;
    }
}
