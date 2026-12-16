package tech.draaisma.products.ai;

import java.math.BigDecimal;
import java.util.Locale;

import org.springframework.data.domain.Sort;

import tech.draaisma.products.ai.ProductSearchTool.InvalidToolArgumentsException;

public record ProductSearchCriteria(
    String query,
    String category,
    BigDecimal minPrice,
    BigDecimal maxPrice,
    String sortBy,
    Integer limit) {

  public ProductSearchCriteria normalized() {
    String normalizedQuery = optionalString(query, 300);
    String normalizedCategory = optionalString(category, 100);
    String normalizedSort = optionalString(sortBy, 20);
    if ((minPrice != null && minPrice.signum() < 0)
        || (maxPrice != null && maxPrice.signum() < 0)
        || (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0)
        || (limit != null && (limit < 1 || limit > 10))) {
      throw new InvalidToolArgumentsException();
    }
    return new ProductSearchCriteria(
        normalizedQuery, normalizedCategory, minPrice, maxPrice, normalizedSort,
        limit == null ? 5 : limit);
  }

  Sort sort() {
    if (sortBy == null) {
      return Sort.by("id").ascending();
    }
    return switch (sortBy.toLowerCase(Locale.ROOT)) {
      case "price_asc" -> Sort.by("price").ascending().and(Sort.by("id").ascending());
      case "price_desc" -> Sort.by("price").descending().and(Sort.by("id").ascending());
      case "title_asc" -> Sort.by("title").ascending().and(Sort.by("id").ascending());
      case "title_desc" -> Sort.by("title").descending().and(Sort.by("id").ascending());
      default -> throw new InvalidToolArgumentsException();
    };
  }

  private static String optionalString(String value, int maximumLength) {
    if (value == null) {
      return null;
    }
    if (value.length() > maximumLength) {
      throw new InvalidToolArgumentsException();
    }
    var text = value.trim();
    return text.isEmpty() ? null : text;
  }

  String escapedQuery() {
    return query == null ? null : query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
