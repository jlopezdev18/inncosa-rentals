package com.inncosa.rentals.reports.dto;

import java.util.List;

public record ReportPage<T, S>(List<T> records, long total, int page, int size, S summary) { }
