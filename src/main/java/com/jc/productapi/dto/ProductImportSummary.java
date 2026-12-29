package com.jc.productapi.dto;

import java.util.List;

public record ProductImportSummary(
        int received,
        int created,
        int updated,
        int failed,
        List<String> errors) {
}
