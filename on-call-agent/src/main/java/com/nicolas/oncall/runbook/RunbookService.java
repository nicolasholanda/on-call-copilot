package com.nicolas.oncall.runbook;

import static dev.langchain4j.store.embedding.filter.MetadataFilterBuilder.metadataKey;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.nicolas.oncall.incident.RunbookDraft;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import jakarta.annotation.PostConstruct;

@Service
public class RunbookService {

    private static final Logger log = LoggerFactory.getLogger(RunbookService.class);
    private static final String RUNBOOK_KEY = "runbook";

    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> embeddingStore;
    private final EmbeddingStoreIngestor ingestor;
    private final Path directory;

    public RunbookService(EmbeddingModel embeddingModel, EmbeddingStore<TextSegment> embeddingStore, @Value("${runbooks.path}") String path) {
        this.embeddingModel = embeddingModel;
        this.embeddingStore = embeddingStore;
        this.directory = Path.of(path).toAbsolutePath().normalize();
        this.ingestor = EmbeddingStoreIngestor.builder()
                .documentSplitter(DocumentSplitters.recursive(600, 60))
                .embeddingModel(embeddingModel)
                .embeddingStore(embeddingStore)
                .build();
    }

    @PostConstruct
    public void reindex() throws IOException {
        Files.createDirectories(directory);
        embeddingStore.removeAll();
        try (Stream<Path> files = Files.list(directory)) {
            List<Path> runbooks = files.filter(f -> f.toString().endsWith(".md")).toList();
            for (Path runbook : runbooks) {
                ingest(runbook.getFileName().toString(), Files.readString(runbook));
            }
            log.info("Indexed {} runbooks from {}", runbooks.size(), directory);
        }
    }

    public String search(String query) {
        Embedding queryEmbedding = embeddingModel.embed(query).content();
        List<EmbeddingMatch<TextSegment>> matches = embeddingStore.search(EmbeddingSearchRequest.builder()
                .queryEmbedding(queryEmbedding)
                .maxResults(3)
                .minScore(0.75)
                .build()).matches();
        log.info("Runbook search '{}' returned {} matches", query, matches.size());
        if (matches.isEmpty()) {
            return "No runbook matches this problem.";
        }
        return matches.stream()
                .map(m -> "[runbook: %s, score: %.2f]%n%s".formatted(m.embedded().metadata().getString(RUNBOOK_KEY), m.score(), m.embedded().text()))
                .collect(Collectors.joining("\n\n---\n\n"));
    }

    public String save(RunbookDraft draft) {
        String fileName = draft.title().toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "") + ".md";
        try {
            Files.writeString(directory.resolve(fileName), draft.markdown());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        embeddingStore.removeAll(metadataKey(RUNBOOK_KEY).isEqualTo(fileName));
        ingest(fileName, draft.markdown());
        log.info("Saved and indexed runbook {}", fileName);
        return fileName;
    }

    private void ingest(String fileName, String content) {
        ingestor.ingest(Document.from(content, Metadata.from(RUNBOOK_KEY, fileName)));
    }
}
