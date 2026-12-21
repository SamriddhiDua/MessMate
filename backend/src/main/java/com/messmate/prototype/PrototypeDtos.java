package com.messmate.prototype;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class PrototypeDtos {
    private PrototypeDtos() {}
    public enum Signal { LIKE, SKIP, NOT_INTERESTED }
    public record Feedback(@NotNull Signal signal) {}
    public record GroupInput(@NotBlank @Size(max=120) String name,@NotNull UUID restaurantId,@NotBlank @Size(max=160) String destination) {}
    public record JoinInput(@NotBlank @Size(max=12) String code) {}
    public record CartInput(@NotNull UUID itemId,@Min(0) @Max(20) int quantity) {}
    public record BudgetInput(@NotNull @DecimalMin("0.00") @Digits(integer=10,fraction=2) BigDecimal amountInr) {}
    public record CatalogueItem(UUID id,String name,BigDecimal priceInr,String dietaryType) {}
    public record Restaurant(UUID id,String name,String provenance,List<CatalogueItem> items) {}
    public record MealSignal(UUID mealId,LocalDate date,String mealType,String startsAt,List<String> items,String provenance,
                             int responses,int likes,int skips,int notInterested,Integer gapScore,String ownSignal,String explanation) {}
    public record Alternative(UUID itemId,String itemName,String restaurantName,BigDecimal priceInr,String reason,String provenance) {}
    public record Radar(List<MealSignal> meals,List<Alternative> alternatives,String analysisSource,String menuName,boolean recurring,String sourceDescription) {}
    public record CartLine(UUID itemId,String name,int quantity,BigDecimal unitPriceInr,BigDecimal totalInr) {}
    public record Member(UUID userId,String name,List<CartLine> items,BigDecimal shareInr) {}
    public record Group(UUID id,String name,String inviteCode,String destination,String restaurantName,String status,UUID ownerId,
                        List<Member> members,BigDecimal totalInr,boolean simulation) {}
    public record GroupSummary(UUID id,String name,String destination,String restaurantName,String status,boolean joined) {}
    public record Spending(UUID id,UUID groupId,String groupName,BigDecimal amountInr,String createdAt) {}
    public record Budget(LocalDate month,BigDecimal budgetInr,BigDecimal spentInr,BigDecimal remainingInr,
                         BigDecimal todayInr,BigDecimal weekInr,List<Spending> transactions) {}
    public record Leader(UUID hostelId,String hostelName,int points,int rank) {}
    public record PointEvent(UUID groupId,String groupName,int points,String createdAt) {}
    public record Wars(List<Leader> leaderboard,int personalPoints,int hostelPoints,int challengeProgress,int challengeTarget,
                       List<String> achievements,List<PointEvent> history,String rewardLabel) {}
}
