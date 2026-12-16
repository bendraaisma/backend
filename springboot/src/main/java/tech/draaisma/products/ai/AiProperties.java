package tech.draaisma.products.ai;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.ai")
public class AiProperties {
  private boolean enabled = true;
  private String apiKey = "";
  private int maximumConversationContext = 20;
  private Duration statusRefreshInterval = Duration.ofMinutes(5);
  private Duration rateLimitCooldown = Duration.ofSeconds(60);
  private int maximumToolIterations = 3;
}
