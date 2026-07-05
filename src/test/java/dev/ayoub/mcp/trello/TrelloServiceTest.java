package dev.ayoub.mcp.trello;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class TrelloServiceTest {

    private static final String LISTS_JSON = """
            [{"id":"list-todo","name":"To Do"},
             {"id":"list-doing","name":"In Progress"},
             {"id":"list-done","name":"Done"}]""";

    private MockRestServiceServer server;
    private TrelloService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        service = new TrelloService(builder,
                new TrelloProperties("test-key", "test-token", "board-1", "To Do"));
    }

    @Test
    void getNextTicketReturnsFirstCardOfTodoList() {
        server.expect(requestTo(containsString("/boards/board-1/lists")))
                .andRespond(withSuccess(LISTS_JSON, MediaType.APPLICATION_JSON));
        server.expect(requestTo(containsString("/lists/list-todo/cards")))
                .andRespond(withSuccess("""
                        [{"id":"card-1","name":"Add HealthCheck feature","desc":"Do the thing","url":"https://trello.com/c/abc"},
                         {"id":"card-2","name":"Second ticket","desc":"Later","url":"https://trello.com/c/def"}]""",
                        MediaType.APPLICATION_JSON));

        TrelloService.NextTicketResult result = service.getNextTicket();

        assertThat(result.workAvailable()).isTrue();
        assertThat(result.ticket().id()).isEqualTo("card-1");
        assertThat(result.ticket().name()).isEqualTo("Add HealthCheck feature");
        assertThat(result.ticket().description()).isEqualTo("Do the thing");
        server.verify();
    }

    @Test
    void getNextTicketReportsWhenTodoListIsEmpty() {
        server.expect(requestTo(containsString("/boards/board-1/lists")))
                .andRespond(withSuccess(LISTS_JSON, MediaType.APPLICATION_JSON));
        server.expect(requestTo(containsString("/lists/list-todo/cards")))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        TrelloService.NextTicketResult result = service.getNextTicket();

        assertThat(result.workAvailable()).isFalse();
        assertThat(result.ticket()).isNull();
        assertThat(result.message()).contains("No work to be done");
    }

    @Test
    void listTicketsMapsAllCardsOfTheRequestedList() {
        server.expect(requestTo(containsString("/boards/board-1/lists")))
                .andRespond(withSuccess(LISTS_JSON, MediaType.APPLICATION_JSON));
        server.expect(requestTo(containsString("/lists/list-done/cards")))
                .andRespond(withSuccess("""
                        [{"id":"card-9","name":"Shipped","desc":"","url":"https://trello.com/c/xyz"}]""",
                        MediaType.APPLICATION_JSON));

        List<TrelloService.Ticket> tickets = service.listTickets("Done");

        assertThat(tickets).hasSize(1);
        assertThat(tickets.get(0).name()).isEqualTo("Shipped");
    }

    @Test
    void moveTicketResolvesListIdAndSendsPut() {
        server.expect(requestTo(containsString("/boards/board-1/lists")))
                .andRespond(withSuccess(LISTS_JSON, MediaType.APPLICATION_JSON));
        server.expect(requestTo(containsString("/cards/card-1")))
                .andExpect(requestTo(containsString("idList=list-doing")))
                .andExpect(method(PUT))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        String message = service.moveTicketToList("card-1", "In Progress");

        assertThat(message).contains("moved to 'In Progress'");
        server.verify();
    }

    @Test
    void addCommentPostsToCardActions() {
        server.expect(requestTo(containsString("/cards/card-1/actions/comments")))
                .andExpect(method(POST))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        String message = service.addComment("card-1", "PR: https://github.com/x/y/pull/1");

        assertThat(message).contains("Comment added");
        server.verify();
    }

    @Test
    void unknownListNameThrowsHelpfulError() {
        server.expect(requestTo(containsString("/boards/board-1/lists")))
                .andRespond(withSuccess(LISTS_JSON, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> service.listTickets("Nope"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("No list named 'Nope'");
    }
}
