package com.app.document.dto;

import java.util.List;

public record DocumentValidateResponse(
    boolean valid,
    List<String> errors
) {
    public static DocumentValidateResponse success() {
        return new DocumentValidateResponse(true, List.of());
    }

    public static DocumentValidateResponse failure(List<String> errors) {
        return new DocumentValidateResponse(false, errors);
    }
}
