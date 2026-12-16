package com.rbma.hostel.service;

/**
 * A business rule was broken, for example "No beds available" or a blank field.
 * code is a short machine-readable name (NO_BED, BALANCE_DUE, ID_NOT_FOUND, ...),
 * field (optional) is the form field to highlight.
 */
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String code;
    private final String field;

    public BusinessException(String code, String message) {
        this(code, message, null);
    }

    public BusinessException(String code, String message, String field) {
        super(message);
        this.code = code;
        this.field = field;
    }

    public String getCode() {
        return code;
    }

    public String getField() {
        return field;
    }
}
