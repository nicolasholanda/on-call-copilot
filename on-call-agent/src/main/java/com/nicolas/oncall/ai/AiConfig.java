package com.nicolas.oncall.ai;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.nicolas.oncall.ai.tools.OnCallTools;
import com.nicolas.oncall.ai.tools.ProposalTools;
import com.nicolas.oncall.ai.tools.RunbookTools;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.mcp.McpToolProvider;
import dev.langchain4j.mcp.client.DefaultMcpClient;
import dev.langchain4j.mcp.client.McpClient;
import dev.langchain4j.mcp.client.transport.http.StreamableHttpMcpTransport;
import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.anthropic.AnthropicChatModel;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.pgvector.PgVectorEmbeddingStore;
import dev.langchain4j.store.memory.chat.InMemoryChatMemoryStore;

@Configuration
public class AiConfig {

    @Bean
    public ChatModel chatModel(@Value("${anthropic.api-key}") String apiKey, @Value("${anthropic.model}") String model) {
        return AnthropicChatModel.builder()
                .apiKey(apiKey)
                .modelName(model)
                .maxTokens(4096)
                .build();
    }

    @Bean
    public EmbeddingModel embeddingModel() {
        return new AllMiniLmL6V2EmbeddingModel();
    }

    @Bean
    public EmbeddingStore<TextSegment> embeddingStore(@Value("${pgvector.host}") String host,
                                                      @Value("${pgvector.port}") int port,
                                                      @Value("${pgvector.database}") String database,
                                                      @Value("${pgvector.user}") String user,
                                                      @Value("${pgvector.password}") String password,
                                                      @Value("${pgvector.table}") String table,
                                                      EmbeddingModel embeddingModel) {
        return PgVectorEmbeddingStore.builder()
                .host(host)
                .port(port)
                .database(database)
                .user(user)
                .password(password)
                .table(table)
                .dimension(embeddingModel.dimension())
                .createTable(true)
                .build();
    }

    @Bean(destroyMethod = "close")
    public McpClient grafanaMcpClient(@Value("${mcp.grafana-url}") String url) {
        return DefaultMcpClient.builder()
                .key("grafana")
                .transport(StreamableHttpMcpTransport.builder().url(url).timeout(Duration.ofSeconds(30)).build())
                .build();
    }

    @Bean
    public McpToolProvider mcpToolProvider(McpClient grafanaMcpClient) {
        return McpToolProvider.builder().mcpClients(grafanaMcpClient).build();
    }

    @Bean
    public ChatMemoryProvider chatMemoryProvider() {
        InMemoryChatMemoryStore store = new InMemoryChatMemoryStore();
        return memoryId -> MessageWindowChatMemory.builder()
                .id(memoryId)
                .maxMessages(40)
                .chatMemoryStore(store)
                .build();
    }

    @Bean
    public IncidentInvestigator incidentInvestigator(ChatModel chatModel, ChatMemoryProvider chatMemoryProvider,
                                                     McpToolProvider mcpToolProvider, RunbookTools runbookTools, OnCallTools onCallTools) {
        return AiServices.builder(IncidentInvestigator.class)
                .chatModel(chatModel)
                .chatMemoryProvider(chatMemoryProvider)
                .toolProvider(mcpToolProvider)
                .tools(runbookTools, onCallTools)
                .build();
    }

    @Bean
    public IncidentAssistant incidentAssistant(ChatModel chatModel, ChatMemoryProvider chatMemoryProvider, McpToolProvider mcpToolProvider,
                                               RunbookTools runbookTools, OnCallTools onCallTools, ProposalTools proposalTools) {
        return AiServices.builder(IncidentAssistant.class)
                .chatModel(chatModel)
                .chatMemoryProvider(chatMemoryProvider)
                .toolProvider(mcpToolProvider)
                .tools(runbookTools, onCallTools, proposalTools)
                .build();
    }
}
