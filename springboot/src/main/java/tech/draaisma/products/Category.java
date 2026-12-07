package tech.draaisma.products;

import static jakarta.persistence.GenerationType.IDENTITY;

import com.fasterxml.jackson.annotation.JsonValue;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Product category entity, serialized as its name in product responses. */
@Entity
@Table(schema = "springboot", name = "categories")
@Getter
@NoArgsConstructor
public class Category {
  @Id
  @GeneratedValue(strategy = IDENTITY)
  private Long id;
  @Column(nullable = false, unique = true, length = 100)
  @JsonValue
  private String name;
}
