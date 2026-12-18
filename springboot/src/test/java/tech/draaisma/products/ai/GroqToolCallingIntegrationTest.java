package tech.draaisma.products.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.execution.ToolExecutionException;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.sun.net.httpserver.HttpServer;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@ActiveProfiles("test")
class GroqToolCallingIntegrationTest {
  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
  private static final List<JsonNode> REQUESTS = new CopyOnWriteArrayList<>();
  private static volatile Scenario scenario = Scenario.DEFAULT;
  private static HttpServer server;

  @DynamicPropertySource
  static void providerProperties(DynamicPropertyRegistry properties) throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/openai/v1/chat/completions", exchange -> {
      REQUESTS.add(OBJECT_MAPPER.readTree(exchange.getRequestBody()));
      String body = scenario != Scenario.DEFAULT
          ? retryResponse(REQUESTS.size())
          : REQUESTS.size() == 1
          ? """
              {"id":"test","object":"chat.completion","created":1,"model":"test-model",
               "choices":[{"index":0,"finish_reason":"tool_calls","message":{
                 "role":"assistant","content":null,"reasoning_content":"internal reasoning",
                 "tool_calls":[{"id":"call-1","type":"function",
                   "function":{"name":"searchProducts","arguments":"{}"}}]}}]}
              """
          : """
              {"id":"test","object":"chat.completion","created":1,"model":"test-model",
               "choices":[{"index":0,"finish_reason":"stop",
                 "message":{"role":"assistant","content":"Found a product."}}]}
              """;
      byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
      exchange.getResponseHeaders().set("Content-Type", "application/json");
      exchange.sendResponseHeaders(200, bytes.length);
      try (var response = exchange.getResponseBody()) {
        response.write(bytes);
      }
    });
    server.start();
    properties.add("spring.ai.openai.base-url", () -> "http://127.0.0.1:" + server.getAddress().getPort() + "/openai/v1");
    properties.add("spring.ai.openai.api-key", () -> "test-key");
  }

  @AfterAll
  static void stopServer() {
    if (server != null) {
      server.stop(0);
    }
  }

  @Autowired
  private SpringAiLlmProvider provider;

  @BeforeEach
  void clearRequests() {
    REQUESTS.clear();
    scenario = Scenario.DEFAULT;
  }

  private static String retryResponse(int requestNumber) {
    if (requestNumber == 1) {
      return """
          {"id":"test","object":"chat.completion","created":1,"model":"test-model",
           "choices":[{"index":0,"finish_reason":"stop",
             "message":{"role":"assistant","content":"{\\"category\\":\\"PRODUCT\\"}"}}]}
          """;
    }
    if (requestNumber == 2 || requestNumber == 3 || scenario == Scenario.REPEAT_INVALID_LIMIT) {
      String arguments = requestNumber == 2 || scenario == Scenario.REPEAT_INVALID_LIMIT
          ? "{\"maxPrice\":30,\"limit\":100}"
          : "{\"maxPrice\":30,\"limit\":10}";
      return """
          {"id":"test","object":"chat.completion","created":1,"model":"test-model",
           "choices":[{"index":0,"finish_reason":"tool_calls","message":{
             "role":"assistant","content":null,
             "tool_calls":[{"id":"call-%d","type":"function",
               "function":{"name":"searchProducts","arguments":%s}}]}}]}
          """.formatted(requestNumber, OBJECT_MAPPER.writeValueAsString(arguments));
    }
    return """
        {"id":"test","object":"chat.completion","created":1,"model":"test-model",
         "choices":[{"index":0,"finish_reason":"stop",
           "message":{"role":"assistant","content":"Found a product."}}]}
        """;
  }

  @Test
  void toolFailureStopsTheChatInsteadOfReturningAnErrorToTheModel() {
    ToolCallback tool = FunctionToolCallback.<SearchArguments, String>builder(
        "searchProducts", arguments -> {
          throw new IllegalStateException("Tool failed");
        })
        .inputType(SearchArguments.class)
        .build();

    assertThrows(ToolExecutionException.class,
        () -> provider.chat(List.of(new AiChatMessage("user", "Find a product")), tool));
    assertEquals(1, REQUESTS.size());
  }

  @Test
  void toolResultIsSentBackWithoutReplayingReasoning() {
    ToolCallback tool = FunctionToolCallback.<SearchArguments, String>builder(
        "searchProducts", arguments -> "catalog result")
        .inputType(SearchArguments.class)
        .build();

    String response = provider.chat(List.of(new AiChatMessage("user", "Find a product")), tool);

    assertEquals("Found a product.", response);
    assertEquals(2, REQUESTS.size());
    boolean foundToolCall = false;
    boolean foundToolResult = false;
    for (JsonNode message : REQUESTS.get(1).path("messages")) {
      if (message.has("tool_calls")) {
        foundToolCall = true;
        assertFalse(message.has("reasoning_content"));
      }
      if ("tool".equals(message.path("role").asString())) {
        foundToolResult = true;
      }
    }
    assertTrue(foundToolCall);
    assertTrue(foundToolResult);
  }

  @Test
  void modelCanCorrectAnInvalidLimitAndSearchWithTheOriginalPrice() {
    scenario = Scenario.RETRY_INVALID_LIMIT;
    AiAvailabilityService availability = mock(AiAvailabilityService.class);
    when(availability.getStatus()).thenReturn(
        new AiAvailabilityService.AvailabilityResponse(true, AiAvailabilityService.Status.ONLINE, null));
    ProductSearchTool search = mock(ProductSearchTool.class);
    var product = new AiChatResponse.Product(
        1L, "Product", new BigDecimal("25"), "Description", "category", "image.png");
    when(search.search(any())).thenReturn(List.of(product));
    var assistant = new AiAssistantService(new AiProperties(), provider, availability, search);

    AiChatResponse response = assistant.chat(
        new AiChatRequest(List.of(new AiChatMessage("user", "Find products under 30 dollars"))));

    assertEquals("Found a product.", response.message().content());
    assertEquals(List.of(product), response.products());
    assertEquals(4, REQUESTS.size());
    assertTrue(REQUESTS.get(2).path("messages").toString().contains("No search was performed"));
    verify(search).search(new ProductSearchCriteria(null, null, null, new BigDecimal("30"), null, 10));
  }

  @Test
  void repeatedInvalidLimitsStopAtTheToolCallLimit() {
    scenario = Scenario.REPEAT_INVALID_LIMIT;
    AiAvailabilityService availability = mock(AiAvailabilityService.class);
    when(availability.getStatus()).thenReturn(
        new AiAvailabilityService.AvailabilityResponse(true, AiAvailabilityService.Status.ONLINE, null));
    ProductSearchTool search = mock(ProductSearchTool.class);
    var assistant = new AiAssistantService(new AiProperties(), provider, availability, search);

    AiChatResponse response = assistant.chat(
        new AiChatRequest(List.of(new AiChatMessage("user", "Find products under 30 dollars"))));

    assertEquals(ConstantsUtil.TOOL_LIMIT_RESPONSE, response.message().content());
    assertEquals(List.of(), response.products());
    assertEquals(5, REQUESTS.size());
    verifyNoInteractions(search);
  }

  private enum Scenario {
    DEFAULT,
    RETRY_INVALID_LIMIT,
    REPEAT_INVALID_LIMIT
  }

  public record SearchArguments() {
  }
}
