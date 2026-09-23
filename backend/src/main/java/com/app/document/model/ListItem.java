package com.app.document.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ListItem(
    String id,
    List<InlineSpan> content,
    DocumentBlock nestedList
) {
    public ListItem(String id, List<InlineSpan> content) {
        this(id, content, null);
    }
}
