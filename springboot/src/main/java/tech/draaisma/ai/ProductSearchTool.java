package tech.draaisma.ai;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import tools.jackson.databind.JsonNode;

import tech.draaisma.products.Product;
import tech.draaisma.products.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class ProductSearchTool {
  private final ProductRepository productRepository;

  public List<AiChatResponse.Product> search(JsonNode arguments) {
    ProductSearchCriteria criteria = ProductSearchCriteria.parse(arguments);
    log.info("Searching catalog (query={}, category={}, minPrice={}, maxPrice={}, limit={}).",
        criteria.query() != null, criteria.category() != null, criteria.minPrice() != null,
        criteria.maxPrice() != null, criteria.limit());
    List<AiChatResponse.Product> products = productRepository.searchCatalog(
            criteria.query(),
            criteria.category(),
            criteria.minPrice(),
            criteria.maxPrice(),
            PageRequest.of(0, criteria.limit(), criteria.sort()))
        .stream()
        .map(this::response)
        .toList();
    log.info("Catalog search returned {} products.", products.size());
    return products;
  }

  private AiChatResponse.Product response(Product product) {
    return new AiChatResponse.Product(
        product.getId(),
        product.getTitle(),
        product.getPrice(),
        product.getDescription(),
        product.getCategory().getName(),
        product.getImage());
  }

  public static class InvalidToolArgumentsException extends RuntimeException {
  }
}
