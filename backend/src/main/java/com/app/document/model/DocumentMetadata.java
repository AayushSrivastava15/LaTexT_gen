package com.app.document.model;

import java.util.List;

public record DocumentMetadata(
    String author,
    String createdAt,
    String updatedAt,
    String description,
    String status,
    Boolean favorite,
    List<String> tags
) {}
