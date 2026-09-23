package com.app.pdf.exception;

public class PdfValidationException extends RuntimeException {

    private final String errorCode;

    public PdfValidationException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public PdfValidationException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
