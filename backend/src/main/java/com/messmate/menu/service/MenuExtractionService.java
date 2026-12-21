package com.messmate.menu.service;

import java.nio.file.Path;
import java.time.LocalTime;
import java.time.LocalDate;
import java.util.List;

public interface MenuExtractionService {
    ExtractionDocument extract(Path storedFile, String contentType);
    record ExtractionDocument(String originalText, String provider, List<Entry> entries) {}
    record Entry(Integer dayOfWeek, LocalDate date, String mealType, LocalTime startsAt, LocalTime endsAt, String itemName, boolean uncertain, int sortOrder) {}
}
