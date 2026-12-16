package tech.draaisma.products.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AiConcurrentChatIntegrationTest {
  private static final int CHAT_COUNT = 4;
  private static final int STATUS_COUNT = 4;
  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
  private static final CountDownLatch PROBE_STARTED = new CountDownLatch(1);
  private static final CountDownLatch RELEASE_PROBE = new CountDownLatch(1);
  private static final CountDownLatch CLASSIFICATIONS_STARTED = new CountDownLatch(CHAT_COUNT);
  private static final AtomicInteger PROBES = new AtomicInteger();
  private static final AtomicInteger CLASSIFICATIONS = new AtomicInteger();
  private static final AtomicInteger SEARCHES = new AtomicInteger();
  private static final AtomicInteger RESPONSES = new AtomicInteger();
  private static HttpServer server;
  private static ExecutorService providerExecutor;

  @DynamicPropertySource
  static void providerProperties(DynamicPropertyRegistry properties) throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    providerExecutor = Executors.newFixedThreadPool(CHAT_COUNT + 2);
    server.setExecutor(providerExecutor);
    server.createContext("/openai/v1/chat/completions", AiConcurrentChatIntegrationTest::respondToProviderRequest);
    server.start();
    properties.add("app.ai.api-key", () -> "test-key");
    properties.add("spring.ai.openai.api-key", () -> "test-key");
    properties.add("spring.ai.openai.base-url", () -> "http://127.0.0.1:" + server.getAddress().getPort() + "/openai/v1");
  }

  @AfterAll
  static void stopServer() {
    RELEASE_PROBE.countDown();
    if (server != null) {
      server.stop(0);
    }
    if (providerExecutor != null) {
      providerExecutor.shutdownNow();
    }
  }

  @Autowired
  private MockMvc mockMvc;

  @Test
  void simultaneousChatsAndStatusChecksShareProbeAndKeepResultsIsolated() throws Exception {
    var executor = Executors.newFixedThreadPool(CHAT_COUNT + STATUS_COUNT + 1);
    var ready = new CountDownLatch(CHAT_COUNT + STATUS_COUNT);
    var start = new CountDownLatch(1);
    try {
      var initialStatus = executor.submit(() -> mockMvc.perform(get("/api/ai/status"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.status").value("ONLINE")));
      assertTrue(PROBE_STARTED.await(10, TimeUnit.SECONDS));

      var tasks = new ArrayList<Future<?>>();
      for (int i = 0; i < CHAT_COUNT; i++) {
        int expectedId = i % 2 + 1;
        String query = expectedId == 1 ? "first" : "second";
        tasks.add(executor.submit(() -> {
          ready.countDown();
          assertTrue(start.await(10, TimeUnit.SECONDS));
          mockMvc.perform(post("/api/ai/chat")
              .contentType(MediaType.APPLICATION_JSON)
              .content("{\"messages\":[{\"role\":\"user\",\"content\":\"Find the " + query + " product\"}]}"))
              .andExpect(status().isOk())
              .andExpect(jsonPath("$.message.content").value("Found a product."))
              .andExpect(jsonPath("$.products.length()").value(1))
              .andExpect(jsonPath("$.products[0].id").value(expectedId));
          return null;
        }));
      }
      for (int i = 0; i < STATUS_COUNT; i++) {
        tasks.add(executor.submit(() -> {
          ready.countDown();
          assertTrue(start.await(10, TimeUnit.SECONDS));
          mockMvc.perform(get("/api/ai/status"))
              .andExpect(status().isOk())
              .andExpect(jsonPath("$.status").value("ONLINE"));
          return null;
        }));
      }
      assertTrue(ready.await(10, TimeUnit.SECONDS));
      start.countDown();
      RELEASE_PROBE.countDown();

      initialStatus.get(20, TimeUnit.SECONDS);
      for (var task : tasks) {
        task.get(20, TimeUnit.SECONDS);
      }
      assertEquals(1, PROBES.get());
      assertEquals(CHAT_COUNT, CLASSIFICATIONS.get());
      assertEquals(CHAT_COUNT, SEARCHES.get());
      assertEquals(CHAT_COUNT, RESPONSES.get());
    } finally {
      start.countDown();
      RELEASE_PROBE.countDown();
      executor.shutdownNow();
    }
  }

  private static void respondToProviderRequest(HttpExchange exchange) throws IOException {
    try (exchange) {
      JsonNode request = OBJECT_MAPPER.readTree(exchange.getRequestBody());
      String system = messageContent(request, "system");
      String user = messageContent(request, "user");
      String response;
      if (ConstantsUtil.PROBE_PROMPT.equals(user)) {
        PROBES.incrementAndGet();
        PROBE_STARTED.countDown();
        if (!await(RELEASE_PROBE)) {
          send(exchange, 503, "{\"error\":\"Probe timed out\"}");
          return;
        }
        response = completion("OK");
      } else if (system.contains("Classify the latest message")) {
        CLASSIFICATIONS.incrementAndGet();
        CLASSIFICATIONS_STARTED.countDown();
        if (!await(CLASSIFICATIONS_STARTED)) {
          send(exchange, 503, "{\"error\":\"Concurrent classifications timed out\"}");
          return;
        }
        response = completion("{\\\"category\\\":\\\"PRODUCT\\\"}");
      } else if (hasMessage(request, "tool")) {
        RESPONSES.incrementAndGet();
        response = completion("Found a product.");
      } else {
        SEARCHES.incrementAndGet();
        String query = user.contains("first") ? "HSQL test product" : "Second HSQL product";
        response = """
            {"id":"test","object":"chat.completion","created":1,"model":"test-model",
             "choices":[{"index":0,"finish_reason":"tool_calls","message":{
               "role":"assistant","content":null,"tool_calls":[{"id":"call-1","type":"function",
                 "function":{"name":"searchProducts","arguments":"{\\"query\\":\\"%s\\"}"}}]}}]}
            """.formatted(query);
      }
      send(exchange, 200, response);
    }
  }

  private static String completion(String content) {
    return """
        {"id":"test","object":"chat.completion","created":1,"model":"test-model",
         "choices":[{"index":0,"finish_reason":"stop",
           "message":{"role":"assistant","content":"%s"}}]}
        """.formatted(content);
  }

  private static String messageContent(JsonNode request, String role) {
    for (JsonNode message : request.path("messages")) {
      if (role.equals(message.path("role").asString())) {
        return message.path("content").asString();
      }
    }
    return "";
  }

  private static boolean hasMessage(JsonNode request, String role) {
    for (JsonNode message : request.path("messages")) {
      if (role.equals(message.path("role").asString())) {
        return true;
      }
    }
    return false;
  }

  private static boolean await(CountDownLatch latch) {
    try {
      return latch.await(10, TimeUnit.SECONDS);
    } catch (InterruptedException _) {
      Thread.currentThread().interrupt();
      return false;
    }
  }

  private static void send(HttpExchange exchange, int statusCode, String body) throws IOException {
    byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
    exchange.getResponseHeaders().set("Content-Type", "application/json");
    exchange.sendResponseHeaders(statusCode, bytes.length);
    exchange.getResponseBody().write(bytes);
  }
}
