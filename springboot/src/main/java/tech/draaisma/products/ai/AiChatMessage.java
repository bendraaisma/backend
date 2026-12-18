package tech.draaisma.products.ai;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiChatMessage(
    @Schema(allowableValues = { "user", "assistant" }, example = "user")
    @NotBlank @Size(max = 10) String role,
    @Schema(example = "Find a backpack")
    @NotBlank @Size(max = 2000) String content) {
}
