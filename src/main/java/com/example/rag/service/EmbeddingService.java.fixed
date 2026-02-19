package com.example.rag.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingClient;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmbeddingService {

    private final EmbeddingClient embeddingClient;
    
    // 并行处理线程池
    private final ExecutorService executorService = Executors.newFixedThreadPool(10);

    /**
     * 为单个文档生成嵌入向量
     */
    public List<Double> embedDocument(Document document) {
        try {
            EmbeddingRequest request = new EmbeddingRequest(List.of(document.getContent()), null);
            EmbeddingResponse response = embeddingClient.call(request);
            
            if (!response.getResults().isEmpty()) {
                List<Double> embedding = response.getResults().get(0).getOutput();
                document.setEmbedding(embedding);
                log.debug("Generated embedding for document: {}", document.getId());
                return embedding;
            }
        } catch (Exception e) {
            log.error("Failed to generate embedding for document: {}", document.getId(), e);
        }
        return new ArrayList<>();
    }

    /**
     * 为文档列表批量生成嵌入向量
     */
    public List<Document> embedDocuments(List<Document> documents) {
        log.info("Starting to embed {} documents", documents.size());
        
        List<Document> embeddedDocuments = new ArrayList<>();
        
        // 批量处理以提高效率
        int batchSize = 10; // 每批处理10个文档
        
        for (int i = 0; i < documents.size(); i += batchSize) {
            int endIndex = Math.min(i + batchSize, documents.size());
            List<Document> batch = documents.subList(i, endIndex);
            
            try {
                List<String> contents = batch.stream()
                    .map(Document::getContent)
                    .toList();
                
                EmbeddingRequest request = new EmbeddingRequest(contents, null);
                EmbeddingResponse response = embeddingClient.call(request);
                
                // 将嵌入向量分配给对应的文档
                for (int j = 0; j < batch.size(); j++) {
                    Document doc = batch.get(j);
                    if (j < response.getResults().size()) {
                        List<Double> embedding = response.getResults().get(j).getOutput();
                        doc.setEmbedding(embedding);
                        embeddedDocuments.add(doc);
                    }
                }
                
                log.debug("Embedded batch {}/{}", (i/batchSize)+1, (documents.size()+batchSize-1)/batchSize);
                
            } catch (Exception e) {
                log.error("Failed to embed batch starting at index {}", i, e);
                // 即使一批失败，也继续处理其他批次
            }
        }
        
        log.info("Completed embedding for {}/{} documents", embeddedDocuments.size(), documents.size());
        return embeddedDocuments;
    }

    /**
     * 异步生成嵌入向量
     */
    public CompletableFuture<List<Document>> embedDocumentsAsync(List<Document> documents) {
        return CompletableFuture.supplyAsync(() -> embedDocuments(documents), executorService);
    }

    /**
     * 为查询文本生成嵌入向量
     */
    public List<Double> embedQuery(String query) {
        try {
            EmbeddingRequest request = new EmbeddingRequest(List.of(query), null);
            EmbeddingResponse response = embeddingClient.call(request);
            
            if (!response.getResults().isEmpty()) {
                List<Double> embedding = response.getResults().get(0).getOutput();
                log.debug("Generated embedding for query");
                return embedding;
            }
        } catch (Exception e) {
            log.error("Failed to generate embedding for query", e);
        }
        return new ArrayList<>();
    }

    /**
     * 批量为查询生成嵌入向量
     */
    public List<List<Double>> embedQueries(List<String> queries) {
        try {
            EmbeddingRequest request = new EmbeddingRequest(queries, null);
            EmbeddingResponse response = embeddingClient.call(request);
            
            return response.getResults().stream()
                .map(result -> result.getOutput())
                .toList();
                
        } catch (Exception e) {
            log.error("Failed to embed queries", e);
            return new ArrayList<>();
        }
    }

    /**
     * 计算两个向量之间的余弦相似度
     */
    public double calculateCosineSimilarity(List<Double> vector1, List<Double> vector2) {
        if (vector1.size() != vector2.size()) {
            throw new IllegalArgumentException("Vectors must have the same dimension");
        }
        
        double dotProduct = 0.0;
        double norm1 = 0.0;
        double norm2 = 0.0;
        
        for (int i = 0; i < vector1.size(); i++) {
            double v1 = vector1.get(i);
            double v2 = vector2.get(i);
            dotProduct += v1 * v2;
            norm1 += v1 * v1;
            norm2 += v2 * v2;
        }
        
        if (norm1 == 0 || norm2 == 0) {
            return 0.0;
        }
        
        return dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }

    /**
     * 获取嵌入维度
     */
    public int getEmbeddingDimension() {
        // 测试嵌入以确定维度
        try {
            List<Double> testEmbedding = embedQuery("test");
            return testEmbedding.size();
        } catch (Exception e) {
            log.warn("Could not determine embedding dimension, defaulting to 1536", e);
            return 1536; // OpenAI ada-002的标准维度
        }
    }

    /**
     * 验证嵌入服务是否正常工作
     */
    public boolean isEmbeddingServiceHealthy() {
        try {
            List<Double> testEmbedding = embedQuery("health check");
            return testEmbedding.size() > 0;
        } catch (Exception e) {
            log.error("Embedding service health check failed", e);
            return false;
        }
    }

    /**
     * 关闭线程池
     */
    public void shutdown() {
        executorService.shutdown();
    }
}