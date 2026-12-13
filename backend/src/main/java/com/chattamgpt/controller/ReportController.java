package com.chattamgpt.controller;

import com.chattamgpt.dto.ReportDto;
import com.chattamgpt.entity.User;
import com.chattamgpt.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @PostMapping("/{conversationId}")
    public ResponseEntity<byte[]> generate(@PathVariable Long conversationId,
                                            @AuthenticationPrincipal User user) {
        byte[] pdf = reportService.generateReport(conversationId, user);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"chattamgpt-report.pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping
    public ResponseEntity<List<ReportDto>> list(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(reportService.getReports(user.getId()));
    }
}
