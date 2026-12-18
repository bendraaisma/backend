package tech.draaisma.products.ai;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tech.draaisma.products.Product;
import tech.draaisma.products.ProductRepository;

@Component
@RequiredArgsConstructor
@Slf4j
public class ProductSearchTool {
  private final ProductRepository productRepository;

  public List<AiChatResponse.Product> search(@NonNull ProductSearchCriteria criteria) {
    log.info("Searching catalog (query={}, category={}, minPrice={}, maxPrice={}, limit={}).",
        criteria.query() != null, criteria.category() != null, criteria.minPrice() != null,
        criteria.maxPrice() != null, criteria.limit());
    var products = productRepository.searchCatalog(
        criteria.escapedQuery(),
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
    public enum Reason {
      MISSING_ARGUMENTS,
      QUERY_TOO_LONG,
      CATEGORY_TOO_LONG,
      SORT_TOO_LONG,
      NEGATIVE_PRICE,
      INVALID_PRICE_RANGE,
      INVALID_LIMIT,
      INVALID_SORT
    }

    private final Reason reason;

    public InvalidToolArgumentsException(Reason reason) {
      this.reason = reason;
    }

    public Reason reason() {
      return reason;
    }
  }
}
