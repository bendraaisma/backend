package tech.draaisma.products.ai;

import java.util.List;

import lombok.experimental.UtilityClass;

@UtilityClass
class ConversationValidator {
  List<AiChatMessage> validateAndLimit(AiConversation request, int maximumContext) {
    if (request == null || request.messages() == null || request.messages().isEmpty()) {
      throw new IllegalArgumentException("At least one message is required.");
    }
    int totalCharacters = 0;
    for (AiChatMessage message : request.messages()) {
      if (isInvalidMessage(message)) {
        throw new IllegalArgumentException("Invalid conversation message.");
      }
      totalCharacters += message.content().length();
    }
    if (totalCharacters > 12000 || !request.messages().getLast().role().equals(ConstantsUtil.USER_ROLE)) {
      throw new IllegalArgumentException("Invalid conversation context.");
    }
    int contextLimit = Math.max(1, maximumContext);
    int start = Math.max(0, request.messages().size() - contextLimit);
    return request.messages().subList(start, request.messages().size());
  }

  private boolean isInvalidMessage(AiChatMessage message) {
    return message == null
        || message.role() == null
        || (!message.role().equals(ConstantsUtil.USER_ROLE)
            && !message.role().equals(ConstantsUtil.ASSISTANT_ROLE))
        || message.content() == null
        || message.content().isBlank()
        || message.content().length() > 2000;
  }
}
