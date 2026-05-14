package com.rxbuddy.common.batch;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class BulkImportResult {

    private int totalRows;
    private int created;
    private int updated;
    private int failed;
    private List<ImportError> errors = new ArrayList<>();

    public void incrementCreated() { created++; }
    public void incrementUpdated() { updated++; }

    public void addError(int row, String message) {
        failed++;
        errors.add(new ImportError(row, message));
    }

    @Data
    public static class ImportError {
        private final int row;
        private final String message;
    }
}
