package tech.draaisma.products.ai;

import java.math.BigDecimal;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

public record AiChatResult(Message message, List<Product> products) {
  public record Message(String role, String content) {
  }

  @Schema(name = "AiCatalogProduct")
  public record Product(
      Long id,
      String title,
      BigDecimal price,
      String description,
      String category,
      String image) {
  }
}
