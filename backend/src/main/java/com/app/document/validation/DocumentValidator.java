package com.app.document.validation;

import com.app.document.dto.DocumentValidateResponse;
import com.app.document.model.*;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class DocumentValidator {

    public DocumentValidateResponse validate(CanonicalDocument doc) {
        List<String> errors = new ArrayList<>();

        if (doc == null) {
            errors.add("Document payload cannot be null");
            return DocumentValidateResponse.failure(errors);
        }

        if (doc.getTitle() == null || doc.getTitle().isBlank()) {
            errors.add("Document title cannot be blank");
        }

        if (doc.getBlocks() == null) {
            errors.add("Document blocks array cannot be null");
            return DocumentValidateResponse.failure(errors);
        }

        for (int i = 0; i < doc.getBlocks().size(); i++) {
            DocumentBlock block = doc.getBlocks().get(i);
            validateBlock(block, "blocks[" + i + "]", errors);
        }

        if (!errors.isEmpty()) {
            return DocumentValidateResponse.failure(errors);
        }

        return DocumentValidateResponse.success();
    }

    private void validateBlock(DocumentBlock block, String path, List<String> errors) {
        if (block == null) {
            errors.add(path + " is null");
            return;
        }

        if (block.getType() == null) {
            errors.add(path + ".type is missing or invalid");
            return;
        }

        switch (block.getType()) {
            case HEADING -> {
                if (block.getLevel() == null || block.getLevel() < 1 || block.getLevel() > 3) {
                    errors.add(path + ".level must be 1, 2, or 3 (found: " + block.getLevel() + ")");
                }
                validateInlineContent(block.getContent(), path + ".content", errors);
            }
            case PARAGRAPH -> {
                validateInlineContent(block.getContent(), path + ".content", errors);
            }
            case BULLET_LIST, ORDERED_LIST -> {
                if (block.getItems() == null) {
                    errors.add(path + ".items cannot be null for list block");
                } else {
                    for (int j = 0; j < block.getItems().size(); j++) {
                        ListItem item = block.getItems().get(j);
                        validateInlineContent(item.content(), path + ".items[" + j + "].content", errors);
                        if (item.nestedList() != null) {
                            validateBlock(item.nestedList(), path + ".items[" + j + "].nestedList", errors);
                        }
                    }
                }
            }
            case QUOTE -> {
                validateInlineContent(block.getContent(), path + ".content", errors);
            }
            case DIVIDER -> {
                // Divider has no content to validate
            }
            default -> {}
        }
    }

    private void validateInlineContent(List<InlineSpan> spans, String path, List<String> errors) {
        if (spans == null) return;
        for (int k = 0; k < spans.size(); k++) {
            InlineSpan span = spans.get(k);
            if (span == null) continue;
            if (span.marks() != null) {
                for (TextMark mark : span.marks()) {
                    if (mark == null || mark.type() == null) {
                        errors.add(path + "[" + k + "].marks has invalid mark");
                    } else if ("link".equalsIgnoreCase(mark.type())) {
                        String href = mark.attrs() != null ? mark.attrs().get("href") : null;
                        if (href == null || href.isBlank()) {
                            errors.add(path + "[" + k + "].marks[link] must have a non-empty href attribute");
                        }
                    }
                }
            }
        }
    }
}
