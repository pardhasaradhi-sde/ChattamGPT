package com.chattamgpt.service;

import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Document;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.pdf.PdfWriter;
import com.chattamgpt.dto.*;
import com.chattamgpt.entity.*;
import com.chattamgpt.exception.ChattamGptException;
import com.chattamgpt.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ArrayList;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReportService {

    private final ReportRepository reportRepository;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final CitationRepository citationRepository;

    @Value("${app.file-storage-path:./storage}")
    private String storagePath;

    public byte[] generateReport(Long conversationId, User user) {
        Conversation conv = conversationRepository.findByIdAndUserId(conversationId, user.getId())
                .orElseThrow(() -> ChattamGptException.notFound("Conversation not found"));

        List<Message> messages = messageRepository.findByConversationIdOrderByCreatedAt(conversationId);

        try {
            byte[] pdfBytes = buildPdf(conv, messages, user);

            // Save report record
            String filename = "report_" + conversationId + "_" + System.currentTimeMillis() + ".pdf";
            Path reportDir = Path.of(storagePath, "reports");
            Files.createDirectories(reportDir);
            Path reportPath = reportDir.resolve(filename);
            Files.write(reportPath, pdfBytes);

            Report report = Report.builder()
                    .user(user)
                    .conversation(conv)
                    .filePath(reportPath.toString())
                    .build();
            reportRepository.save(report);

            return pdfBytes;
        } catch (Exception e) {
            log.error("Failed to generate report", e);
            throw ChattamGptException.internal("Failed to generate report: " + e.getMessage());
        }
    }

    private byte[] buildPdf(Conversation conv, List<Message> messages, User user) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 50, 50, 60, 60);
        PdfWriter.getInstance(doc, baos);
        doc.open();

        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, BaseColor.DARK_GRAY);
        Font headingFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, new BaseColor(30, 80, 160));
        Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 11, BaseColor.BLACK);
        Font smallFont = FontFactory.getFont(FontFactory.HELVETICA, 9, BaseColor.GRAY);
        Font disclaimerFont = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 9, BaseColor.GRAY);

        // Title
        Paragraph title = new Paragraph("CHATTAMGPT LEGAL INFORMATION REPORT", titleFont);
        title.setAlignment(Element.ALIGN_CENTER);
        doc.add(title);
        doc.add(new Paragraph("\n"));

        // Metadata
        doc.add(new Paragraph("Conversation: " + conv.getTitle(), bodyFont));
        doc.add(new Paragraph("Generated: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm")), smallFont));
        doc.add(new Paragraph("User: " + user.getName(), smallFont));
        doc.add(new Paragraph("\n"));

        // Messages
        for (Message m : messages) {
            if (m.getRole().name().equals("USER")) {
                doc.add(new Paragraph("Question:", headingFont));
                doc.add(new Paragraph(m.getContent(), bodyFont));
                doc.add(new Paragraph("\n"));
            } else if (m.getRole().name().equals("ASSISTANT")) {
                doc.add(new Paragraph("AI Answer:", headingFont));
                doc.add(new Paragraph(m.getContent(), bodyFont));
                doc.add(new Paragraph("\n"));

                // Citations
                List<Citation> citations = citationRepository.findByMessageId(m.getId());
                if (!citations.isEmpty()) {
                    doc.add(new Paragraph("Legal Sources:", headingFont));
                    for (Citation c : citations) {
                        String citText = "• " + c.getDocument().getFileName();
                        if (c.getPageNumber() != null) citText += " | Page " + c.getPageNumber();
                        if (c.getSectionTitle() != null) citText += " | " + c.getSectionTitle();
                        doc.add(new Paragraph(citText, bodyFont));
                        if (c.getQuotedText() != null && !c.getQuotedText().isBlank()) {
                            doc.add(new Paragraph("  \"" + c.getQuotedText().substring(0, Math.min(c.getQuotedText().length(), 200)) + "...\"", smallFont));
                        }
                    }
                    doc.add(new Paragraph("\n"));
                }
            }
        }

        // Disclaimer
        doc.add(new Paragraph("DISCLAIMER", headingFont));
        doc.add(new Paragraph(
                "ChattamGPT provides AI-generated legal information for educational and informational purposes only. " +
                "It does not constitute legal advice or establish an attorney-client relationship. " +
                "Always consult a qualified legal professional for advice specific to your situation.",
                disclaimerFont));

        doc.close();
        return baos.toByteArray();
    }

    public List<ReportDto> getReports(Long userId) {
        return reportRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(r -> new ReportDto(r.getId(),
                        r.getConversation() != null ? r.getConversation().getId() : null,
                        r.getConversation() != null ? r.getConversation().getTitle() : "Report",
                        r.getCreatedAt()))
                .toList();
    }
}
