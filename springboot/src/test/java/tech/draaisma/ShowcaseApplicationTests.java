package tech.draaisma;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import tech.draaisma.products.ai.AiChatResult;
import tech.draaisma.products.ai.ProductSearchCriteria;
import tech.draaisma.products.ai.ProductSearchTool;
import tools.jackson.databind.ObjectMapper;

@ActiveProfiles("test")
@AutoConfigureMockMvc
@SpringBootTest
class ShowcaseApplicationTests {
	@Autowired
	private MockMvc mockMvc;
	@Autowired
	private ProductSearchTool productSearchTool;
	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void servesOpenApiAndSwaggerUi() throws Exception {
		mockMvc.perform(get("/"))
				.andExpect(status().isFound())
				.andExpect(redirectedUrl("/swagger-ui/index.html"));
		var result = mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.info.title").value("Showcase Product Catalogue API"))
				.andExpect(jsonPath("$.paths['/api/products'].get.operationId").value("listProducts"))
				.andExpect(jsonPath("$.paths['/api/products'].get.tags[0]").value("Products"))
				.andExpect(jsonPath("$.paths['/api/ai/status'].get.tags[0]").value("Ai Assistants"))
				.andExpect(jsonPath("$.paths['/api/ai/chat'].post.tags[0]").value("Ai Assistants"))
				.andExpect(jsonPath("$.paths['/api/ai/chat'].post.responses['503']").exists())
				.andExpect(jsonPath("$.components.schemas.AiConversation").exists())
				.andExpect(jsonPath("$.components.schemas.AiChatResult").exists())
				.andExpect(jsonPath("$.components.schemas.Availability").exists())
				.andExpect(jsonPath("$.components.schemas.AiError").exists())
				.andExpect(jsonPath("$.components.schemas.AiChatRequest").doesNotExist())
				.andExpect(jsonPath("$.components.schemas.AiChatResponse").doesNotExist())
				.andExpect(jsonPath("$.components.schemas.AvailabilityResponse").doesNotExist())
				.andExpect(jsonPath("$.components.schemas.ErrorResponse").doesNotExist())
				.andReturn();
		Files.writeString(Path.of("build/openapi.generated.json"), result.getResponse().getContentAsString());
		mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
	}

	@Test
	void getProductsReturnsProductsSeededByFlyway() throws Exception {
		mockMvc.perform(get("/api/products"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[0].id").value(1))
				.andExpect(jsonPath("$[0].title").value("HSQL test product"))
				.andExpect(jsonPath("$[0].category").value("test category"))
				.andExpect(jsonPath("$[0].rating.rate").value(4.5))
				.andExpect(jsonPath("$[0].rating.count").value(7));
	}

	@Test
	void aiStatusIsUnavailableWithoutAProviderKey() throws Exception {
		mockMvc.perform(get("/api/ai/status"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.available").value(false))
				.andExpect(jsonPath("$.status").value("PROVIDER_UNAVAILABLE"));
	}

	@Test
	void chatRejectsEmptyConversation() throws Exception {
		mockMvc.perform(post("/api/ai/chat")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"messages\":[]}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void productSearchAppliesPriceCriteriaInTheDatabase() throws Exception {
		List<AiChatResult.Product> products = productSearchTool.search(
				objectMapper.readValue("{\"query\":\"HSQL\",\"maxPrice\":20,\"sortBy\":\"price_asc\"}",
						ProductSearchCriteria.class).normalized());

		assertEquals(
				List.of("HSQL test product"),
				products.stream().map(AiChatResult.Product::title).toList());
	}

	@Test
	void productSearchHandlesMissingAndCombinedOptionalFilters() {
		assertEquals(List.of(1L, 2L), searchIds("{}"));
		assertEquals(List.of(1L), searchIds("{\"maxPrice\":20}"));
		assertEquals(List.of(2L), searchIds("{\"minPrice\":20}"));
		assertEquals(List.of(1L), searchIds("{\"query\":\"hsql test product\"}"));
		assertEquals(List.of(1L), searchIds("{\"query\":\"seeded\",\"category\":\"TEST CATEGORY\"}"));
		assertEquals(List.of(2L), searchIds("{\"category\":\"another test category\",\"sortBy\":\"price_desc\"}"));
		assertEquals(List.of(), searchIds("{\"query\":\"%\"}"));
		assertEquals(List.of(), searchIds("{\"query\":\"_\"}"));
		assertEquals(List.of(), searchIds("{\"category\":\"missing\"}"));
	}

	private List<Long> searchIds(String arguments) {
		return productSearchTool.search(objectMapper.readValue(arguments, ProductSearchCriteria.class).normalized()).stream()
				.map(AiChatResult.Product::id)
				.toList();
	}
}
