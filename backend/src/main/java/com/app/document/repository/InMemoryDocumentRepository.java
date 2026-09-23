package com.app.document.repository;

import com.app.document.model.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Repository
@ConditionalOnProperty(name = "app.firebase.enabled", havingValue = "false", matchIfMissing = true)
public class InMemoryDocumentRepository implements DocumentRepository {

    private final Map<String, CanonicalDocument> storage = new ConcurrentHashMap<>();

    public InMemoryDocumentRepository() {
        seedInitialDocuments();
    }

    private void seedInitialDocuments() {
        String now = Instant.now().toString();

        // 1. Resume
        CanonicalDocument resume = new CanonicalDocument();
        resume.setId("doc-resume-01");
        resume.setTitle("Senior Software Engineer Resume");
        resume.setTemplateId("resume");
        resume.setVersion(1);
        resume.setMetadata(new DocumentMetadata(
            "Alex Mercer", now, now, "Professional ATS Resume", "compiled", true, List.of("career", "resume")
        ));
        resume.setSettings(DocumentSettings.defaultSettings());
        resume.setBlocks(new ArrayList<>(List.of(
            DocumentBlock.heading("b_1", 1, List.of(InlineSpan.of("Alex Mercer"))),
            DocumentBlock.paragraph("b_2", "center", List.of(InlineSpan.of("San Francisco, CA | alex.mercer@email.com | github.com/alexmercer"))),
            DocumentBlock.divider("b_3"),
            DocumentBlock.heading("b_4", 2, List.of(InlineSpan.of("Professional Experience"))),
            DocumentBlock.paragraph("b_5", "left", List.of(
                InlineSpan.of("Senior Software Engineer", List.of(TextMark.of("bold"))),
                InlineSpan.of(" -- Apex Cloud Systems (2022 - Present)")
            )),
            DocumentBlock.list("b_6", false, List.of(
                new ListItem("li_1", List.of(InlineSpan.of("Architected distributed event streaming pipeline handling 40M+ events per day."))),
                new ListItem("li_2", List.of(InlineSpan.of("Reduced cloud infrastructure cost by 35% through container workload consolidation.")))
            )),
            DocumentBlock.heading("b_7", 2, List.of(InlineSpan.of("Education"))),
            DocumentBlock.paragraph("b_8", "left", List.of(
                InlineSpan.of("B.S. in Computer Science", List.of(TextMark.of("bold"))),
                InlineSpan.of(" -- University of California, Berkeley")
            ))
        )));
        storage.put(resume.getId(), resume);

        // 2. Research Paper
        CanonicalDocument paper = new CanonicalDocument();
        paper.setId("doc-paper-02");
        paper.setTitle("Distributed AST Systems (NeurIPS Draft)");
        paper.setTemplateId("research-paper");
        paper.setVersion(1);
        paper.setMetadata(new DocumentMetadata(
            "A. Author", now, now, "NeurIPS Draft submission", "draft", true, List.of("paper", "research")
        ));
        paper.setSettings(DocumentSettings.defaultSettings());
        paper.setBlocks(new ArrayList<>(List.of(
            DocumentBlock.heading("bp_1", 1, List.of(InlineSpan.of("High-Throughput Canonical AST Transformations in Browser Runtimes"))),
            DocumentBlock.heading("bp_2", 2, List.of(InlineSpan.of("Abstract"))),
            DocumentBlock.quote("bp_3", List.of(InlineSpan.of("This paper presents a formal evaluation of bidirectional AST serialization between ProseMirror data models and TeX syntactical trees."))),
            DocumentBlock.heading("bp_4", 2, List.of(InlineSpan.of("1. Introduction"))),
            DocumentBlock.paragraph("bp_5", "left", List.of(InlineSpan.of("Typesetting systems have historically enforced a dichotomy between visual manipulation and deterministic code-based formatting.")))
        )));
        storage.put(paper.getId(), paper);
    }

    @Override
    public List<CanonicalDocument> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public Optional<CanonicalDocument> findById(String id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public CanonicalDocument save(CanonicalDocument document) {
        if (document.getId() == null || document.getId().isBlank()) {
            document.setId("doc_" + UUID.randomUUID().toString().substring(0, 8));
        }
        storage.put(document.getId(), document);
        return document;
    }

    @Override
    public void deleteById(String id) {
        storage.remove(id);
    }

    @Override
    public boolean existsById(String id) {
        return storage.containsKey(id);
    }
}
