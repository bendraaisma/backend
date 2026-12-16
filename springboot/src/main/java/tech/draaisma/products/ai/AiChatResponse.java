package tech.draaisma.products.ai;

import java.math.BigDecimal;
import java.util.List;

public record AiChatResponse(Message message, List<Product> products) {
  public record Message(String role, String content) {
  }

  public record Product(
      Long id,
      String title,
      BigDecimal price,
      String description,
      String category,
      String image) {
  }
}
