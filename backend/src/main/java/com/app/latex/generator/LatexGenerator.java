package com.app.latex.generator;

import com.app.document.model.CanonicalDocument;
import com.app.document.model.DocumentAsset;
import com.app.document.model.DocumentMetadata;

import java.util.List;

public interface LatexGenerator {

    record LatexResult(
        String latexSource,
        List<DocumentAsset> assets,
        DocumentMetadata metadata
    ) {}

    LatexResult generate(CanonicalDocument documentModel);
}
