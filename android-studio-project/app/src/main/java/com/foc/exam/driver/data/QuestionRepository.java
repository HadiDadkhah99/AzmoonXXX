package com.foc.exam.driver.data;

import android.content.Context;

import com.foc.exam.driver.R;
import com.foc.exam.driver.model.Question;
import com.foc.exam.driver.model.SignCatalogItem;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class QuestionRepository {
    private static volatile QuestionRepository instance;
    private final Context appContext;
    private final List<Question> allQuestions;
    private final Map<String, Question> questionsById = new LinkedHashMap<>();
    private final Map<String, Question> questionsByText = new LinkedHashMap<>();

    private QuestionRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.allQuestions = loadFromAssets(this.appContext);
        for (Question q : this.allQuestions) {
            if (q != null) {
                if (q.id != null) {
                    questionsById.put(q.id, q);
                }
                if (q.question != null) {
                    questionsByText.put(q.question.trim(), q);
                }
            }
        }
    }

    public static QuestionRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (QuestionRepository.class) {
                if (instance == null) {
                    instance = new QuestionRepository(context);
                }
            }
        }
        return instance;
    }

    public String getCategoryLabel(String category) {
        if ("signs".equals(category)) return appContext.getString(R.string.cat_signs_title);
        if ("right_of_way".equals(category)) return appContext.getString(R.string.cat_right_of_way_title);
        if ("technical_safety".equals(category)) return appContext.getString(R.string.cat_technical_safety_title);
        if ("speed_highway".equals(category)) return appContext.getString(R.string.cat_speed_highway_title);
        if ("overtaking_parking".equals(category)) return appContext.getString(R.string.cat_overtaking_parking_title);
        if ("lights_pedestrians".equals(category)) return appContext.getString(R.string.cat_lights_pedestrians_title);
        return appContext.getString(R.string.category_fallback);
    }

    private List<Question> loadFromAssets(Context context) {
        try (InputStream is = context.getAssets().open("questions_db.json");
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            Type listType = new TypeToken<List<Question>>() {}.getType();
            List<Question> parsed = new Gson().fromJson(reader, listType);
            return parsed != null ? parsed : Collections.emptyList();
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public Question findById(String id) {
        if (id == null) return null;
        return questionsById.get(id);
    }

    public Question findByQuestionText(String questionText) {
        if (questionText == null) return null;
        return questionsByText.get(questionText.trim());
    }

    public List<Question> generateMistakesDeck(List<String> questionIds) {
        List<Question> pool = new ArrayList<>();
        if (questionIds != null) {
            for (String id : questionIds) {
                Question q = questionsById.get(id);
                if (q != null && !pool.contains(q)) {
                    pool.add(q);
                }
            }
        }
        Collections.shuffle(pool);
        return pool;
    }

    public int countByCategory(String category) {
        int count = 0;
        for (Question q : allQuestions) {
            if (category.equals(q.category)) count++;
        }
        return count;
    }

    public List<Question> generateExamDeck(String mode, String categoryFilter, int count) {
        if ("practice".equals(mode)) {
            List<Question> pool = new ArrayList<>();
            for (Question q : allQuestions) {
                if ("all".equals(categoryFilter) || categoryFilter.equals(q.category)) {
                    pool.add(q);
                }
            }
            Collections.shuffle(pool);
            int limit = Math.max(1, Math.min(count, pool.size()));
            return new ArrayList<>(pool.subList(0, limit));
        }

        // استاندارد ۳۰ سوالی آیین‌نامه
        Map<String, Integer> quotas = new LinkedHashMap<>();
        quotas.put("signs", 10);
        quotas.put("right_of_way", 6);
        quotas.put("lights_pedestrians", 4);
        quotas.put("speed_highway", 4);
        quotas.put("overtaking_parking", 3);
        quotas.put("technical_safety", 3);

        List<Question> selected = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : quotas.entrySet()) {
            List<Question> catPool = new ArrayList<>();
            for (Question q : allQuestions) {
                if (entry.getKey().equals(q.category)) {
                    catPool.add(q);
                }
            }
            Collections.shuffle(catPool);
            int take = Math.min(entry.getValue(), catPool.size());
            selected.addAll(catPool.subList(0, take));
        }
        Collections.shuffle(selected);
        return selected;
    }

    public List<SignCatalogItem> getUniqueSignsCatalog() {
        Map<String, SignCatalogItem> map = new LinkedHashMap<>();
        for (Question q : allQuestions) {
            if (!"sign".equals(q.scenarioType) || q.sceneConfig == null || q.sceneConfig.signKey == null) {
                continue;
            }
            String key = q.sceneConfig.signKey;
            if (!map.containsKey(key)) {
                String shape = q.sceneConfig.shape != null ? q.sceneConfig.shape : "circle";
                String group = q.sceneConfig.signGroup;
                if (group == null || group.isEmpty()) {
                    group = "info";
                    if ("triangle".equals(shape)) {
                        group = "warning";
                    } else if ("octagon".equals(shape) || "inverted_triangle".equals(shape) || "circle".equals(shape)) {
                        boolean isMandatory = key.startsWith("mandatory_")
                                || "roundabout_sign".equals(key)
                                || "one_way".equals(key)
                                || "bicycle_lane".equals(key)
                                || "min_speed_50".equals(key);
                        group = isMandatory ? "mandatory" : "prohibitory";
                    }
                }
                String title = (q.sceneConfig.signTitle != null && !q.sceneConfig.signTitle.isEmpty())
                        ? q.sceneConfig.signTitle
                        : ((q.options != null && q.correctIndex >= 0 && q.correctIndex < q.options.size())
                            ? q.options.get(q.correctIndex)
                            : key);
                map.put(key, new SignCatalogItem(key, shape, group, title, q.explanation, q.question));
            }
        }
        return new ArrayList<>(map.values());
    }
}
