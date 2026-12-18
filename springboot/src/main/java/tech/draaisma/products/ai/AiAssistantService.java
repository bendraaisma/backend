package tech.draaisma.products.ai;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Supplier;

import org.springframework.ai.model.tool.ToolCallLimitExceededException;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.JacksonException;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiAssistantService {
  private final AiProperties properties;
  private final LlmProvider llmProvider;
  private final AiAvailabilityService availabilityService;
  private final ProductSearchTool productSearchTool;

  public AiChatResponse chat(AiChatRequest request) {
    List<AiChatMessage> history = ConversationValidator.validateAndLimit(
        request, properties.getMaximumConversationContext());
    log.info("AI chat started with {} context messages.", history.size());
    if (!availabilityService.getStatus().available()) {
      log.info("AI chat rejected because the assistant is unavailable.");
      throw new AiUnavailableException();
    }

    AiTopicClassification classification;
    log.info("Classifying AI chat request.");
    try {
      classification = callProvider(() -> llmProvider.classify(history));
    } catch (JacksonException exception) {
      log.warn("AI topic classification returned invalid structured output ({}).",
          exception.getClass().getSimpleName());
      availabilityService.recordInvalidResponse();
      throw new AiUnavailableException();
    }
    String topic = classification == null ? null : classification.category();
    if ("OUT_OF_SCOPE".equals(topic)) {
      log.info("AI chat classified as out of scope.");
      return response(ConstantsUtil.REFUSAL, List.of());
    }
    if ("UNCLEAR".equals(topic)) {
      log.info("AI chat classified as unclear; requesting clarification.");
      return response(ConstantsUtil.CLARIFICATION, List.of());
    }
    if (!"PRODUCT".equals(topic)) {
      log.warn("AI topic classification returned an unsupported category.");
      availabilityService.recordInvalidResponse();
      throw new AiUnavailableException();
    }
    log.info("AI chat classified as product discovery.");

    var products = new LinkedHashMap<Long, AiChatResponse.Product>();
    ToolCallback searchProducts = searchProductsCallback(products);
    log.info("Requesting an AI product response.");
    try {
      String content = callProvider(() -> llmProvider.chat(history, searchProducts));
      if (content == null || content.isBlank()) {
        log.warn("AI chat returned an empty response.");
        availabilityService.recordInvalidResponse();
        throw new AiUnavailableException();
      }
      log.info("AI chat completed with {} catalog products.", products.size());
      return response(content.trim(), List.copyOf(products.values()));
    } catch (ToolCallLimitExceededException exception) {
      log.warn("AI chat reached the product search tool call limit.");
      availabilityService.recordSuccess();
      return response(ConstantsUtil.TOOL_LIMIT_RESPONSE, List.copyOf(products.values()));
    }
  }

  private ToolCallback searchProductsCallback(
      LinkedHashMap<Long, AiChatResponse.Product> products) {
    return FunctionToolCallback.<ProductSearchCriteria, List<AiChatResponse.Product>>builder(
        ConstantsUtil.SEARCH_PRODUCTS_NAME,
        (arguments, context) -> {
          if (arguments == null) {
            throw new ProductSearchTool.InvalidToolArgumentsException(
                ProductSearchTool.InvalidToolArgumentsException.Reason.MISSING_ARGUMENTS);
          }
          return searchProducts(arguments.normalized(), products);
        })
        .description(ConstantsUtil.SEARCH_PRODUCTS_DESCRIPTION)
        .inputType(ProductSearchCriteria.class)
        .inputSchema(ConstantsUtil.SEARCH_PRODUCTS_SCHEMA)
        .build();
  }

  private List<AiChatResponse.Product> searchProducts(ProductSearchCriteria arguments,
      LinkedHashMap<Long, AiChatResponse.Product> products) {
    List<AiChatResponse.Product> results = productSearchTool.search(arguments);
    results.forEach(product -> products.putIfAbsent(product.id(), product));
    return results;
  }

  private <T> T callProvider(Supplier<T> request) {
    try {
      T response = request.get();
      availabilityService.recordSuccess();
      return response;
    } catch (LlmProviderException exception) {
      log.warn("AI chat provider request failed: {}.", exception.getFailure());
      availabilityService.recordFailure(exception);
      throw new AiUnavailableException();
    }
  }

  private AiChatResponse response(String content, List<AiChatResponse.Product> products) {
    return new AiChatResponse(new AiChatResponse.Message(ConstantsUtil.ASSISTANT_ROLE, content), products);
  }

}
