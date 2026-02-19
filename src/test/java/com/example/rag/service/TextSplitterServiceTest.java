package com.example.rag.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class TextSplitterServiceTest {

    @Mock
    private org.springframework.ai.tokenizer.Tokenizer tokenizer;

    @InjectMocks
    private TextSplitterService textSplitterService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testSplitStats() {
        // 准备测试数据
        var originalDocs = java.util.List.of(
            new org.springframework.ai.document.Document("这是第一个文档的内容"),
            new org.springframework.ai.document.Document("这是第二个文档的内容，它比较长一些")
        );
        
        var splitDocs = java.util.List.of(
            new org.springframework.ai.document.Document("这是第一个文档的内容"),
            new org.springframework.ai.document.Document("这是第二个文档的内容，"),
            new org.springframework.ai.document.Document("它比较长一些")
        );

        // 执行测试
        TextSplitterService.SplitStats stats = textSplitterService.getSplitStats(originalDocs, splitDocs);

        // 验证结果
        assertThat(stats.originalDocCount()).isEqualTo(2);
        assertThat(stats.chunkCount()).isEqualTo(3);
        assertThat(stats.totalOriginalChars()).isEqualTo(31);
        assertThat(stats.totalSplitChars()).isEqualTo(33);
        assertThat(stats.averageChunkSize()).isGreaterThan(0);
    }
}