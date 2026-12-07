package tech.draaisma.products;

import static jakarta.persistence.GenerationType.IDENTITY;

import java.math.BigDecimal;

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

/** Product entity mapped to the catalogue table and serialized by the REST API. */
@Entity
@Table(schema = "springboot", name = "products")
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
  private String description;
  @ManyToOne()
  @JoinColumn(name = "category_id")
  @JsonProperty
  private Category category;
  @Column(name = "image")
  @JsonProperty
  private String image;
  @Column(name = "rating_rate", precision = 3, scale = 2)
  @JsonIgnore
  private BigDecimal ratingRate;
  @Column(name = "rating_count", nullable = false)
  @JsonIgnore
  private Integer ratingCount;

  /** Combines the persisted rating columns into the nested API rating object. */
  @JsonProperty("rating")
  public Rating getRating() {
    return new Rating(ratingRate, ratingCount);
  }

  /**
   * Product rating returned by the API.
   *
   * @param rate average rating value
   * @param count number of ratings
   */
  public record Rating(BigDecimal rate, Integer count) {
  }
}
