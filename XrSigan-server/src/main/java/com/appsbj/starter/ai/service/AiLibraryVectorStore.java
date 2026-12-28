package com.appsbj.starter.ai.service;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 按知识库分片的 VectorStore：每库一个 {@link SimpleVectorStore}，对话可按 libraryId 路由检索。
 */
public class AiLibraryVectorStore implements VectorStore {

    private final ConcurrentHashMap<String, SimpleVectorStore> stores = new ConcurrentHashMap<>();
    private volatile EmbeddingModel embeddingModel;

    public void bindEmbeddingModel(EmbeddingModel embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    public EmbeddingModel embeddingModel() {
        return embeddingModel;
    }

    public void clear() {
        stores.clear();
    }

    public Set<String> libraryIds() {
        return Set.copyOf(stores.keySet());
    }

    public SimpleVectorStore get(String libraryId) {
        return libraryId == null ? null : stores.get(libraryId);
    }

    public void replaceLibrary(String libraryId, SimpleVectorStore store) {
        Objects.requireNonNull(libraryId, "libraryId");
        Objects.requireNonNull(store, "store");
        stores.put(libraryId, store);
    }

    public void removeLibrary(String libraryId) {
        if (libraryId != null) {
            stores.remove(libraryId);
        }
    }

    public SimpleVectorStore createEmptyStore() {
        EmbeddingModel model = embeddingModel;
        if (model == null) {
            throw new IllegalStateException("EmbeddingModel 未绑定");
        }
        return SimpleVectorStore.builder(model).build();
    }

    @Override
    public void add(List<Document> documents) {
        if (documents == null || documents.isEmpty()) {
            return;
        }
        Map<String, List<Document>> grouped = new ConcurrentHashMap<>();
        for (Document doc : documents) {
            String libraryId = libraryIdOf(doc);
            grouped.computeIfAbsent(libraryId, k -> new ArrayList<>()).add(doc);
        }
        for (Map.Entry<String, List<Document>> entry : grouped.entrySet()) {
            SimpleVectorStore store = stores.computeIfAbsent(entry.getKey(), id -> createEmptyStore());
            store.add(entry.getValue());
        }
    }

    @Override
    public void delete(List<String> idList) {
        if (idList == null || idList.isEmpty()) {
            return;
        }
        for (SimpleVectorStore store : stores.values()) {
            store.delete(idList);
        }
    }

    @Override
    public void delete(Filter.Expression filterExpression) {
        if (filterExpression == null) {
            return;
        }
        String onlyLibrary = extractExclusiveLibraryId(filterExpression);
        if (StringUtils.hasText(onlyLibrary) && stores.containsKey(onlyLibrary)) {
            stores.get(onlyLibrary).delete(filterExpression);
            return;
        }
        for (SimpleVectorStore store : stores.values()) {
            store.delete(filterExpression);
        }
    }

    @Override
    public List<Document> similaritySearch(SearchRequest request) {
        Objects.requireNonNull(request, "request");
        if (stores.isEmpty()) {
            return List.of();
        }
        String onlyLibrary = request.hasFilterExpression()
                ? extractExclusiveLibraryId(request.getFilterExpression())
                : null;
        if (StringUtils.hasText(onlyLibrary)) {
            List<Document> hits = new ArrayList<>();
            SimpleVectorStore exact = stores.get(onlyLibrary);
            if (exact != null) {
                hits.addAll(exact.similaritySearch(request));
            }
            SimpleVectorStore legacy = stores.get(AiVectorStorePaths.LEGACY_MERGED_KEY);
            if (legacy != null && !AiVectorStorePaths.LEGACY_MERGED_KEY.equals(onlyLibrary)) {
                hits.addAll(legacy.similaritySearch(request));
            }
            return topByScore(hits, request.getTopK());
        }
        List<Document> merged = new ArrayList<>();
        for (SimpleVectorStore store : stores.values()) {
            merged.addAll(store.similaritySearch(request));
        }
        return topByScore(merged, request.getTopK());
    }

    @Override
    public <T> Optional<T> getNativeClient() {
        return Optional.empty();
    }

    private static List<Document> topByScore(List<Document> docs, int topK) {
        if (docs.isEmpty() || topK <= 0) {
            return List.of();
        }
        return docs.stream()
                .sorted(Comparator.comparing(Document::getScore, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(topK)
                .toList();
    }

    private static String libraryIdOf(Document doc) {
        if (doc == null || doc.getMetadata() == null) {
            return AiVectorStorePaths.LEGACY_MERGED_KEY;
        }
        Object value = doc.getMetadata().get("libraryId");
        if (value == null || !StringUtils.hasText(String.valueOf(value))) {
            return AiVectorStorePaths.LEGACY_MERGED_KEY;
        }
        return String.valueOf(value).trim();
    }

    /**
     * 若表达式是「libraryId EQ x」或「(libraryId EQ x) AND …」中可唯一确定的库 id，则返回该 id。
     */
    static String extractExclusiveLibraryId(Filter.Expression expr) {
        if (expr == null) {
            return null;
        }
        if (expr.type() == Filter.ExpressionType.EQ
                && expr.left() instanceof Filter.Key key
                && "libraryId".equals(key.key())
                && expr.right() instanceof Filter.Value value
                && value.value() != null) {
            return String.valueOf(value.value()).trim();
        }
        if (expr.type() == Filter.ExpressionType.AND) {
            String left = expr.left() instanceof Filter.Expression le ? extractExclusiveLibraryId(le) : null;
            String right = expr.right() instanceof Filter.Expression re ? extractExclusiveLibraryId(re) : null;
            if (StringUtils.hasText(left) && StringUtils.hasText(right) && !left.equals(right)) {
                return null;
            }
            return StringUtils.hasText(left) ? left : right;
        }
        return null;
    }
}
