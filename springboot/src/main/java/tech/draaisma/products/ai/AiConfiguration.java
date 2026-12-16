package tech.draaisma.products.ai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.model.tool.DefaultToolCallingManager;
import org.springframework.ai.tool.execution.DefaultToolExecutionExceptionProcessor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(AiProperties.class)
public class AiConfiguration {
  @Bean
  ChatClient aiChatClient(ChatModel chatModel, AiProperties properties) {
    return ChatClient.builder(chatModel)
        .defaultAdvisors(defaultAdvisors(Math.max(1, properties.getMaximumToolIterations())))
        .build();
  }

  private ToolCallingAdvisor defaultAdvisors(int maximumToolCalls) {
    return ToolCallingAdvisor.builder()
        .toolCallingManager(toolCallingManager(maximumToolCalls))
        .build();
  }

  private DefaultToolCallingManager toolCallingManager(int maximumToolCalls) {
    return DefaultToolCallingManager.builder()
        .maxCallsPerTool(maximumToolCalls)
        .maxTotalToolCalls(maximumToolCalls)
        .resolutionFallbackEnabled(false)
        .toolExecutionExceptionProcessor(
            DefaultToolExecutionExceptionProcessor.builder().alwaysThrow(true).build())
        .build();
  }
}
