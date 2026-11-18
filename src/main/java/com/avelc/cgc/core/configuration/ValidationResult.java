package com.avelc.cgc.core.configuration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ValidationResult {
    private static final ValidationResult VALID = new ValidationResult(Collections.emptyList());

    private final List<String> errors;

    public ValidationResult(List<String> errors) {
        this.errors = errors != null ? new ArrayList<>(errors) : Collections.emptyList();
    }

    public static ValidationResult valid() {
        return VALID;
    }

    public static ValidationResult ofErrors(List<String> errors) {
        return new ValidationResult(errors);
    }

    public boolean isValid() {
        return errors.isEmpty();
    }

    public List<String> getErrors() {
        return Collections.unmodifiableList(errors);
    }
}
