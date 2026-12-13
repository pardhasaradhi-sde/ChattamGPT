package com.chattamgpt.service;

import com.chattamgpt.dto.*;
import com.chattamgpt.entity.*;
import com.chattamgpt.enums.MessageRole;
import com.chattamgpt.exception.ChattamGptException;
import com.chattamgpt.repository.*;
import com.chattamgpt.service.GeminiService.*;
import com.chattamgpt.service.RetrievalService.EvidenceItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class LegalQaService {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final CitationRepository citationRepository;
    private final DocumentRepository documentRepository;
    private final DocumentPageRepository pageRepository;
    private final RetrievalService retrievalService;
    private final GeminiService geminiService;

    @Transactional
    public LegalQueryResponse query(LegalQueryRequest request, User user) {
        // Get or create conversation
        Conversation conversation;
        if (request.conversationId() != null) {
            conversation = conversationRepository.findByIdAndUserId(request.conversationId(), user.getId())
                    .orElseThrow(() -> ChattamGptException.notFound("Conversation not found"));
        } else {
            String title = request.question().length() > 80
                    ? request.question().substring(0, 80) + "..."
                    : request.question();
            conversation = Conversation.builder().user(user).title(title).build();
            conversation = conversationRepository.save(conversation);
        }

        // Save user message
        Message userMsg = Message.builder()
                .conversation(conversation)
                .role(MessageRole.USER)
                .content(request.question())
                .build();
        messageRepository.save(userMsg);

        boolean documentGroundedQuestion = shouldUseDocumentContext(request.question(), request.documentIds());
        List<Long> docIds = documentGroundedQuestion
                ? validateDocumentIds(request.documentIds(), user.getId())
                : List.of();
        Set<Long> allowedDocumentIds = new HashSet<>(docIds);

        GeminiResponse geminiResponse;
        if (documentGroundedQuestion) {
            // Retrieve evidence only for document-related questions
            List<EvidenceItem> evidence = retrievalService.retrieve(request.question(), docIds);
            log.info("Retrieved {} evidence items for query", evidence.size());
            geminiResponse = geminiService.queryWithEvidence(request.question(), evidence);
        } else {
            log.info("Using universal answer path for non-document question");
            geminiResponse = geminiService.queryGeneral(request.question());
        }

        // Save assistant message
        Message assistantMsg = Message.builder()
                .conversation(conversation)
                .role(MessageRole.ASSISTANT)
                .content(geminiResponse.answer())
                .build();
        assistantMsg = messageRepository.save(assistantMsg);

        // Validate and save citations
        List<CitationDto> citationDtos = saveCitations(assistantMsg, geminiResponse.citations(), allowedDocumentIds);

        // Update conversation timestamp
        conversationRepository.save(conversation);

        return new LegalQueryResponse(
                conversation.getId(),
                assistantMsg.getId(),
                geminiResponse.answer(),
                geminiResponse.summary(),
                geminiResponse.confidence(),
                geminiResponse.disclaimer(),
                citationDtos
        );
    }

    private List<Long> validateDocumentIds(List<Long> ids, Long userId) {
                if (ids == null || ids.isEmpty()) {
                        return documentRepository.findByUserIdOrderByCreatedAtDesc(userId)
                                        .stream().map(Document::getId).collect(Collectors.toList());
                }
                return ids.stream()
                .filter(id -> documentRepository.findByIdAndUserId(id, userId).isPresent())
                .collect(Collectors.toList());
    }

        private boolean shouldUseDocumentContext(String question, List<Long> requestedDocumentIds) {
                if (requestedDocumentIds != null && !requestedDocumentIds.isEmpty()) {
                        return true;
                }

                String normalized = question.toLowerCase(Locale.ROOT);
                List<String> docSignals = List.of(
                                "this document", "the document", "uploaded document", "upload this", "uploaded file",
                                "this file", "the file", "contract", "agreement", "clause", "page", "pages",
                                "evidence", "in the document", "from the document", "in this document", "from this document",
                                "summarize this", "summarise this", "summarize the file", "summarise the file"
                );

                return docSignals.stream().anyMatch(normalized::contains);
        }

        private List<CitationDto> saveCitations(Message msg, List<GeminiCitation> citations, Set<Long> allowedDocumentIds) {
        List<CitationDto> result = new ArrayList<>();
        if (citations == null) return result;

        for (GeminiCitation gc : citations) {
                        if (gc.documentId() == null || !allowedDocumentIds.contains(gc.documentId())) {
                                continue;
                        }

            // Validate document exists
            Optional<Document> docOpt = documentRepository.findById(gc.documentId());
            if (docOpt.isEmpty()) continue;
            Document doc = docOpt.get();

            // Validate page exists
            String quotedText = null;
            if (gc.pageNumber() != null) {
                Optional<com.chattamgpt.entity.DocumentPage> pageOpt =
                        pageRepository.findByDocumentIdAndPageNumber(doc.getId(), gc.pageNumber());
                if (pageOpt.isPresent()) {
                    String pageText = pageOpt.get().getTextContent();
                    quotedText = pageText != null && pageText.length() > 300
                            ? pageText.substring(0, 300) + "..." : pageText;
                }
            }

            Citation citation = Citation.builder()
                    .message(msg)
                    .document(doc)
                    .pageNumber(gc.pageNumber())
                    .sectionTitle(gc.sectionTitle())
                    .quotedText(quotedText)
                    .build();
            citation = citationRepository.save(citation);

            result.add(new CitationDto(citation.getId(), doc.getId(), doc.getFileName(),
                    gc.pageNumber(), gc.sectionTitle(), quotedText));
        }
        return result;
    }

    public List<ConversationDto> getConversations(Long userId) {
        return conversationRepository.findByUserIdOrderByUpdatedAtDesc(userId)
                .stream()
                .map(c -> new ConversationDto(c.getId(), c.getTitle(),
                        c.getCreatedAt(), c.getUpdatedAt(), null))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ConversationDto getConversation(Long id, Long userId) {
        Conversation conv = conversationRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ChattamGptException.notFound("Conversation not found"));
        List<Message> messages = messageRepository.findByConversationIdOrderByCreatedAt(id);
        List<MessageDto> msgDtos = messages.stream()
                .map(m -> new MessageDto(m.getId(), m.getRole(), m.getContent(), m.getCreatedAt(),
                        citationRepository.findByMessageId(m.getId()).stream()
                                .map(c -> new CitationDto(c.getId(), c.getDocument().getId(),
                                        c.getDocument().getFileName(), c.getPageNumber(),
                                        c.getSectionTitle(), c.getQuotedText()))
                                .toList()))
                .toList();
        return new ConversationDto(conv.getId(), conv.getTitle(), conv.getCreatedAt(), conv.getUpdatedAt(), msgDtos);
    }

    @Transactional
    public void deleteConversation(Long id, Long userId) {
        Conversation conv = conversationRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ChattamGptException.notFound("Conversation not found"));
        conversationRepository.delete(conv);
    }
}
