package com.example.rag.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class RagServiceIntegrationTest {

    @Autowired
    private RagService ragService;

    @Test
    void testProcessAndQuery() throws IOException {
        // 创建测试文档
        String testContent = "Spring AI是一个强大的人工智能框架，它提供了简单易用的API来集成各种AI服务。" +
                           "Spring AI支持多种大语言模型，包括OpenAI、Anthropic等。" +
                           "通过Spring AI，开发者可以轻松构建智能应用。";
        
        MockMultipartFile testFile = new MockMultipartFile(
            "test.txt",
            "test.txt",
            "text/plain",
            testContent.getBytes(StandardCharsets.UTF_8)
        );

        // 执行RAG流程
        String query = "Spring AI支持哪些大语言模型？";
        RagService.RagResponse response = ragService.processAndQuery(testFile, query);

        // 验证结果
        assertThat(response).isNotNull();
        assertThat(response.getQuery()).isEqualTo(query);
        assertThat(response.getAnswer()).isNotEmpty();
        assertThat(response.getProcessingTimeMs()).isGreaterThan(0);
        assertThat(response.getTimestamp()).isNotNull();
    }

    @Test
    void testSystemStatus() {
        RagService.SystemStatus status = ragService.getStatus();
        
        assertThat(status).isNotNull();
        // 注意：在测试环境中，这些服务可能不可用
        // 我们主要验证方法能够正常执行
    }
}