package com.example.rag.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class VectorStoreService {

    private final VectorStore vectorStore;
    private final EmbeddingService embeddingService;

    @Value("${rag.retrieval.top-k:4}")
    private int topK;

    @Value("${rag.retrieval.similarity-threshold:0.7}")
    private double similarityThreshold;

    /**
     * 存储文档到向量数据库
     */
    public void storeDocuments(List<Document> documents) {
        try {
            log.info("Storing {} documents to vector store", documents.size());
            
            // 先生成嵌入向量
            List<Document> embeddedDocs = embeddingService.embedDocuments(documents);
            
            // 存储到向量数据库
            vectorStore.add(embeddedDocs);
            
            log.info("Successfully stored {} documents", embeddedDocs.size());
            
        } catch (Exception e) {
            log.error("Failed to store documents to vector store", e);
            throw new RuntimeException("Failed to store documents", e);
        }
    }

    /**
     * 根据查询检索相关文档
     */
    public List<Document> searchDocuments(String query) {
        return searchDocuments(query, topK, similarityThreshold);
    }

    /**
     * 根据查询检索相关文档（自定义参数）
     */
    public List<Document> searchDocuments(String query, int topK, double threshold) {
        try {
            log.debug("Searching documents for query: {}", query);
            
            // 生成查询的嵌入向量
            List<Double> queryEmbedding = embeddingService.embedQuery(query);
            if (queryEmbedding.isEmpty()) {
                log.warn("Failed to generate embedding for query");
                return new ArrayList<>();
            }
            
            // 构建搜索请求
            SearchRequest searchRequest = SearchRequest.query(query)
                .withTopK(topK)
                .withSimilarityThreshold((float) threshold);
            
            // 执行搜索
            List<Document> results = vectorStore.similaritySearch(searchRequest);
            
            log.debug("Found {} relevant documents", results.size());
            return results;
            
        } catch (Exception e) {
            log.error("Failed to search documents", e);
            return new ArrayList<>();
        }
    }

    /**
     * 删除指定ID的文档
     */
    public void deleteDocument(String documentId) {
        try {
            vectorStore.delete(List.of(documentId));
            log.info("Deleted document: {}", documentId);
        } catch (Exception e) {
            log.error("Failed to delete document: {}", documentId, e);
            throw new RuntimeException("Failed to delete document", e);
        }
    }

    /**
     * 删除多个文档
     */
    public void deleteDocuments(List<String> documentIds) {
        try {
            vectorStore.delete(documentIds);
            log.info("Deleted {} documents", documentIds.size());
        } catch (Exception e) {
            log.error("Failed to delete documents", e);
            throw new RuntimeException("Failed to delete documents", e);
        }
    }

    /**
     * 清空所有文档
     */
    public void clearAllDocuments() {
        try {
            // 注意：这会删除所有存储的文档
            log.warn("Clearing all documents from vector store");
            // 实现取决于具体的向量存储实现
        } catch (Exception e) {
            log.error("Failed to clear documents", e);
            throw new RuntimeException("Failed to clear documents", e);
        }
    }

    /**
     * 获取文档统计信息
     */
    public DocumentStatistics getStatistics() {
        try {
            // 这需要根据具体实现来获取统计信息
            // 目前返回基本统计
            return new DocumentStatistics(0, 0, System.currentTimeMillis());
        } catch (Exception e) {
            log.error("Failed to get statistics", e);
            return new DocumentStatistics(0, 0, System.currentTimeMillis());
        }
    }

    /**
     * 验证向量存储连接状态
     */
    public boolean isVectorStoreHealthy() {
        try {
            // 执行简单的健康检查
            SearchRequest healthCheck = SearchRequest.query("test")
                .withTopK(1)
                .withSimilarityThreshold(0.9f);
            
            vectorStore.similaritySearch(healthCheck);
            return true;
        } catch (Exception e) {
            log.error("Vector store health check failed", e);
            return false;
        }
    }

    /**
     * 更新文档
     */
    public void updateDocument(Document document) {
        try {
            // 先删除旧文档
            deleteDocument(document.getId());
            
            // 重新生成嵌入并向量存储
            embeddingService.embedDocument(document);
            vectorStore.add(List.of(document));
            
            log.info("Updated document: {}", document.getId());
        } catch (Exception e) {
            log.error("Failed to update document: {}", document.getId(), e);
            throw new RuntimeException("Failed to update document", e);
        }
    }

    /**
     * 批量更新文档
     */
    public void updateDocuments(List<Document> documents) {
        try {
            List<String> documentIds = documents.stream()
                .map(Document::getId)
                .toList();
                
            // 删除旧文档
            deleteDocuments(documentIds);
            
            // 批量重新存储
            storeDocuments(documents);
            
            log.info("Updated {} documents", documents.size());
        } catch (Exception e) {
            log.error("Failed to update documents", e);
            throw new RuntimeException("Failed to update documents", e);
        }
    }

    /**
     * 文档统计信息数据类
     */
    public record DocumentStatistics(
        long totalDocuments,
        long totalChunks,
        long lastUpdated
    ) {}

    /**
     * 搜索结果包装类
     */
    public record SearchResult(
        Document document,
        double similarityScore,
        int rank
    ) {}
}