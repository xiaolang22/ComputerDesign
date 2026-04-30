package com.dao;

import com.google.gson.reflect.TypeToken;
import com.model.AlarmReview;
import com.util.IdGenerator;
import com.util.JsonFileUtil;
import java.lang.reflect.Type;
import java.util.List;

public class AlarmReviewDao {

    private final String filePath;
    private final IdGenerator idGen = new IdGenerator(1);
    private static final Type LIST_TYPE = new TypeToken<List<AlarmReview>>() {}.getType();

    public AlarmReviewDao(String dataDir) {
        this.filePath = dataDir + "/reviews.json";
        initIdGen();
    }

    private void initIdGen() {
        List<AlarmReview> reviews = findAll();
        for (AlarmReview r : reviews) {
            idGen.setIfGreater(r.getId());
        }
    }

    public synchronized List<AlarmReview> findAll() {
        return JsonFileUtil.readList(filePath, LIST_TYPE);
    }

    public synchronized AlarmReview save(AlarmReview review) {
        List<AlarmReview> reviews = findAll();
        if (review.getId() == null) {
            review.setId(idGen.next());
        }
        reviews.add(review);
        JsonFileUtil.writeList(filePath, reviews);
        return review;
    }
}
