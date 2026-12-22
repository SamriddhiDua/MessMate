package com.messmate.recommendation;

import com.messmate.menu.MenuDtos.MealType;
import com.messmate.recommendation.RecommendationModels.Recommendation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/radar")
public class RecommendationController {
    public record Request(@NotNull LocalDate date,@NotNull MealType mealType) {}
    private final RecommendationService service;
    public RecommendationController(RecommendationService service) { this.service=service; }
    @PostMapping("/recommendations") public Recommendation recommend(Authentication auth,@Valid @RequestBody Request request) {
        return service.recommend(auth.getName(),request.date(),request.mealType());
    }
}
