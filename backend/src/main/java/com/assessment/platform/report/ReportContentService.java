package com.assessment.platform.report;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;

@Service
public class ReportContentService {

    private final JsonNode enContent;
    private final JsonNode hiContent;

    public ReportContentService(ObjectMapper objectMapper) {
        this.enContent = loadJson(objectMapper, "report/report-content.en.json");
        this.hiContent = loadJson(objectMapper, "report/report-content.hi.json");
    }

    private JsonNode loadJson(ObjectMapper mapper, String path) {
        try (InputStream is = new ClassPathResource(path).getInputStream()) {
            return mapper.readTree(is);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load report content: " + path, e);
        }
    }

    public JsonNode getContent(String lang) {
        return "hi".equalsIgnoreCase(lang) ? hiContent : enContent;
    }
}

