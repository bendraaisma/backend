package tech.draaisma.ai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.model.tool.DefaultToolCallingManager;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(AiProperties.class)
public class AiConfiguration {
  @Bean
  ChatClient aiChatClient(ChatModel chatModel, AiProperties properties) {
    int maximumToolCalls = Math.max(1, properties.getMaximumToolIterations());
    DefaultToolCallingManager toolCallingManager = DefaultToolCallingManager.builder()
        .maxCallsPerTool(maximumToolCalls)
        .maxTotalToolCalls(maximumToolCalls)
        .resolutionFallbackEnabled(false)
        .build();
    ToolCallingAdvisor toolCallingAdvisor = ToolCallingAdvisor.builder()
        .toolCallingManager(toolCallingManager)
        .build();
    return ChatClient.builder(chatModel)
        .defaultAdvisors(toolCallingAdvisor)
        .build();
  }
}
