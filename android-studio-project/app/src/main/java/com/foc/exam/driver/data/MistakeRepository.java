package com.foc.exam.driver.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.foc.exam.driver.model.MistakeItem;
import com.foc.exam.driver.model.Question;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class MistakeRepository {
    private static final String PREFS_NAME = "aeenran_mistakes_v1";
    private static final String KEY_MISTAKES = "saved_mistakes_json";

    public static class SavedMistakeRecord {
        public String questionId;
        public int wrongCount;
        public long lastWrongAt;

        public SavedMistakeRecord() {
        }

        public SavedMistakeRecord(String questionId, int wrongCount, long lastWrongAt) {
            this.questionId = questionId;
            this.wrongCount = wrongCount;
            this.lastWrongAt = lastWrongAt;
        }
    }

    private final SharedPreferences prefs;
    private final Gson gson = new Gson();

    public MistakeRepository(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public synchronized List<SavedMistakeRecord> getRecords() {
        String raw = prefs.getString(KEY_MISTAKES, null);
        if (raw == null || raw.isEmpty()) return new ArrayList<>();
        try {
            Type listType = new TypeToken<List<SavedMistakeRecord>>() {}.getType();
            List<SavedMistakeRecord> items = gson.fromJson(raw, listType);
            return items != null ? items : new ArrayList<>();
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private synchronized void saveRecords(List<SavedMistakeRecord> records) {
        prefs.edit().putString(KEY_MISTAKES, gson.toJson(records)).apply();
    }

    public synchronized void recordMistake(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) return;
        List<SavedMistakeRecord> records = getRecords();
        long now = System.currentTimeMillis();
        for (SavedMistakeRecord rec : records) {
            if (questionId.equals(rec.questionId)) {
                rec.wrongCount = Math.max(1, rec.wrongCount) + 1;
                rec.lastWrongAt = now;
                saveRecords(records);
                return;
            }
        }
        records.add(new SavedMistakeRecord(questionId, 1, now));
        saveRecords(records);
    }

    public synchronized void recordMistakesByQuestionTexts(List<MistakeItem> mistakes, QuestionRepository repo) {
        if (mistakes == null || mistakes.isEmpty() || repo == null) return;
        List<SavedMistakeRecord> records = getRecords();
        long now = System.currentTimeMillis();
        boolean changed = false;

        for (MistakeItem item : mistakes) {
            if (item == null || item.question == null) continue;
            Question matched = repo.findByQuestionText(item.question);
            if (matched == null || matched.id == null) continue;

            SavedMistakeRecord existing = null;
            for (SavedMistakeRecord rec : records) {
                if (matched.id.equals(rec.questionId)) {
                    existing = rec;
                    break;
                }
            }
            if (existing != null) {
                existing.wrongCount = Math.max(1, existing.wrongCount) + 1;
                existing.lastWrongAt = now;
            } else {
                records.add(new SavedMistakeRecord(matched.id, 1, now));
            }
            changed = true;
        }

        if (changed) {
            saveRecords(records);
        }
    }

    public synchronized void removeMistake(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) return;
        List<SavedMistakeRecord> records = getRecords();
        boolean removed = false;
        for (int i = records.size() - 1; i >= 0; i--) {
            if (questionId.equals(records.get(i).questionId)) {
                records.remove(i);
                removed = true;
            }
        }
        if (removed) {
            saveRecords(records);
        }
    }

    public synchronized List<String> getSavedMistakeIds() {
        List<SavedMistakeRecord> records = getRecords();
        List<String> ids = new ArrayList<>(records.size());
        for (SavedMistakeRecord rec : records) {
            if (rec != null && rec.questionId != null && !ids.contains(rec.questionId)) {
                ids.add(rec.questionId);
            }
        }
        return ids;
    }

    public synchronized int getMistakeCount() {
        return getSavedMistakeIds().size();
    }
}
