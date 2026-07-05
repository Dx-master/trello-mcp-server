package dev.ayoub.mcp.trello;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * Exposes a Trello board as MCP tools. The agent uses these to discover work
 * (cards in the To Do list), track progress (move cards) and report back (comments).
 */
@Service
public class TrelloService {

    private final RestClient rest;
    private final TrelloProperties props;

    public TrelloService(RestClient.Builder builder, TrelloProperties props) {
        this.rest = builder.baseUrl("https://api.trello.com/1").build();
        this.props = props;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record TrelloList(String id, String name) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record CardDto(String id, String name, String desc, String url) {
    }

    public record Ticket(String id, String name, String description, String url) {
        static Ticket from(CardDto c) {
            return new Ticket(c.id(), c.name(), c.desc(), c.url());
        }
    }

    public record NextTicketResult(boolean workAvailable, Ticket ticket, String message) {
        static NextTicketResult of(Ticket ticket) {
            return new NextTicketResult(true, ticket, "Ticket found, ready to be implemented.");
        }

        static NextTicketResult empty(String todoListName) {
            return new NextTicketResult(false, null,
                    "No work to be done: the '" + todoListName + "' list is empty.");
        }
    }

    @Tool(description = """
            Get the next ticket to work on: the first card of the board's To Do list.
            Returns workAvailable=true with the ticket id, name, description and url,
            or workAvailable=false when there is no work.""")
    public NextTicketResult getNextTicket() {
        List<CardDto> cards = cardsOf(listByName(props.todoListName()).id());
        if (cards.isEmpty()) {
            return NextTicketResult.empty(props.todoListName());
        }
        return NextTicketResult.of(Ticket.from(cards.get(0)));
    }

    @Tool(description = "List all tickets (cards) in a given list of the board, e.g. 'To Do', 'In Progress' or 'Done'.")
    public List<Ticket> listTickets(
            @ToolParam(description = "Name of the Trello list, e.g. 'To Do'") String listName) {
        return cardsOf(listByName(listName).id()).stream().map(Ticket::from).toList();
    }

    @Tool(description = "Move a ticket (card) to another list of the board, e.g. to 'In Progress' when work starts or 'Done' when finished.")
    public String moveTicketToList(
            @ToolParam(description = "Id of the card to move") String cardId,
            @ToolParam(description = "Name of the destination list") String listName) {
        TrelloList target = listByName(listName);
        rest.put()
                .uri("/cards/{id}?idList={listId}&key={key}&token={token}",
                        cardId, target.id(), props.apiKey(), props.token())
                .retrieve()
                .toBodilessEntity();
        return "Card " + cardId + " moved to '" + target.name() + "'.";
    }

    @Tool(description = "Add a comment on a ticket (card), e.g. a link to the pull request implementing it.")
    public String addComment(
            @ToolParam(description = "Id of the card to comment on") String cardId,
            @ToolParam(description = "Comment text") String text) {
        rest.post()
                .uri("/cards/{id}/actions/comments?text={text}&key={key}&token={token}",
                        cardId, text, props.apiKey(), props.token())
                .retrieve()
                .toBodilessEntity();
        return "Comment added on card " + cardId + ".";
    }

    private TrelloList listByName(String name) {
        List<TrelloList> lists = rest.get()
                .uri("/boards/{boardId}/lists?fields=name&key={key}&token={token}",
                        props.boardId(), props.apiKey(), props.token())
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
        return lists.stream()
                .filter(l -> l.name().equalsIgnoreCase(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No list named '" + name + "' on board " + props.boardId()));
    }

    private List<CardDto> cardsOf(String listId) {
        return rest.get()
                .uri("/lists/{listId}/cards?fields=name,desc,url&key={key}&token={token}",
                        listId, props.apiKey(), props.token())
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
    }
}
