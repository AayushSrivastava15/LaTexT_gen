package com.app.latex.generator;

import com.app.document.model.CanonicalDocument;
import com.app.document.model.DocumentSettings;

import java.util.*;

public class LatexPreambleBuilder {

    private String documentClass = "article";
    private String fontSize = "11pt";
    private String margin = "1in";
    private String title;
    private String author;
    private boolean includeTitle = true;
    private final Set<String> packages = new LinkedHashSet<>();
    private final Map<String, String> packageOptions = new HashMap<>();

    public LatexPreambleBuilder() {
        // Base packages for reliable XeLaTeX rendering
        addPackage("fontspec");
        addPackage("geometry");
        addPackage("graphicx");
        addPackage("hyperref");
        addPackage("enumitem");
    }

    public static LatexPreambleBuilder fromDocument(CanonicalDocument doc) {
        LatexPreambleBuilder builder = new LatexPreambleBuilder();
        if (doc == null) return builder;

        DocumentSettings settings = doc.getSettings();
        if (settings != null) {
            if (settings.documentClass() != null && !settings.documentClass().isBlank()) {
                builder.setDocumentClass(settings.documentClass());
            }
            if (settings.fontSize() != null && !settings.fontSize().isBlank()) {
                builder.setFontSize(settings.fontSize());
            }
            if (settings.margins() != null && settings.margins().get("top") != null) {
                builder.setMargin(settings.margins().get("top"));
            }
        }

        if (doc.getTitle() != null && !doc.getTitle().isBlank()) {
            builder.setTitle(doc.getTitle());
        }

        if (doc.getMetadata() != null && doc.getMetadata().author() != null) {
            builder.setAuthor(doc.getMetadata().author());
        }

        return builder;
    }

    public LatexPreambleBuilder setDocumentClass(String documentClass) {
        if (documentClass != null && !documentClass.isBlank()) {
            this.documentClass = documentClass;
        }
        return this;
    }

    public LatexPreambleBuilder setFontSize(String fontSize) {
        if (fontSize != null && !fontSize.isBlank()) {
            this.fontSize = fontSize;
        }
        return this;
    }

    public LatexPreambleBuilder setMargin(String margin) {
        if (margin != null && !margin.isBlank()) {
            this.margin = margin;
        }
        return this;
    }

    public LatexPreambleBuilder setTitle(String title) {
        this.title = title;
        return this;
    }

    public LatexPreambleBuilder setAuthor(String author) {
        this.author = author;
        return this;
    }

    public LatexPreambleBuilder setIncludeTitle(boolean includeTitle) {
        this.includeTitle = includeTitle;
        return this;
    }

    public LatexPreambleBuilder addPackage(String packageName) {
        if (packageName != null && !packageName.isBlank()) {
            packages.add(packageName.trim());
        }
        return this;
    }

    public LatexPreambleBuilder addPackage(String packageName, String options) {
        if (packageName != null && !packageName.isBlank()) {
            packages.add(packageName.trim());
            if (options != null && !options.isBlank()) {
                packageOptions.put(packageName.trim(), options.trim());
            }
        }
        return this;
    }

    public String buildHeader() {
        StringBuilder sb = new StringBuilder();

        // Document Class
        sb.append(String.format("\\documentclass[%s]{%s}\n\n", fontSize, documentClass));

        // Package Declarations (deduplicated)
        for (String pkg : packages) {
            if ("geometry".equalsIgnoreCase(pkg)) {
                // geometry handled separately below with margins
                continue;
            }
            String opts = packageOptions.get(pkg);
            if (opts != null && !opts.isBlank()) {
                sb.append(String.format("\\usepackage[%s]{%s}\n", opts, pkg));
            } else {
                sb.append(String.format("\\usepackage{%s}\n", pkg));
            }
        }

        // Geometry Margin
        sb.append("\\usepackage{geometry}\n");
        sb.append(String.format("\\geometry{margin=%s}\n\n", margin));

        // Hyperref configuration
        sb.append("\\hypersetup{\n");
        sb.append("    colorlinks=true,\n");
        sb.append("    linkcolor=blue,\n");
        sb.append("    urlcolor=blue\n");
        sb.append("}\n\n");

        // Title and Author
        if (includeTitle && title != null && !title.isBlank()) {
            sb.append(String.format("\\title{%s}\n", LatexEscaper.escape(title)));
            if (author != null && !author.isBlank()) {
                sb.append(String.format("\\author{%s}\n", LatexEscaper.escape(author)));
            } else {
                sb.append("\\author{}\n");
            }
            sb.append("\\date{\\today}\n\n");
        }

        sb.append("\\begin{document}\n\n");

        if (includeTitle && title != null && !title.isBlank()) {
            sb.append("\\maketitle\n\n");
        }

        return sb.toString();
    }

    public String buildFooter() {
        return "\n\\end{document}\n";
    }
}
