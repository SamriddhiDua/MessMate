package com.messmate.recommendation;

import com.google.genai.Client;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.HttpOptions;
import com.google.genai.types.HttpRetryOptions;
import com.google.genai.types.Schema;
import com.google.genai.types.Type;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class SdkGeminiClient implements GeminiClient {
    private final String key;
    private final String model;
    private final boolean enabled;
    private final int timeoutMillis;
    public SdkGeminiClient(@Value("${app.gemini.api-key:}") String key,
            @Value("${app.gemini.model:gemini-3.5-flash-lite}") String model,
            @Value("${app.gemini.enabled:false}") boolean enabled,
            @Value("${app.gemini.timeout-seconds:8}") int seconds) {
        this.key=key;this.model=model;this.enabled=enabled;
        this.timeoutMillis=Math.clamp(seconds,1,30)*1000;
    }
    @Override public boolean available() { return enabled && key!=null && !key.isBlank() && model!=null && !model.isBlank(); }
    @Override public String generate(String prompt) {
        if(!available()) throw new IllegalStateException("Gemini is not configured");
        Schema text=Schema.builder().type(Type.Known.STRING).build();
        Schema choice=Schema.builder().type(Type.Known.OBJECT).properties(Map.of(
            "index",Schema.builder().type(Type.Known.INTEGER).build(),"explanation",text))
            .required("index","explanation").build();
        Schema schema=Schema.builder().type(Type.Known.OBJECT).properties(Map.of(
            "summary",text,"preferenceGap",text,"explanation",text,
            "confidence",Schema.builder().type(Type.Known.STRING).enum_("LOW","MEDIUM","HIGH").build(),
            "alternatives",Schema.builder().type(Type.Known.ARRAY).items(choice).maxItems(3L).build()))
            .required("summary","preferenceGap","explanation","confidence","alternatives").build();
        var options=HttpOptions.builder().timeout(timeoutMillis)
            .retryOptions(HttpRetryOptions.builder().attempts(1)).build();
        var config=GenerateContentConfig.builder().responseMimeType("application/json")
            .responseSchema(schema).maxOutputTokens(1024).build();
        try(Client client=Client.builder().apiKey(key).vertexAI(false).httpOptions(options).build()) {
            return client.models.generateContent(model,prompt,config).text();
        }
    }
}
