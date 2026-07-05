# trello-mcp-server

A [Model Context Protocol](https://modelcontextprotocol.io) server that exposes a **Trello board
as agent tools**, built with **Java 21 + Spring Boot + Spring AI**.

Part of a three-repo agentic workflow:

| Repo | Role |
|---|---|
| **trello-mcp-server** (this) | MCP tools over a Trello board |
| [github-mcp-server](https://github.com/Dx-master/github-mcp-server) | MCP tools over one GitHub repository |
| [ticket-coder-agent](https://github.com/Dx-master/ticket-coder-agent) | LangChain4j agent that turns Trello tickets into GitHub pull requests |

## Tools

| Tool | Description |
|---|---|
| `getNextTicket` | First card of the board's *To Do* list (`workAvailable`, ticket id/name/description/url) |
| `listTickets(listName)` | All cards of a list |
| `moveTicketToList(cardId, listName)` | Move a card, e.g. to *In Progress* or *Done* |
| `addComment(cardId, text)` | Comment on a card, e.g. the PR link |

## Configuration (environment variables)

| Variable | Meaning |
|---|---|
| `TRELLO_API_KEY` | Trello API key (<https://trello.com/power-ups/admin>) |
| `TRELLO_TOKEN` | Trello token |
| `TRELLO_BOARD_ID` | Board to operate on |
| `TRELLO_TODO_LIST` | Name of the "to do" list (default `To Do`) |

## Run

```bash
mvn package
java -jar target/trello-mcp-server-0.1.0.jar
```

The server speaks MCP over **stdio**: stdout carries only JSON-RPC, all logging goes to
`logs/trello-mcp-server.log` (see `logback-spring.xml` — this matters, a single stray log
line on stdout corrupts the protocol).

Plug it into any MCP client (Claude Desktop, LangChain4j, Spring AI clients...):

```json
{
  "mcpServers": {
    "trello": {
      "command": "java",
      "args": ["-jar", "path/to/trello-mcp-server-0.1.0.jar"],
      "env": { "TRELLO_API_KEY": "...", "TRELLO_TOKEN": "...", "TRELLO_BOARD_ID": "..." }
    }
  }
}
```

## Tests

```bash
mvn test
```

Unit tests stub the Trello REST API with `MockRestServiceServer` — no network needed.
