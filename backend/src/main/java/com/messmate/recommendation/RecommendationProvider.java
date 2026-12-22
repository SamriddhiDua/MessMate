package com.messmate.recommendation;

import com.messmate.recommendation.RecommendationModels.Context;
import com.messmate.recommendation.RecommendationModels.Recommendation;

public interface RecommendationProvider {
    Recommendation recommend(Context context);
}
