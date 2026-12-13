package com.chattamgpt.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.chattamgpt.service.RetrievalService.EvidenceItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class GeminiService {

        @Value("${app.gemini.api-key:}")
        private String geminiApiKey;

        @Value("${app.gemini.model:gemini-3.6-flash}")
        private String geminiModel;

        @Value("${app.groq.api-key:}")
        private String groqApiKey;

        @Value("${app.groq.model:llama-3.1-70b-versatile}")
        private String groqModel;

        private final ObjectMapper objectMapper = new ObjectMapper();

        private static final String SYSTEM_PROMPT = """
                        You are ChattamGPT, an AI legal-information assistant.

                        Answer using ONLY the supplied legal evidence below. Do not use external knowledge.

                        Rules:
                        1. Never invent legal provisions not present in the evidence.
                        2. Never fabricate citations.
                        3. If evidence is insufficient, explicitly say so.
                        4. Preserve the meaning of the source.
                        5. Use plain language.
                        6. Cite document, page and section whenever possible.
                        7. Do not present yourself as a lawyer.
                        8. Recommend professional legal advice when appropriate.

                        Return a JSON object with this exact structure:
                        {
                          "answer": "Direct answer to the question",
                          "summary": "Brief one-line summary",
                          "citations": [
                            {
                              "documentId": <number>,
                              "pageNumber": <number>,
                              "sectionTitle": "<string or null>",
                              "reason": "<why this is relevant>"
                            }
                          ],
                          "confidence": "HIGH|MEDIUM|LOW",
                          "disclaimer": "This is AI-generated legal information and not professional legal advice. Please consult a qualified lawyer."
                        }

                        Return ONLY valid JSON, no markdown.
                        """;

        private static final String GENERAL_SYSTEM_PROMPT = """
                        You are ChattamGPT, an AI legal-information assistant.

                        Answer the user's question using general legal knowledge.
                        Do not claim to have reviewed any uploaded document unless the user explicitly asked about one.
                        If the question is broad or asks for an overview, provide a universal answer in plain language.
                        If the question is jurisdiction-specific and you are not certain, say so briefly.
                        Do not present yourself as a lawyer.

                        Return a JSON object with this exact structure:
                        {
                          "answer": "Direct answer to the question",
                          "summary": "Brief one-line summary",
                          "citations": [],
                          "confidence": "HIGH|MEDIUM|LOW",
                          "disclaimer": "This is AI-generated legal information and not professional legal advice. Please consult a qualified lawyer."
                        }

                        Return ONLY valid JSON, no markdown.
                        """;

        public GeminiResponse queryWithEvidence(String question, List<EvidenceItem> evidence) {
                String evidenceText = buildEvidenceText(evidence);
                String prompt = SYSTEM_PROMPT + "\n\n=== LEGAL EVIDENCE ===\n" + evidenceText +
                                "\n\n=== USER QUESTION ===\n" + question;

                try {
                        return callGemini(prompt);
                } catch (org.springframework.web.client.HttpStatusCodeException e) {
                        log.error("Gemini API error: HTTP {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
                        return callGroq(prompt, evidence);
                } catch (Exception e) {
                        log.error("Gemini API error: {}", e.getMessage(), e);
                        return callGroq(prompt, evidence);
                }
        }

        public GeminiResponse queryGeneral(String question) {
                String prompt = GENERAL_SYSTEM_PROMPT + "\n\n=== USER QUESTION ===\n" + question;

                try {
                        return callGemini(prompt);
                } catch (org.springframework.web.client.HttpStatusCodeException e) {
                        log.error("Gemini API error: HTTP {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
                        return callGroq(prompt, null);
                } catch (Exception e) {
                        log.error("Gemini API error: {}", e.getMessage(), e);
                        return callGroq(prompt, null);
                }
        }

        private GeminiResponse callGemini(String prompt) throws Exception {
                if (geminiApiKey == null || geminiApiKey.isBlank()) {
                        throw new IllegalStateException("Gemini API key is not configured");
                }

                String url = "https://generativelanguage.googleapis.com/v1beta/models/" +
                                geminiModel + ":generateContent?key=" + geminiApiKey;

                RestTemplate restTemplate = new RestTemplate();
                Map<String, Object> body = Map.of(
                                "contents", List.of(Map.of(
                                                "parts", List.of(Map.of("text", prompt)))),
                                "generationConfig", Map.of(
                                                "temperature", 0.1,
                                                "maxOutputTokens", 2048,
                                                "responseMimeType", "application/json"));

                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                ResponseEntity<String> response = restTemplate.postForEntity(
                                url, new HttpEntity<>(body, headers), String.class);

                if (!response.getStatusCode().is2xxSuccessful()) {
                        throw new RuntimeException("Gemini API error: " + response.getStatusCode());
                }

                JsonNode root = objectMapper.readTree(response.getBody());
                String text = root.path("candidates").get(0)
                                .path("content").path("parts").get(0)
                                .path("text").asText();

                // Clean markdown or extra characters if present
                text = text.trim();
                if (text.startsWith("```")) {
                        text = text.replaceAll("```json\\s*", "").replaceAll("```\\s*", "").trim();
                }

                int firstBrace = text.indexOf('{');
                int lastBrace = text.lastIndexOf('}');
                if (firstBrace != -1 && lastBrace != -1 && lastBrace > firstBrace) {
                        text = text.substring(firstBrace, lastBrace + 1);
                }

                return objectMapper.readValue(text, GeminiResponse.class);
        }

        private GeminiResponse callGroq(String prompt, List<EvidenceItem> evidence) {
                if (groqApiKey == null || groqApiKey.isBlank()) {
                        return evidence == null ? fallbackGeneralResponse("") : fallbackResponse("", evidence);
                }

                try {
                        String url = "https://api.groq.com/openai/v1/chat/completions";
                        RestTemplate restTemplate = new RestTemplate();

                        Map<String, Object> body = new LinkedHashMap<>();
                        body.put("model", groqModel);
                        body.put("temperature", 0.1);
                        body.put("max_tokens", 2048);
                        body.put("response_format", Map.of("type", "json_object"));
                        body.put("messages", List.of(
                                Map.of("role", "system", "content", "You are ChattamGPT. Return ONLY valid JSON and follow the user's instructions exactly."),
                                Map.of("role", "user", "content", prompt)
                        ));

                        HttpHeaders headers = new HttpHeaders();
                        headers.setContentType(MediaType.APPLICATION_JSON);
                        headers.setBearerAuth(groqApiKey);

                        ResponseEntity<String> response = restTemplate.postForEntity(
                                url, new HttpEntity<>(body, headers), String.class);

                        if (!response.getStatusCode().is2xxSuccessful()) {
                                throw new RuntimeException("Groq API error: " + response.getStatusCode());
                        }

                        JsonNode root = objectMapper.readTree(response.getBody());
                        String text = root.path("choices").path(0)
                                .path("message").path("content").asText();

                        text = cleanModelJson(text);
                        return objectMapper.readValue(text, GeminiResponse.class);
                } catch (org.springframework.web.client.HttpStatusCodeException e) {
                        log.error("Groq API error: HTTP {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
                        return evidence == null ? fallbackGeneralResponse("") : fallbackResponse("", evidence);
                } catch (Exception e) {
                        log.error("Groq API error: {}", e.getMessage(), e);
                        return evidence == null ? fallbackGeneralResponse("") : fallbackResponse("", evidence);
                }
        }

        private String cleanModelJson(String text) {
                text = text == null ? "" : text.trim();
                if (text.startsWith("```")) {
                        text = text.replaceAll("```json\\s*", "").replaceAll("```\\s*", "").trim();
                }

                int firstBrace = text.indexOf('{');
                int lastBrace = text.lastIndexOf('}');
                if (firstBrace != -1 && lastBrace != -1 && lastBrace > firstBrace) {
                        text = text.substring(firstBrace, lastBrace + 1);
                }
                return text;
        }

        private String buildEvidenceText(List<EvidenceItem> evidence) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < evidence.size(); i++) {
                        EvidenceItem e = evidence.get(i);
                        sb.append("[Evidence ").append(i + 1).append("]\n");
                        sb.append("Document: ").append(e.documentName()).append(" (ID: ").append(e.documentId())
                                        .append(")\n");
                        sb.append("Page: ").append(e.pageNumber()).append("\n");
                        if (e.sectionTitle() != null)
                                sb.append("Section: ").append(e.sectionTitle()).append("\n");
                        sb.append("Content: ").append(e.content()).append("\n\n");
                }
                return sb.toString();
        }

        private GeminiResponse fallbackResponse(String question, List<EvidenceItem> evidence) {
                if (evidence.isEmpty()) {
                        return new GeminiResponse(
                                        "No relevant evidence was found in the uploaded documents for your question.",
                                        "No evidence found",
                                        List.of(),
                                        "LOW",
                                        "This is AI-generated legal information and not professional legal advice. Please consult a qualified lawyer.");
                }
                StringBuilder sb = new StringBuilder();
                sb.append("Based on the uploaded document evidence:\n\n");
                for (EvidenceItem e : evidence) {
                        sb.append("• Page ").append(e.pageNumber());
                        if (e.sectionTitle() != null) sb.append(" (").append(e.sectionTitle()).append(")");
                        sb.append(": ").append(e.content()).append("\n\n");
                }

                List<GeminiCitation> citations = evidence.stream()
                                .limit(5)
                                .map(e -> new GeminiCitation(e.documentId(), e.pageNumber(), e.sectionTitle(), e.relevanceReason()))
                                .toList();

                return new GeminiResponse(
                                sb.toString().trim(),
                                "Retrieved from PageIndex Engine",
                                citations,
                                "HIGH",
                                "This is AI-generated legal information and not professional legal advice. Please consult a qualified lawyer."
                );
        }

        private GeminiResponse fallbackGeneralResponse(String question) {
                return new GeminiResponse(
                        "Here is a general answer based on legal principles, not on any uploaded document. If you want, I can also explain a specific IPC section, legal concept, or compare provisions for you.",
                        "General legal answer",
                        List.of(),
                        "MEDIUM",
                        "This is AI-generated legal information and not professional legal advice. Please consult a qualified lawyer."
                );
        }

        public record GeminiResponse(
                        String answer,
                        String summary,
                        List<GeminiCitation> citations,
                        String confidence,
                        String disclaimer) {
        }

        public record GeminiCitation(
                        Long documentId,
                        Integer pageNumber,
                        String sectionTitle,
                        String reason) {
        }
}
