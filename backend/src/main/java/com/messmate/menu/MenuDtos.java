package com.messmate.menu;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public final class MenuDtos {
    private MenuDtos() {}
    public enum MealType { BREAKFAST, LUNCH, EVENING_SNACKS, DINNER }
    public enum Provenance { VERIFIED_PUBLIC_INFORMATION, USER_PROVIDED, USER_PROVIDED_INFORMATION, ADMIN_ENTERED, STUDENT_UPLOAD, DEMO_DATA }
    public record Item(@NotBlank @Size(max=160) String name, @Size(max=500) String description, @Size(max=12) List<@Pattern(regexp="[A-Z_]{1,40}") String> tags) {}
    public record Meal(@Min(1) @Max(7) int dayOfWeek, @NotNull MealType mealType, LocalTime startsAt, LocalTime endsAt, @NotNull @Size(max=50) List<@Valid Item> items) {}
    public record MenuInput(@NotNull UUID campusId, UUID hostelId, LocalDate weekStart, @NotNull Provenance provenance, @NotBlank @Size(max=500) String sourceDescription, @NotNull @Size(max=28) List<@Valid Meal> meals, Boolean recurring, @Size(max=160) String menuName) {}
    public record WeeklyMenu(UUID id, UUID campusId, UUID hostelId, LocalDate weekStart, int version, String status, String provenance, String sourceDescription, List<Meal> meals, boolean recurring, String menuName) {}
    public record PreviewEntry(Integer dayOfWeek, LocalDate date, MealType mealType, LocalTime startsAt, LocalTime endsAt, @NotBlank @Size(max=160) String itemName, boolean uncertain, @Size(max=12) List<@Pattern(regexp="[A-Z_]{1,40}") String> tags) {}
    public record Preview(@NotNull @Size(max=200) List<@Valid PreviewEntry> entries) {}
    public record Upload(UUID id, String originalFilename, String contentType, long fileSizeBytes, String status, String errorDetails, String createdAt, String extractionStatus, String originalText, String provider, List<PreviewEntry> entries) {}
}
