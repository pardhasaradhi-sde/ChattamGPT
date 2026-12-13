package com.chattamgpt.service;

import com.chattamgpt.entity.IndexNode;
import com.chattamgpt.repository.DocumentPageRepository;
import com.chattamgpt.repository.IndexNodeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class RetrievalService {

    private final IndexNodeRepository indexNodeRepository;
    private final DocumentPageRepository pageRepository;
    private int topK = 10;

    /**
     * Staged retrieval:
     * 1. Normalize question → extract key terms
     * 2. Search PageIndex for matching headings/sections
     * 3. Search paragraphs
     * 4. Rank and return top evidence items
     */
    public List<EvidenceItem> retrieve(String question, List<Long> documentIds) {
        if (documentIds == null || documentIds.isEmpty()) {
            return List.of();
        }

        List<String> terms = extractTerms(question);
        log.info("Retrieval terms: {}", terms);

        List<EvidenceItem> evidence = new ArrayList<>();

        for (String term : terms) {
            List<IndexNode> nodes = indexNodeRepository.searchByTermInDocuments(documentIds, term.toLowerCase());
            for (IndexNode node : nodes) {
                double score = scoreNode(node, terms);
                evidence.add(new EvidenceItem(
                        node.getDocument().getId(),
                        node.getDocument().getFileName(),
                        node.getPageStart(),
                        node.getTitle(),
                        node.getContent() != null ? node.getContent() : node.getSummary(),
                        score,
                        "Matches term: " + term
                ));
            }
        }

        // Deduplicate by (documentId, pageStart, title) and keep highest score
        Map<String, EvidenceItem> deduped = new LinkedHashMap<>();
        for (EvidenceItem item : evidence) {
            String key = item.documentId() + ":" + item.pageNumber() + ":" + Objects.toString(item.sectionTitle(), "");
            deduped.merge(key, item, (a, b) -> a.score() >= b.score() ? a : b);
        }

        return deduped.values().stream()
                .sorted(Comparator.comparingDouble(EvidenceItem::score).reversed())
                .limit(topK)
                .collect(Collectors.toList());
    }

    private List<String> extractTerms(String question) {
        // Normalize and extract meaningful terms
        String normalized = question.toLowerCase()
                .replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();

        // Extract legal section references (e.g. "section 420", "article 21")
        List<String> terms = new ArrayList<>();
        String[] words = normalized.split("\\s+");
        for (int i = 0; i < words.length; i++) {
            String w = words[i];
            if (w.length() < 3) continue;
            // Skip common stop words
            if (isStopWord(w)) continue;
            String stemW = stem(w);
            terms.add(w);
            if (!stemW.equals(w)) {
                terms.add(stemW);
            }
            // Bigrams
            if (i + 1 < words.length && !isStopWord(words[i + 1])) {
                terms.add(w + " " + words[i + 1]);
                String stemNext = stem(words[i + 1]);
                if (!stemW.equals(w) || !stemNext.equals(words[i + 1])) {
                    terms.add(stemW + " " + stemNext);
                }
            }
        }
        // Also add the full phrase if short
        if (normalized.length() < 100) terms.add(normalized);
        return terms.stream().distinct().limit(40).collect(Collectors.toList());
    }

    private String stem(String word) {
        if (word.endsWith("ing") && word.length() > 5) return word.substring(0, word.length() - 3);
        if (word.endsWith("ed") && word.length() > 4) return word.substring(0, word.length() - 2);
        if (word.endsWith("es") && word.length() > 4) return word.substring(0, word.length() - 2);
        if (word.endsWith("s") && word.length() > 3) return word.substring(0, word.length() - 1);
        return word;
    }

    private boolean isStopWord(String w) {
        return Set.of("the", "and", "for", "are", "was", "were", "has", "have", "had",
                "that", "this", "with", "from", "what", "when", "who", "how", "why",
                "can", "will", "shall", "may", "should", "would", "could").contains(w);
    }

    private double scoreNode(IndexNode node, List<String> terms) {
        double score = 0;
        String title = node.getTitle() != null ? node.getTitle().toLowerCase() : "";
        String content = node.getContent() != null ? node.getContent().toLowerCase() : "";
        for (String term : terms) {
            int weight = term.contains(" ") ? 3 : 1;
            if (title.contains(term)) score += 3 * weight;
            if (content.contains(term)) score += 1 * weight;
        }
        // Boost headings/sections over paragraphs
        switch (node.getNodeType()) {
            case CHAPTER, SECTION -> score += 2;
            case HEADING, SUBSECTION -> score += 1;
            default -> {}
        }
        return score;
    }

    public record EvidenceItem(
            Long documentId,
            String documentName,
            Integer pageNumber,
            String sectionTitle,
            String content,
            double score,
            String relevanceReason
    ) {}
}
