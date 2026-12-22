package com.messmate.recommendation;

import com.messmate.menu.MenuDtos.MealType;
import com.messmate.prototype.PrototypeService;
import com.messmate.recommendation.RecommendationModels.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.Semaphore;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RecommendationService {
    private final PrototypeService prototype;
    private final JdbcTemplate db;
    private final GeminiClient client;
    private final GeminiRecommendationProvider gemini;
    private final RuleBasedRecommendationProvider rules;
    private final Semaphore slots=new Semaphore(4);
    private final Map<Key,Cached> cache=new LinkedHashMap<>(128,0.75f,true);
    private final Map<String,Instant> attempts=new LinkedHashMap<>();
    private record Key(String email,LocalDate date,MealType meal,int contextHash) {}
    private record Cached(Recommendation result,Instant expires) {}
    public RecommendationService(PrototypeService prototype,JdbcTemplate db,GeminiClient client,
            GeminiRecommendationProvider gemini,RuleBasedRecommendationProvider rules) {
        this.prototype=prototype;this.db=db;this.client=client;this.gemini=gemini;this.rules=rules;
    }
    public Recommendation recommend(String email,LocalDate date,MealType type) {
        var radar=prototype.radar(email,date);
        var meal=radar.meals().stream().filter(m->m.date().equals(date)&&m.mealType().equals(type.name())).findFirst()
            .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"No published meal for this date and meal type."));
        record Profile(String diet,String kind,String food) {}
        var profile=db.query("SELECT u.dietary_preference,p.preference_kind,p.food_name FROM users u LEFT JOIN student_food_preferences p ON p.user_id=u.id WHERE u.email=? ORDER BY p.preference_kind,p.food_name",
            (r,n)->new Profile(r.getString(1),r.getString(2),r.getString(3)),email);
        List<String> likes=new ArrayList<>(),dislikes=new ArrayList<>();
        for(var p:profile) {
            if("LIKE".equals(p.kind()) && likes.size()<50) likes.add(p.food());
            if("DISLIKE".equals(p.kind()) && dislikes.size()<50) dislikes.add(p.food());
        }
        var context=new Context(meal,List.copyOf(likes),List.copyOf(dislikes),profile.isEmpty()?null:profile.getFirst().diet(),
            prototype.budget(email,null).budgetInr(),radar.alternatives());
        if(!client.available() || meal.items().isEmpty()) return rules.recommend(context);
        var key=new Key(email,date,type,context.hashCode());
        Instant now=Instant.now();
        synchronized(this) {
            var cached=cache.get(key);
            if(cached!=null && cached.expires().isAfter(now)) return cached.result();
            cache.entrySet().removeIf(e->!e.getValue().expires().isAfter(now));
            attempts.entrySet().removeIf(e->!e.getValue().plusSeconds(60).isAfter(now));
            if(attempts.containsKey(email) || attempts.size()>=2048 || !slots.tryAcquire()) return rules.recommend(context);
            attempts.put(email,now);
        }
        try {
            var result=gemini.recommend(context);
            synchronized(this) {
                cache.put(key,new Cached(result,Instant.now().plusSeconds(300)));
                while(cache.size()>1024) cache.remove(cache.keySet().iterator().next());
            }
            return result;
        } catch(RuntimeException ex) {
            // Provider errors may contain request details. Return only the local recommendation.
            return rules.recommend(context);
        } finally { slots.release(); }
    }
}
