package com.messmate.menu.service;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class LocalMenuExtractionService implements MenuExtractionService {
    private static final Pattern TIME = Pattern.compile("(?i)\\b(\\d{1,2})(?::(\\d{2}))?\\s*(AM|PM)\\b");
    private static final Pattern DAY = Pattern.compile("(?i)\\b(monday|tuesday|wednesday|thursday|friday|saturday|sunday)\\b");
    private final String tesseractCommand;
    private final int maxPages;
    public LocalMenuExtractionService(@Value("${app.menu.ocr-command:tesseract}") String tesseractCommand,@Value("${app.menu.max-pages:10}") int maxPages) { this.tesseractCommand = tesseractCommand; this.maxPages=maxPages; }

    @Override public ExtractionDocument extract(Path file, String contentType) {
        String text;
        String provider;
        try {
            if ("application/pdf".equals(contentType)) {
                try (PDDocument document = Loader.loadPDF(file.toFile())) {
                    if (document.getNumberOfPages() > maxPages) throw new IllegalArgumentException("PDF exceeds the configured page limit.");
                    text = new PDFTextStripper().getText(document);
                    provider = "PDFBOX_TEXT";
                    if (text.isBlank()) { text = ocrPdf(document); provider = "TESSERACT_OCR"; }
                }
            } else {
                text = ocrImage(file);
                provider = "TESSERACT_OCR";
            }
        } catch (IOException ex) { throw new IllegalStateException("Document extraction failed: " + safeMessage(ex), ex); }
        if (text.isBlank()) throw new IllegalStateException("No readable text was extracted. You can edit the menu manually.");
        return new ExtractionDocument(text, provider, parse(text));
    }

    private String ocrPdf(PDDocument document) throws IOException {
        PDFRenderer renderer = new PDFRenderer(document);
        StringBuilder result = new StringBuilder();
        for (int page = 0; page < document.getNumberOfPages(); page++) result.append(ocrBufferedImage(renderer.renderImageWithDPI(page, 120))).append('\n');
        return result.toString();
    }
    private String ocrImage(Path image) throws IOException {
        BufferedImage decoded = ImageIO.read(image.toFile());
        if (decoded == null) throw new IllegalArgumentException("The uploaded image could not be decoded.");
        return runTesseract(image);
    }
    private String ocrBufferedImage(BufferedImage image) throws IOException {
        Path temporary = Files.createTempFile("messmate-page-", ".png");
        try { ImageIO.write(image, "png", temporary.toFile()); return runTesseract(temporary); }
        finally { Files.deleteIfExists(temporary); }
    }
    private String runTesseract(Path image) throws IOException {
        Path outputBase = Files.createTempFile("messmate-ocr-", "");
        Path output = Path.of(outputBase + ".txt");
        Path error = Files.createTempFile("messmate-ocr-error-", ".txt");
        try {
            Process process;
            try { process = new ProcessBuilder(tesseractCommand, image.toAbsolutePath().toString(), outputBase.toAbsolutePath().toString(), "txt").redirectError(error.toFile()).start(); }
            catch (IOException unavailable) { throw new IllegalStateException("Local OCR is unavailable. Install Tesseract or enter menu items manually.", unavailable); }
            try {
                if (!process.waitFor(45, TimeUnit.SECONDS)) { process.destroyForcibly(); throw new IllegalStateException("OCR timed out. The original upload is retained for manual entry."); }
            } catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); process.destroyForcibly(); throw new IllegalStateException("OCR was interrupted.", interrupted); }
            if (process.exitValue() != 0) throw new IllegalStateException("OCR failed. The original upload is retained for manual entry.");
            return Files.exists(output) ? Files.readString(output, StandardCharsets.UTF_8) : "";
        } finally { Files.deleteIfExists(outputBase); Files.deleteIfExists(output); Files.deleteIfExists(error); }
    }
    private List<Entry> parse(String text) {
        List<Entry> entries = new ArrayList<>(); Integer day = null; LocalDate date = null; String meal = null; LocalTime start = null; int order = 0;
        for (String raw : text.split("\\R")) {
            String line = raw.replaceAll("\\s+", " ").trim(); if (line.isBlank()) continue;
            Matcher dayMatch = DAY.matcher(line);
            if (dayMatch.find()) { day = dayIndex(dayMatch.group(1)); if(date!=null && date.getDayOfWeek().getValue()!=day) date=null; }
            Matcher dateMatch = Pattern.compile("\\b\\d{4}-\\d{2}-\\d{2}\\b").matcher(line);
            if(dateMatch.find()) try { date=LocalDate.parse(dateMatch.group()); day=date.getDayOfWeek().getValue(); } catch(DateTimeParseException ignored) { date=null; }
            String upper = line.toUpperCase(Locale.ROOT);
            if (upper.contains("BREAKFAST")) meal = "BREAKFAST";
            else if (upper.contains("LUNCH")) meal = "LUNCH";
            else if (upper.contains("SNACK") || upper.contains("EVENING")) meal = "EVENING_SNACKS";
            else if (upper.contains("DINNER")) meal = "DINNER";
            Matcher time = TIME.matcher(line); if (time.find()) start = parseTime(time);
            if (line.length() > 2 && line.length() <= 160 && !DAY.matcher(line).matches() && !isMealHeading(upper) && !time.reset().matches())
                entries.add(new Entry(day, date, meal, start, null, line, true, order++));
            if (entries.size() >= 200) break;
        }
        return entries;
    }
    private LocalTime parseTime(Matcher matcher) {
        int hour = Integer.parseInt(matcher.group(1)); int minute = matcher.group(2) == null ? 0 : Integer.parseInt(matcher.group(2));
        if (hour < 1 || hour > 12 || minute > 59) return null;
        if ("PM".equalsIgnoreCase(matcher.group(3)) && hour < 12) hour += 12;
        if ("AM".equalsIgnoreCase(matcher.group(3)) && hour == 12) hour = 0;
        return LocalTime.of(hour, minute);
    }
    private int dayIndex(String value) { return switch (value.toLowerCase(Locale.ROOT)) { case "monday" -> 1; case "tuesday" -> 2; case "wednesday" -> 3; case "thursday" -> 4; case "friday" -> 5; case "saturday" -> 6; default -> 7; }; }
    private boolean isMealHeading(String line) { return line.equals("BREAKFAST") || line.equals("LUNCH") || line.equals("DINNER") || line.equals("EVENING SNACKS") || line.equals("SNACKS"); }
    private String safeMessage(Exception ex) { return ex.getMessage() == null ? "unsupported or unreadable document" : ex.getMessage().substring(0, Math.min(300, ex.getMessage().length())); }
}
