package com.zp.ypdcloud;

import com.zp.ypdcloud.service.ToolService;
import org.springaicommunity.agent.tools.FileSystemTools;
import org.springaicommunity.agent.tools.ShellTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.session.advisor.SessionMemoryAdvisor;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import reactor.core.publisher.Flux;

import java.util.Scanner;

@SpringBootApplication
public class YpdCloudApplication {
    @Bean
    CommandLineRunner commandLineRunner(OpenAiChatModel openAiChatModel,
                                        ChatClient.Builder builder,
                                        ChatMemory chatMemory ,
                                        SessionMemoryAdvisor sessionMemorySummarizationAdvisor,
                                        ToolCallbackProvider toolCallbackProvider
                                        ) {

        return args -> {
            ChatClient chatClient = ChatClient.builder(openAiChatModel)
                    .defaultAdvisors(
                            sessionMemorySummarizationAdvisor,
                            SimpleLoggerAdvisor.builder().build()
//                            MessageChatMemoryAdvisor.builder(chatMemory).build()
                    )
                    .defaultTools(
                            FileSystemTools.builder().build(),
                            ShellTools.builder().build()
                    )
                    .defaultTools(
                            toolCallbackProvider
                    )
                    .build();
            // Start the chat loop
            System.out.println("\n我是ypdCode:.\n");
            try (Scanner scanner = new Scanner(System.in)) {
                while (true) {
                    System.out.print("\n> 你: ");
                    String userMessage = scanner.nextLine();
                    Flux<String> content = chatClient.prompt()
                            .user(userMessage)
                            .advisors(a -> a.param(SessionMemoryAdvisor.SESSION_ID_CONTEXT_KEY,"123"))
                            .stream()
                            .content();
                    content.doOnNext(System.out::print).blockLast();

                }
            }
        };
    }

    public static void main(String[] args) {
        SpringApplication.run(YpdCloudApplication.class, args);
    }

}
