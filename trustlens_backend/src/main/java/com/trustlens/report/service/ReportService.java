package com.trustlens.report.service;

import com.trustlens.report.dto.InvestigationReportDto;

public interface ReportService {
    InvestigationReportDto buildReport(String investigationId);
    byte[] downloadReport(String investigationId, String format);
}
