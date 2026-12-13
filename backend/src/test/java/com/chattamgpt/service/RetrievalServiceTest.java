package com.chattamgpt.service;

import com.chattamgpt.entity.Document;
import com.chattamgpt.entity.IndexNode;
import com.chattamgpt.enums.NodeType;
import com.chattamgpt.repository.IndexNodeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RetrievalServiceTest {

    @Mock
    private IndexNodeRepository indexNodeRepository;

    @InjectMocks
    private RetrievalService retrievalService;

    private List<IndexNode> mockNodes;
    private Document sampleDoc;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(retrievalService, "topK", 6);

        sampleDoc = Document.builder()
                .id(1L)
                .fileName("Sample_Legal_Agreement.pdf")
                .build();

        mockNodes = new ArrayList<>();

        // Section 1.1
        IndexNode sec11 = IndexNode.builder()
                .id(10L)
                .document(sampleDoc)
                .nodeType(NodeType.SECTION)
                .title("Section 1.1 Confidential Information Defined.")
                .pageStart(1)
                .pageEnd(1)
                .content("For purposes of this Agreement, 'Confidential Information' shall include all information or material that has commercial value.")
                .build();
        mockNodes.add(sec11);

        // Section 1.3 Exclusions
        IndexNode sec13 = IndexNode.builder()
                .id(20L)
                .document(sampleDoc)
                .nodeType(NodeType.SECTION)
                .title("Section 1.3 Exclusions.")
                .pageStart(1)
                .pageEnd(1)
                .content("Confidential Information does not include information that: (a) is publicly known; (b) was already in Receiving Party's possession; (c) is independently developed by Receiving Party without reference to Disclosing Party's Confidential Information.")
                .build();
        mockNodes.add(sec13);

        // Subsection 1.3(c)
        IndexNode sub13c = IndexNode.builder()
                .id(23L)
                .document(sampleDoc)
                .parent(sec13)
                .nodeType(NodeType.SUBSECTION)
                .title("Section 1.3 Exclusions. (c)")
                .pageStart(1)
                .pageEnd(1)
                .content("(c) is independently developed by Receiving Party without reference to or reliance upon Disclosing Party's Confidential Information.")
                .build();
        mockNodes.add(sub13c);

        // Section 4.1 Agreement Term & Termination
        IndexNode sec41 = IndexNode.builder()
                .id(30L)
                .document(sampleDoc)
                .nodeType(NodeType.SECTION)
                .title("Section 4.1 Agreement Term.")
                .pageStart(4)
                .pageEnd(4)
                .content("This Agreement shall commence on the Effective Date and remain in effect for three (3) years unless terminated earlier.")
                .build();
        mockNodes.add(sec41);

        // Section 4.2 Termination for Convenience
        IndexNode sec42 = IndexNode.builder()
                .id(31L)
                .document(sampleDoc)
                .nodeType(NodeType.SECTION)
                .title("Section 4.2 Termination for Convenience.")
                .pageStart(4)
                .pageEnd(4)
                .content("Either party may terminate this Agreement at any time by providing thirty (30) days advance written notice.")
                .build();
        mockNodes.add(sec42);

        // Section 5.3 Governing Law
        IndexNode sec53 = IndexNode.builder()
                .id(40L)
                .document(sampleDoc)
                .nodeType(NodeType.SECTION)
                .title("Section 5.3 Governing Law & Jurisdiction.")
                .pageStart(5)
                .pageEnd(5)
                .content("This Agreement shall be governed by, construed, and enforced in accordance with the laws of the State of Delaware.")
                .build();
        mockNodes.add(sec53);

        when(indexNodeRepository.searchByTermInDocuments(anyList(), anyString()))
                .thenAnswer(invocation -> {
                    String term = invocation.getArgument(1, String.class).toLowerCase();
                    List<IndexNode> matched = new ArrayList<>();
                    for (IndexNode n : mockNodes) {
                        String t = (n.getTitle() != null ? n.getTitle() : "").toLowerCase();
                        String c = (n.getContent() != null ? n.getContent() : "").toLowerCase();
                        if (t.contains(term) || c.contains(term)) {
                            matched.add(n);
                        }
                    }
                    return matched;
                });
    }

    @Test
    @DisplayName("Test 1: 'independently developed information' query must rank Section 1.3 above Section 1.1")
    void testIndependentlyDevelopedRetrieval() {
        String question = "If the Receiving Party independently develops information without using the Disclosing Party's Confidential Information, would that information be considered Confidential Information under this agreement?";
        List<RetrievalService.EvidenceItem> evidence = retrievalService.retrieve(question, List.of(1L));

        assertThat(evidence).isNotEmpty();
        RetrievalService.EvidenceItem top = evidence.get(0);
        assertThat(top.sectionTitle()).contains("1.3");
        assertThat(top.content()).contains("independently developed");
    }

    @Test
    @DisplayName("Test 2: Definition of Confidential Information query retrieves Section 1.1")
    void testConfidentialInformationDefinition() {
        String question = "How is Confidential Information defined under this agreement?";
        List<RetrievalService.EvidenceItem> evidence = retrievalService.retrieve(question, List.of(1L));

        assertThat(evidence).isNotEmpty();
        boolean foundSection11 = evidence.stream()
                .anyMatch(e -> e.sectionTitle() != null && e.sectionTitle().contains("1.1"));
        assertThat(foundSection11).isTrue();
    }

    @Test
    @DisplayName("Test 3: Query specifically mentioning Section 1.3 exclusions")
    void testSection13ExclusionsQuery() {
        String question = "What are the exclusions under Section 1.3 of the agreement?";
        List<RetrievalService.EvidenceItem> evidence = retrievalService.retrieve(question, List.of(1L));

        assertThat(evidence).isNotEmpty();
        RetrievalService.EvidenceItem top = evidence.get(0);
        assertThat(top.sectionTitle()).contains("1.3");
    }

    @Test
    @DisplayName("Test 4: Termination query retrieves Section 4.2 / 4.1")
    void testTerminationQuery() {
        String question = "What is the notice period for termination for convenience?";
        List<RetrievalService.EvidenceItem> evidence = retrievalService.retrieve(question, List.of(1L));

        assertThat(evidence).isNotEmpty();
        boolean foundTermination = evidence.stream()
                .anyMatch(e -> e.content().contains("thirty (30) days") || e.sectionTitle().contains("Termination"));
        assertThat(foundTermination).isTrue();
    }

    @Test
    @DisplayName("Test 5: Governing law query retrieves Delaware jurisdiction")
    void testGoverningLawQuery() {
        String question = "Which state's governing law and jurisdiction applies to this contract?";
        List<RetrievalService.EvidenceItem> evidence = retrievalService.retrieve(question, List.of(1L));

        assertThat(evidence).isNotEmpty();
        RetrievalService.EvidenceItem top = evidence.get(0);
        assertThat(top.sectionTitle()).contains("Governing Law");
        assertThat(top.content()).contains("Delaware");
    }

    @Test
    @DisplayName("Test 6: Follow-up query expanded with prior section context")
    void testFollowUpContextualQuery() {
        String contextualQuestion = "Section 1.3 Exclusions What about subsection (c)?";
        List<RetrievalService.EvidenceItem> evidence = retrievalService.retrieve(contextualQuestion, List.of(1L));

        assertThat(evidence).isNotEmpty();
        assertThat(evidence.get(0).sectionTitle()).contains("1.3");
    }

    @Test
    @DisplayName("Test 7: Query with completely unrelated terms produces zero or low score evidence")
    void testQueryWithNoRelevantEvidence() {
        String question = "What is the speed of sound on Mars during winter?";
        List<RetrievalService.EvidenceItem> evidence = retrievalService.retrieve(question, List.of(1L));

        assertThat(evidence).isEmpty();
    }
}
