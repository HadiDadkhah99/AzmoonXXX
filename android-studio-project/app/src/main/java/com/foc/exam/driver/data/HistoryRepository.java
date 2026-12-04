package com.foc.exam.driver.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.foc.exam.driver.model.ExamHistoryItem;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class HistoryRepository {
    private static final String PREFS_NAME = "aeenran_prefs_v1";
    private static final String KEY_HISTORY = "history_json";
    private static final String KEY_SOUND = "sound_enabled";
    private static final String KEY_RENDER_MODE = "render_mode";

    private final SharedPreferences prefs;
    private final Gson gson = new Gson();

    public HistoryRepository(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public List<ExamHistoryItem> getHistory() {
        String raw = prefs.getString(KEY_HISTORY, null);
        if (raw == null || raw.isEmpty()) return new ArrayList<>();
        try {
            Type listType = new TypeToken<List<ExamHistoryItem>>() {}.getType();
            List<ExamHistoryItem> items = gson.fromJson(raw, listType);
            return items != null ? items : new ArrayList<>();
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    public void saveResult(ExamHistoryItem item) {
        List<ExamHistoryItem> list = getHistory();
        list.add(0, item);
        if (list.size() > 30) {
            list = new ArrayList<>(list.subList(0, 30));
        }
        prefs.edit().putString(KEY_HISTORY, gson.toJson(list)).apply();
    }

    public void clearHistory() {
        prefs.edit().remove(KEY_HISTORY).apply();
    }

    public Integer getBestPercentForCategory(String categoryKey) {
        Integer best = null;
        for (ExamHistoryItem item : getHistory()) {
            if (categoryKey.equals(item.category)) {
                int pct = item.getPercent();
                if (best == null || pct > best) best = pct;
            }
        }
        return best;
    }

    public boolean isSoundEnabled() {
        return prefs.getBoolean(KEY_SOUND, true);
    }

    public void setSoundEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_SOUND, enabled).apply();
    }

    public String getRenderMode() {
        return prefs.getString(KEY_RENDER_MODE, "3d");
    }

    public void setRenderMode(String mode) {
        prefs.edit().putString(KEY_RENDER_MODE, mode).apply();
    }
}
