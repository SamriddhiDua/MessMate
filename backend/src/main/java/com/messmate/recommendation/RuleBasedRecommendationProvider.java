package com.messmate.recommendation;

import com.messmate.recommendation.RecommendationModels.*;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class RuleBasedRecommendationProvider implements RecommendationProvider {
    @Override public Recommendation recommend(Context c) {
        String meal=String.join(", ",c.meal().items());
        String gap=c.meal().ownSignal()==null?"No personal feedback recorded for this meal.":"Your signal: "+c.meal().ownSignal().replace('_',' ').toLowerCase(java.util.Locale.ROOT)+".";
        var alternatives=c.alternatives().stream().limit(3).map(a->new Suggestion(a.itemId(),a.itemName(),
            a.restaurantName(),a.priceInr(),a.provenance(),a.reason())).toList();
        return new Recommendation("Suggestions based on your recorded preferences and budget estimate.",
            meal.isBlank()?"No items listed":meal,gap,alternatives,
            alternatives.isEmpty()?"No catalogue items match the available constraints.":"Catalogue prices are demo values. Suggestions use recorded dietary preferences and a daily budget estimate.",
            c.meal().responses()<3?Confidence.LOW:Confidence.MEDIUM,
            List.of(c.meal().provenance(),"DEMO_DATA"),"RULE_BASED",Instant.now());
    }
}
