package com.messmate.recommendation;

public interface GeminiClient {
    boolean available();
    String generate(String prompt);
}
