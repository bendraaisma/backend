package tech.draaisma.ai;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Set;

import org.springframework.data.domain.Sort;

import tools.jackson.databind.JsonNode;

import tech.draaisma.ai.ProductSearchTool.InvalidToolArgumentsException;

record ProductSearchCriteria(
    String query,
    String category,
    BigDecimal minPrice,
    BigDecimal maxPrice,
    int limit,
    Sort sort) {

  private static final Set<String> ALLOWED_FIELDS =
      Set.of(ConstantsUtil.QUERY_FIELD, ConstantsUtil.CATEGORY_FIELD, ConstantsUtil.MIN_PRICE_FIELD,
          ConstantsUtil.MAX_PRICE_FIELD, ConstantsUtil.SORT_BY_FIELD, ConstantsUtil.LIMIT_FIELD);

  static ProductSearchCriteria parse(JsonNode arguments) {
    if (!arguments.isObject()) {
      throw new InvalidToolArgumentsException();
    }
    arguments.propertyNames().forEach(name -> {
      if (!ALLOWED_FIELDS.contains(name)) {
        throw new InvalidToolArgumentsException();
      }
    });
    String query = optionalString(arguments, ConstantsUtil.QUERY_FIELD, 300);
    String category = optionalString(arguments, ConstantsUtil.CATEGORY_FIELD, 100);
    BigDecimal minPrice = optionalPrice(arguments, ConstantsUtil.MIN_PRICE_FIELD);
    BigDecimal maxPrice = optionalPrice(arguments, ConstantsUtil.MAX_PRICE_FIELD);
    if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
      throw new InvalidToolArgumentsException();
    }
    int limit = optionalLimit(arguments);
    Sort sort = sort(arguments);
    return new ProductSearchCriteria(escapeLike(query), category, minPrice, maxPrice, limit, sort);
  }

  private static String optionalString(JsonNode arguments, String name, int maximumLength) {
    JsonNode value = arguments.get(name);
    if (value == null || value.isNull()) {
      return null;
    }
    if (!value.isString() || value.asString().length() > maximumLength) {
      throw new InvalidToolArgumentsException();
    }
    String text = value.asString().trim();
    return text.isEmpty() ? null : text;
  }

  private static BigDecimal optionalPrice(JsonNode arguments, String name) {
    JsonNode value = arguments.get(name);
    if (value == null || value.isNull()) {
      return null;
    }
    if (!value.isNumber() || value.decimalValue().signum() < 0) {
      throw new InvalidToolArgumentsException();
    }
    return value.decimalValue();
  }

  private static int optionalLimit(JsonNode arguments) {
    JsonNode value = arguments.get(ConstantsUtil.LIMIT_FIELD);
    if (value == null || value.isNull()) {
      return 5;
    }
    if (!value.canConvertToInt() || value.asInt() < 1 || value.asInt() > 10) {
      throw new InvalidToolArgumentsException();
    }
    return value.asInt();
  }

  private static Sort sort(JsonNode arguments) {
    String value = optionalString(arguments, ConstantsUtil.SORT_BY_FIELD, 20);
    if (value == null) {
      return Sort.by("id").ascending();
    }
    return switch (value.toLowerCase(Locale.ROOT)) {
      case "price_asc" -> Sort.by("price").ascending().and(Sort.by("id").ascending());
      case "price_desc" -> Sort.by("price").descending().and(Sort.by("id").ascending());
      case "title_asc" -> Sort.by("title").ascending().and(Sort.by("id").ascending());
      case "title_desc" -> Sort.by("title").descending().and(Sort.by("id").ascending());
      default -> throw new InvalidToolArgumentsException();
    };
  }

  private static String escapeLike(String query) {
    return query == null ? null : query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
