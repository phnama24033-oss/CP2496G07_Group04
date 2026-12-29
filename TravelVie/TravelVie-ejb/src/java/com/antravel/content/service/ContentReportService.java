package com.antravel.content.service;

import jakarta.ejb.Local;

// [BỔ SUNG CỦA LOAN - BÁO CÁO CẨM NANG]
@Local
public interface ContentReportService {
    ContentReportView getReport();
}
