package com.chattamgpt.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "citations")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Citation {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "message_id", nullable = false)
    private Message message;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id", nullable = false)
    private Document document;

    @Column(name = "page_number")
    private Integer pageNumber;

    @Column(name = "section_title", length = 500)
    private String sectionTitle;

    @Column(name = "quoted_text", columnDefinition = "TEXT")
    private String quotedText;
}
