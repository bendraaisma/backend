package tech.draaisma.products;

import static jakarta.persistence.GenerationType.IDENTITY;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(schema = "springboot", name = "products")
@Schema(requiredProperties = { "id", "title", "price", "description", "category", "image", "rating" },
    additionalProperties = Schema.AdditionalPropertiesValue.FALSE)
@JsonPropertyOrder({ "id", "title", "price", "description", "category", "image", "rating" })
@Getter
@NoArgsConstructor
public class Product {
  @Id
  @GeneratedValue(strategy = IDENTITY)
  @JsonProperty
  private Long id;
  @Column(nullable = false)
  @JsonProperty
  private String title;
  @Column(nullable = false, precision = 12, scale = 2)
  @JsonProperty
  private BigDecimal price;
  @Column(columnDefinition = "TEXT")
  @JsonProperty
  @Schema(nullable = true)
  private String description;
  @ManyToOne()
  @JoinColumn(name = "category_id")
  @JsonProperty
  @Schema(implementation = String.class)
  private Category category;
  @Column(name = "image")
  @JsonProperty
  @Schema(nullable = true)
  private String image;
  @Column(name = "rating_rate", precision = 3, scale = 2)
  @JsonIgnore
  private BigDecimal ratingRate;
  @Column(name = "rating_count", nullable = false)
  @JsonIgnore
  private Integer ratingCount;

  @JsonProperty("rating")
  public Rating getRating() {
    return new Rating(ratingRate, ratingCount);
  }

  @Schema(requiredProperties = { "rate", "count" }, additionalProperties = Schema.AdditionalPropertiesValue.FALSE)
  public record Rating(@Schema(nullable = true) BigDecimal rate, Integer count) {
  }
}
