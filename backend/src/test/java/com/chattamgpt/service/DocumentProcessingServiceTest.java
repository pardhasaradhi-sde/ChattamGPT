package com.chattamgpt.service;

import com.chattamgpt.entity.Document;
import com.chattamgpt.entity.IndexNode;
import com.chattamgpt.enums.NodeType;
import com.chattamgpt.repository.DocumentPageRepository;
import com.chattamgpt.repository.DocumentRepository;
import com.chattamgpt.repository.IndexNodeRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.File;
import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentProcessingServiceTest {

    @Mock
    private DocumentRepository documentRepository;

    @Mock
    private DocumentPageRepository pageRepository;

    @Mock
    private IndexNodeRepository indexNodeRepository;

    @InjectMocks
    private DocumentProcessingService processingService;

    @Test
    @DisplayName("Process Sample_Legal_Agreement.pdf: Section 1.3 has full body text and subsection (c)")
    void testProcessSamplePdf() {
        File pdfFile = new File("d:/mini_project/Sample_Legal_Agreement.pdf");
        assertThat(pdfFile).exists();

        Document doc = Document.builder()
                .id(1L)
                .fileName("Sample_Legal_Agreement.pdf")
                .fileType("application/pdf")
                .filePath(pdfFile.getAbsolutePath())
                .build();

        when(indexNodeRepository.save(any(IndexNode.class)))
                .thenAnswer(inv -> {
                    IndexNode n = inv.getArgument(0, IndexNode.class);
                    if (n.getId() == null) {
                        n.setId(new Random().nextLong(1000L, 9999L));
                    }
                    return n;
                });

        processingService.process(doc);

        ArgumentCaptor<IndexNode> captor = ArgumentCaptor.forClass(IndexNode.class);
        verify(indexNodeRepository, atLeast(15)).save(captor.capture());

        List<IndexNode> allSaved = captor.getAllValues();

        // 1. Verify Section 1.3 exists and has non-null, untruncated content
        IndexNode sec13 = allSaved.stream()
                .filter(n -> n.getTitle() != null && n.getTitle().contains("1.3"))
                .findFirst()
                .orElse(null);

        assertThat(sec13).isNotNull();
        assertThat(sec13.getContent()).isNotNull();
        assertThat(sec13.getContent().replaceAll("\\s+", " ")).contains("independently developed by Receiving Party");

        // 2. Verify Subsection (c) was created under Section 1.3
        IndexNode sub13c = allSaved.stream()
                .filter(n -> n.getTitle() != null && n.getTitle().contains("1.3") && n.getTitle().contains("(c)"))
                .findFirst()
                .orElse(null);

        assertThat(sub13c).isNotNull();
        assertThat(sub13c.getNodeType()).isEqualTo(NodeType.SUBSECTION);
        assertThat(sub13c.getContent().replaceAll("\\s+", " ")).contains("independently developed");

        // 3. Verify total length of text is preserved and not capped at 1000
        IndexNode page1Node = allSaved.stream()
                .filter(n -> n.getNodeType() == NodeType.PAGE && "Page 1".equals(n.getTitle()))
                .findFirst()
                .orElse(null);

        assertThat(page1Node).isNotNull();
        assertThat(page1Node.getContent().length()).isGreaterThan(1200);
    }
}
