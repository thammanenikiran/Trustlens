package com.trustlens.report.controller;

import com.trustlens.common.ApiResponse;
import com.trustlens.report.dto.InvestigationReportDto;
import com.trustlens.report.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Reports", description = "Investigation report compilation and export in PDF, JSON, and CSV formats")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/{investigationId}")
    @Operation(summary = "Get full structured investigation report in JSON format")
    public ResponseEntity<ApiResponse<InvestigationReportDto>> getReport(@PathVariable String investigationId) {
        return ResponseEntity.ok(ApiResponse.success(reportService.buildReport(investigationId)));
    }

    @GetMapping("/{investigationId}/download")
    @Operation(summary = "Download investigation report file in PDF, JSON, or CSV format")
    public ResponseEntity<byte[]> downloadReport(
            @PathVariable String investigationId,
            @RequestParam(value = "format", required = false, defaultValue = "pdf") String format) {
        byte[] bytes = reportService.downloadReport(investigationId, format);
        String filename = "TrustLens-Report-" + investigationId + "." + format.toLowerCase();

        MediaType mediaType = switch (format.toLowerCase()) {
            case "pdf" -> MediaType.APPLICATION_PDF;
            case "csv" -> MediaType.parseMediaType("text/csv");
            default -> MediaType.APPLICATION_JSON;
        };

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(bytes);
    }
}
