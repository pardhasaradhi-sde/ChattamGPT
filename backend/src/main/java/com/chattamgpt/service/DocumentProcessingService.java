package com.chattamgpt.service;

import com.chattamgpt.entity.*;
import com.chattamgpt.enums.DocumentStatus;
import com.chattamgpt.enums.NodeType;
import com.chattamgpt.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.tika.Tika;
import org.apache.tika.exception.TikaException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.xml.sax.SAXException;

import java.io.*;
import java.util.*;
import java.util.regex.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentProcessingService {

    private final DocumentRepository documentRepository;
    private final DocumentPageRepository pageRepository;
    private final IndexNodeRepository indexNodeRepository;

    private static final Pattern HEADING_PATTERN = Pattern.compile(
            "^(?:(?:ARTICLE|SECTION|CHAPTER|PART|SCHEDULE)\\s+[0-9IVXivx]+[.:]?\\s*.*|" +
            "(?:Article|Section|Chapter|Part|Schedule)\\s+[0-9IVXivx]+[.:]?\\s*.*|" +
            "\\d+\\.\\d+\\s+[A-Z].*|" +
            "\\d+\\.\\s+[A-Z].*)$",
            Pattern.MULTILINE
    );

    private static final Pattern SUBCLAUSE_PATTERN = Pattern.compile(
            "(?:^|[;:\\n]|\\bthat:\\s*)\\s*(\\([a-zA-Z0-9]+\\))\\s*"
    );

    @Async
    @Transactional
    public void processAsync(Long documentId) {
        documentRepository.findById(documentId).ifPresent(this::process);
    }

    @Transactional
    public void process(Document doc) {
        log.info("Processing document: {} ({})", doc.getFileName(), doc.getId());
        doc.setStatus(DocumentStatus.PROCESSING);
        documentRepository.save(doc);

        try {
            List<String> pages;
            if ("application/pdf".equals(doc.getFileType())) {
                pages = extractPdfPages(doc.getFilePath());
            } else {
                pages = extractDocxPages(doc.getFilePath());
            }

            // Clean up any existing pages and nodes if reprocessing
            pageRepository.findByDocumentIdOrderByPageNumber(doc.getId()).forEach(pageRepository::delete);
            indexNodeRepository.findByDocumentId(doc.getId()).forEach(indexNodeRepository::delete);

            // Save pages
            List<DocumentPage> savedPages = new ArrayList<>();
            for (int i = 0; i < pages.size(); i++) {
                DocumentPage page = DocumentPage.builder()
                        .document(doc)
                        .pageNumber(i + 1)
                        .textContent(pages.get(i))
                        .build();
                savedPages.add(pageRepository.save(page));
            }

            doc.setPageCount(pages.size());

            // Build PageIndex
            buildPageIndex(doc, pages);

            doc.setStatus(DocumentStatus.READY);
            documentRepository.save(doc);
            log.info("Document {} processed successfully: {} pages", doc.getId(), pages.size());

        } catch (Exception e) {
            log.error("Failed to process document {}", doc.getId(), e);
            doc.setStatus(DocumentStatus.FAILED);
            documentRepository.save(doc);
        }
    }

    private List<String> extractPdfPages(String filePath) throws IOException {
        List<String> pages = new ArrayList<>();
        try (PDDocument pdf = Loader.loadPDF(new File(filePath))) {
            PDFTextStripper stripper = new PDFTextStripper();
            int total = pdf.getNumberOfPages();
            for (int i = 1; i <= total; i++) {
                stripper.setStartPage(i);
                stripper.setEndPage(i);
                String text = stripper.getText(pdf);
                pages.add(text != null ? text.trim() : "");
            }
        }
        return pages;
    }

    private List<String> extractDocxPages(String filePath) throws IOException, TikaException, SAXException {
        Tika tika = new Tika();
        String content = tika.parseToString(new File(filePath));
        String[] parts = content.split("\f");
        if (parts.length > 1) {
            return Arrays.asList(parts);
        }
        List<String> pages = new ArrayList<>();
        int chunkSize = 3000;
        for (int i = 0; i < content.length(); i += chunkSize) {
            pages.add(content.substring(i, Math.min(i + chunkSize, content.length())));
        }
        return pages.isEmpty() ? List.of(content) : pages;
    }

    private void buildPageIndex(Document doc, List<String> pages) {
        // Create document root node
        IndexNode docNode = IndexNode.builder()
                .document(doc)
                .nodeType(NodeType.DOCUMENT)
                .title(doc.getFileName())
                .pageStart(1)
                .pageEnd(pages.size())
                .build();
        docNode = indexNodeRepository.save(docNode);

        IndexNode currentArticleNode = null;

        for (int i = 0; i < pages.size(); i++) {
            int pageNum = i + 1;
            String pageText = pages.get(i);
            if (pageText == null || pageText.isBlank()) {
                continue;
            }

            // Save full page text in page node without any truncation
            IndexNode pageNode = IndexNode.builder()
                    .document(doc)
                    .parent(docNode)
                    .nodeType(NodeType.PAGE)
                    .title("Page " + pageNum)
                    .pageStart(pageNum)
                    .pageEnd(pageNum)
                    .content(pageText)
                    .build();
            pageNode = indexNodeRepository.save(pageNode);

            // Find all headings on this page
            Matcher m = HEADING_PATTERN.matcher(pageText);
            List<HeadingMatch> headingMatches = new ArrayList<>();
            while (m.find()) {
                String title = m.group().trim();
                if (title.length() >= 3 && title.length() <= 200) {
                    headingMatches.add(new HeadingMatch(title, m.start(), m.end()));
                }
            }

            if (headingMatches.isEmpty()) {
                // Entire page text divided into safe chunks
                List<String> chunks = chunkTextSafely(pageText, 800, 150);
                for (int c = 0; c < chunks.size(); c++) {
                    IndexNode paraNode = IndexNode.builder()
                            .document(doc)
                            .parent(pageNode)
                            .nodeType(NodeType.PARAGRAPH)
                            .title("Page " + pageNum + (chunks.size() > 1 ? " Part " + (c + 1) : ""))
                            .pageStart(pageNum)
                            .pageEnd(pageNum)
                            .content(chunks.get(c))
                            .build();
                    indexNodeRepository.save(paraNode);
                }
                continue;
            }

            // Text before the first heading (e.g. preamble)
            if (headingMatches.get(0).start > 0) {
                String preamble = pageText.substring(0, headingMatches.get(0).start).trim();
                if (preamble.length() >= 20) {
                    List<String> preambleChunks = chunkTextSafely(preamble, 800, 150);
                    for (int c = 0; c < preambleChunks.size(); c++) {
                        IndexNode pNode = IndexNode.builder()
                                .document(doc)
                                .parent(pageNode)
                                .nodeType(NodeType.PARAGRAPH)
                                .title("Page " + pageNum + " Preamble" + (preambleChunks.size() > 1 ? " Part " + (c + 1) : ""))
                                .pageStart(pageNum)
                                .pageEnd(pageNum)
                                .content(preambleChunks.get(c))
                                .build();
                        indexNodeRepository.save(pNode);
                    }
                }
            }

            // Process each heading and its associated body
            for (int h = 0; h < headingMatches.size(); h++) {
                HeadingMatch currentHeading = headingMatches.get(h);
                int bodyStart = currentHeading.end;
                int bodyEnd = (h + 1 < headingMatches.size()) ? headingMatches.get(h + 1).start : pageText.length();
                String bodyText = (bodyStart < bodyEnd) ? pageText.substring(bodyStart, bodyEnd).trim() : "";

                NodeType nodeType = detectNodeType(currentHeading.title);
                boolean isArticleOrChapter = (nodeType == NodeType.CHAPTER ||
                        currentHeading.title.toUpperCase().startsWith("ARTICLE"));

                IndexNode parentNode = isArticleOrChapter ? pageNode : (currentArticleNode != null ? currentArticleNode : pageNode);

                IndexNode sectionNode = IndexNode.builder()
                        .document(doc)
                        .parent(parentNode)
                        .nodeType(nodeType)
                        .title(currentHeading.title)
                        .pageStart(pageNum)
                        .pageEnd(pageNum)
                        .content(bodyText.isBlank() ? null : bodyText)
                        .build();
                sectionNode = indexNodeRepository.save(sectionNode);

                if (isArticleOrChapter) {
                    currentArticleNode = sectionNode;
                }

                if (bodyText.isBlank()) {
                    continue;
                }

                // Check for legal subclauses like (a), (b), (c)
                List<HeadingMatch> subclauseMatches = findSubclauseMarkers(bodyText);
                if (subclauseMatches.size() > 1) {
                    for (int s = 0; s < subclauseMatches.size(); s++) {
                        HeadingMatch scm = subclauseMatches.get(s);
                        int cStart = scm.end;
                        int cEnd = (s + 1 < subclauseMatches.size()) ? subclauseMatches.get(s + 1).start : bodyText.length();
                        String clauseBody = bodyText.substring(cStart, cEnd).trim();
                        String fullClauseText = scm.title + " " + clauseBody;

                        IndexNode subNode = IndexNode.builder()
                                .document(doc)
                                .parent(sectionNode)
                                .nodeType(NodeType.SUBSECTION)
                                .title(currentHeading.title + " " + scm.title)
                                .pageStart(pageNum)
                                .pageEnd(pageNum)
                                .content(fullClauseText)
                                .build();
                        indexNodeRepository.save(subNode);
                    }
                } else {
                    // Paragraph splitting with safe chunking
                    String[] paragraphs = bodyText.split("\n\n+");
                    int paraIndex = 1;
                    for (String para : paragraphs) {
                        para = para.trim();
                        if (para.length() < 15) continue;

                        List<String> chunks = chunkTextSafely(para, 800, 150);
                        for (int c = 0; c < chunks.size(); c++) {
                            IndexNode pNode = IndexNode.builder()
                                    .document(doc)
                                    .parent(sectionNode)
                                    .nodeType(NodeType.PARAGRAPH)
                                    .title(currentHeading.title + (paragraphs.length > 1 ? " Para " + paraIndex : ""))
                                    .pageStart(pageNum)
                                    .pageEnd(pageNum)
                                    .content(chunks.get(c))
                                    .build();
                            indexNodeRepository.save(pNode);
                        }
                        paraIndex++;
                    }
                }
            }
        }
    }

    private List<HeadingMatch> findSubclauseMarkers(String text) {
        List<HeadingMatch> list = new ArrayList<>();
        Matcher m = SUBCLAUSE_PATTERN.matcher(text);
        while (m.find()) {
            list.add(new HeadingMatch(m.group(1).trim(), m.start(1), m.end(1)));
        }
        return list;
    }

    private List<String> chunkTextSafely(String text, int targetSize, int overlap) {
        List<String> chunks = new ArrayList<>();
        if (text == null || text.isBlank()) return chunks;
        if (text.length() <= targetSize) {
            chunks.add(text);
            return chunks;
        }

        int start = 0;
        while (start < text.length()) {
            int end = Math.min(start + targetSize, text.length());
            if (end < text.length()) {
                int breakPoint = Math.max(text.lastIndexOf("\n", end), text.lastIndexOf(". ", end));
                if (breakPoint > start + (targetSize / 2)) {
                    end = breakPoint + 1;
                }
            }
            chunks.add(text.substring(start, end).trim());
            if (end >= text.length()) break;
            start = Math.max(start + 1, end - overlap);
        }
        return chunks;
    }

    private NodeType detectNodeType(String heading) {
        String h = heading.toUpperCase();
        if (h.startsWith("CHAPTER")) return NodeType.CHAPTER;
        if (h.startsWith("SECTION")) return NodeType.SECTION;
        if (h.startsWith("ARTICLE") || h.startsWith("PART")) return NodeType.SECTION;
        if (h.matches("^\\d+\\.\\d+.*")) return NodeType.SECTION;
        return NodeType.HEADING;
    }

    private record HeadingMatch(String title, int start, int end) {}
}
