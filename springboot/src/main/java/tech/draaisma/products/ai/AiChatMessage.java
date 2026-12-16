package tech.draaisma.products.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiChatMessage(
    @NotBlank @Size(max = 10) String role,
    @NotBlank @Size(max = 2000) String content) {
}
