package com.messmate.auth.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
public final class AuthDtos {
 private AuthDtos(){}
 public record RegisterRequest(@NotBlank @Size(max=120) String fullName,@NotBlank @Email @Size(max=320) String email,@NotBlank @Size(min=10,max=72) String password,@NotNull UUID campusId,@NotNull UUID hostelId,@Size(max=40) String roomNumber,@NotNull @DecimalMin("0.00") @Digits(integer=10,fraction=2) BigDecimal monthlyFoodBudgetInr,@NotBlank @Pattern(regexp="VEGETARIAN|VEGAN|EGGETARIAN|OTHER") String dietaryPreference,@Size(max=50) List<@NotBlank @Size(max=120) String> foodLikes,@Size(max=50) List<@NotBlank @Size(max=120) String> foodDislikes,boolean mealNotificationsEnabled){}
 public record ProfileUpdateRequest(@NotNull UUID campusId,@NotNull UUID hostelId,@Size(max=40) String roomNumber,@NotNull @DecimalMin("0.00") @Digits(integer=10,fraction=2) BigDecimal monthlyFoodBudgetInr,@NotBlank @Pattern(regexp="VEGETARIAN|VEGAN|EGGETARIAN|OTHER") String dietaryPreference,@Size(max=50) List<@NotBlank @Size(max=120) String> foodLikes,@Size(max=50) List<@NotBlank @Size(max=120) String> foodDislikes,boolean mealNotificationsEnabled){}
 public record LoginRequest(@NotBlank @Email @Size(max=320) String email,@NotBlank @Size(max=72) String password){}
 public record FoodPreferenceResponse(List<String> likes,List<String> dislikes){}
 public record UserResponse(String id,String fullName,String email,String hostelName,String roomNumber,String role,String createdAt,UUID campusId,String campusName,String campusAddress,String campusProvenance,UUID hostelId,String hostelCategory,BigDecimal monthlyFoodBudgetInr,String dietaryPreference,FoodPreferenceResponse foodPreferences,boolean mealNotificationsEnabled){}
 public record AuthResponse(UserResponse user){}
 public record ErrorResponse(String code,String message){}
}
