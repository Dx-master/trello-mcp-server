package dev.ayoub.mcp.trello;

import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableConfigurationProperties(TrelloProperties.class)
public class TrelloMcpServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(TrelloMcpServerApplication.class, args);
    }

    @Bean
    public ToolCallbackProvider trelloTools(TrelloService trelloService) {
        return MethodToolCallbackProvider.builder().toolObjects(trelloService).build();
    }
}
