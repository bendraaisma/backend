package tech.draaisma;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import tech.draaisma.products.ai.AiChatResponse;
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
		List<AiChatResponse.Product> products = productSearchTool.search(
				objectMapper.readValue("{\"query\":\"HSQL\",\"maxPrice\":20,\"sortBy\":\"price_asc\"}",
						ProductSearchCriteria.class).normalized());

		assertEquals(
				List.of("HSQL test product"),
				products.stream().map(AiChatResponse.Product::title).toList());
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
				.map(AiChatResponse.Product::id)
				.toList();
	}
}
