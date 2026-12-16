package tech.draaisma.ai;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.springframework.ai.model.tool.ToolCallLimitExceededException;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiAssistantService {
  private final AiProperties properties;
  private final LlmProvider llmProvider;
  private final AiAvailabilityService availabilityService;
  private final ProductSearchTool productSearchTool;
  private final ObjectMapper objectMapper;

  public AiChatResponse chat(AiChatRequest request) {
    List<AiChatMessage> history = ConversationValidator.validateAndLimit(
        request, properties.getMaximumConversationContext());
    log.info("AI chat started with {} context messages.", history.size());
    if (!availabilityService.getStatus().available()) {
      log.info("AI chat rejected because the assistant is unavailable.");
      throw new AiUnavailableException();
    }

    AiTopicClassification classification;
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

    LinkedHashMap<Long, AiChatResponse.Product> products = new LinkedHashMap<>();
    ToolCallback searchProducts = searchProductsCallback(products);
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
    return FunctionToolCallback.<ProductSearchArguments, Object>builder(
        ConstantsUtil.SEARCH_PRODUCTS_NAME,
        (arguments, context) -> searchProducts(arguments, products))
        .description(ConstantsUtil.SEARCH_PRODUCTS_DESCRIPTION)
        .inputType(ProductSearchArguments.class)
        .inputSchema(ConstantsUtil.SEARCH_PRODUCTS_SCHEMA)
        .build();
  }

  private Object searchProducts(
      ProductSearchArguments arguments,
      LinkedHashMap<Long, AiChatResponse.Product> products) {
    try {
      JsonNode parsedArguments = objectMapper.valueToTree(arguments);
      List<AiChatResponse.Product> results = productSearchTool.search(parsedArguments);
      results.forEach(product -> products.putIfAbsent(product.id(), product));
      return results;
    } catch (ProductSearchTool.InvalidToolArgumentsException | JacksonException exception) {
      log.warn("AI product search received invalid criteria.");
      return Map.of("error", "Invalid product search criteria");
    } catch (DataAccessException exception) {
      Throwable cause = exception.getMostSpecificCause();
      String sqlState = cause instanceof SQLException sqlException ? sqlException.getSQLState() : null;
      log.warn("Product search tool could not access the catalog ({}, SQL state {}).",
          exception.getClass().getSimpleName(), sqlState);
      return Map.of("error", "The product catalog could not be searched");
    }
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

  public record ProductSearchArguments(
      String query,
      String category,
      java.math.BigDecimal minPrice,
      java.math.BigDecimal maxPrice,
      String sortBy,
      Integer limit) {
  }
}
