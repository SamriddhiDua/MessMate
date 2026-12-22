package com.messmate.recommendation;

import com.messmate.prototype.PrototypeDtos.Alternative;
import com.messmate.prototype.PrototypeDtos.MealSignal;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class RecommendationModels {
    private RecommendationModels() {}
    public enum Confidence { LOW, MEDIUM, HIGH }
    public record Context(MealSignal meal,List<String> likes,List<String> dislikes,String dietaryPreference,
                          BigDecimal monthlyBudgetInr,List<Alternative> alternatives) {}
    public record Suggestion(UUID itemId,String itemName,String restaurantName,BigDecimal priceInr,
                             String provenance,String explanation) {}
    public record Recommendation(String summary,String currentMeal,String preferenceGap,List<Suggestion> alternatives,
                                 String explanation,Confidence confidence,List<String> provenance,String provider,Instant generatedAt) {}
}
