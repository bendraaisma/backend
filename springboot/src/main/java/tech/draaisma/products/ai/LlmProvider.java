package tech.draaisma.products.ai;

import java.util.List;

import org.springframework.ai.tool.ToolCallback;

public interface LlmProvider {
  AiTopicClassification classify(List<AiChatMessage> history);

  String chat(List<AiChatMessage> history, ToolCallback productSearchTool);

  boolean probe();
}
