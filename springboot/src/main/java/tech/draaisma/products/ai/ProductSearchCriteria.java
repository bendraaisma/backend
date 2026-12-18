package tech.draaisma.products.ai;

import java.math.BigDecimal;
import java.util.Locale;

import org.springframework.data.domain.Sort;

import tech.draaisma.products.ai.ProductSearchTool.InvalidToolArgumentsException;
import tech.draaisma.products.ai.ProductSearchTool.InvalidToolArgumentsException.Reason;

public record ProductSearchCriteria(
    String query,
    String category,
    BigDecimal minPrice,
    BigDecimal maxPrice,
    String sortBy,
    Integer limit) {

  public ProductSearchCriteria normalized() {
    String normalizedQuery = optionalString(query, 300, Reason.QUERY_TOO_LONG);
    String normalizedCategory = optionalString(category, 100, Reason.CATEGORY_TOO_LONG);
    String normalizedSort = optionalString(sortBy, 20, Reason.SORT_TOO_LONG);
    if ((minPrice != null && minPrice.signum() < 0)
        || (maxPrice != null && maxPrice.signum() < 0)) {
      throw new InvalidToolArgumentsException(Reason.NEGATIVE_PRICE);
    }
    if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
      throw new InvalidToolArgumentsException(Reason.INVALID_PRICE_RANGE);
    }
    if (limit != null && (limit < 1 || limit > 10)) {
      throw new InvalidToolArgumentsException(Reason.INVALID_LIMIT);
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
      default -> throw new InvalidToolArgumentsException(Reason.INVALID_SORT);
    };
  }

  private static String optionalString(String value, int maximumLength, Reason reason) {
    if (value == null) {
      return null;
    }
    if (value.length() > maximumLength) {
      throw new InvalidToolArgumentsException(reason);
    }
    var text = value.trim();
    return text.isEmpty() ? null : text;
  }

  String escapedQuery() {
    return query == null ? null : query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
