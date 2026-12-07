package tech.draaisma.products;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(schema = "quarkus", name = "products")
@JsonPropertyOrder({ "id", "title", "price", "description", "category", "image", "rating" })
public class Product {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @Column(nullable = false)
  public String title;

  @Column(nullable = false, precision = 12, scale = 2)
  public BigDecimal price;

  @Column(columnDefinition = "TEXT")
  public String description;

  @ManyToOne(fetch = FetchType.EAGER)
  @JoinColumn(name = "category_id", nullable = false)
  public Category category;

  @Column(name = "image")
  public String image;

  @Column(name = "rating_rate", precision = 3, scale = 2)
  @JsonIgnore
  public BigDecimal ratingRate;

  @Column(name = "rating_count", nullable = false)
  @JsonIgnore
  public Integer ratingCount;

  @JsonProperty("rating")
  public Rating getRating() {
    return new Rating(ratingRate, ratingCount);
  }

  public record Rating(BigDecimal rate, Integer count) {
  }
}
