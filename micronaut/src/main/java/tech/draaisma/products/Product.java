package tech.draaisma.products;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import io.micronaut.serde.annotation.Serdeable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(schema = "micronaut", name = "products")
@Schema(type = "object", requiredProperties = { "id", "title", "price", "description", "category", "image", "rating" },
    additionalProperties = Schema.AdditionalPropertiesValue.FALSE)
@Serdeable
@JsonPropertyOrder({ "id", "title", "price", "description", "category", "image", "rating" })
@Getter
@NoArgsConstructor
public class Product {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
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
  @Schema(types = { "string", "null" })
  private String description;

  @ManyToOne(fetch = FetchType.EAGER)
  @JoinColumn(name = "category_id", nullable = false)
  @JsonProperty
  @Schema(implementation = String.class)
  private Category category;

  @Column(name = "image")
  @JsonProperty
  @Schema(types = { "string", "null" })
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

  @Serdeable
  @Schema(name = "Rating", type = "object", requiredProperties = { "rate", "count" }, additionalProperties = Schema.AdditionalPropertiesValue.FALSE)
  public record Rating(@Schema(types = { "number", "null" }) BigDecimal rate, Integer count) {
  }
}
