package tech.draaisma.products.ai;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

public record AiChatRequest(@NotEmpty @Size(max = 30) List<@Valid AiChatMessage> messages) {
}
