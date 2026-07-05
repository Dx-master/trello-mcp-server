package dev.ayoub.mcp.trello;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Trello credentials and board configuration, injected from environment variables
 * (TRELLO_API_KEY, TRELLO_TOKEN, TRELLO_BOARD_ID, TRELLO_TODO_LIST).
 */
@ConfigurationProperties(prefix = "trello")
public record TrelloProperties(
        String apiKey,
        String token,
        String boardId,
        String todoListName) {
}
