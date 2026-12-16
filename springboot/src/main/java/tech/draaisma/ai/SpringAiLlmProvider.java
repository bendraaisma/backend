package tech.draaisma.ai;

import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class SpringAiLlmProvider implements LlmProvider {
  private final ChatClient chatClient;

  @Override
  public AiTopicClassification classify(List<AiChatMessage> history) {
    return Utils.invoke(() -> chatClient.prompt()
        .system(ConstantsUtil.CLASSIFICATION_PROMPT)
        .messages(Utils.toMessages(history))
        .call()
        .entity(AiTopicClassification.class));
  }

  @Override
  public String chat(List<AiChatMessage> history, ToolCallback productSearchTool) {
    return Utils.invoke(() -> chatClient.prompt()
        .system(ConstantsUtil.PRODUCT_ASSISTANT_PROMPT)
        .messages(Utils.toMessages(history))
        .tools(productSearchTool)
        .call()
        .content());
  }

  @Override
  public boolean probe() {
    ChatResponse response = Utils.invoke(() -> chatClient.prompt()
        .options(OpenAiChatOptions.builder().maxTokens(1))
        .user(ConstantsUtil.PROBE_PROMPT)
        .call()
        .chatResponse());
    return response != null && response.getResult() != null
        && response.getResult().getOutput() != null;
  }
}
