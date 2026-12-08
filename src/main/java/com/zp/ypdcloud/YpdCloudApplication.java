package com.zp.ypdcloud;

import org.springaicommunity.agent.tools.*;
import org.springaicommunity.agent.utils.AgentEnvironment;
import org.springaicommunity.agent.utils.CommandLineQuestionHandler;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.session.advisor.SessionMemoryAdvisor;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.Resource;
import reactor.core.publisher.Flux;

import java.nio.charset.Charset;
import java.util.List;
import java.util.Scanner;

@SpringBootApplication
public class YpdCloudApplication {
    @Bean
    CommandLineRunner commandLineRunner(OpenAiChatModel openAiChatModel,
                                        ChatClient.Builder builder,
                                        ChatMemory chatMemory,
                                        SessionMemoryAdvisor sessionMemorySummarizationAdvisor,
                                        ToolCallbackProvider toolCallbackProvider,
                                        @Value("classpath:/prompt/MAIN_AGENT_SYSTEM_PROMPT_V2.md") Resource systemPrompt,
                                        @Value("classpath:/prompt/AUTO_MEMORY_TOOLS_SYSTEM_PROMPT.md") Resource memorySystemPrompt,
                                        @Value("${agent.skills.paths}") List<Resource> skillPaths,
                                        @Value("${agent.memory.dir}") String memoryDir
    ) {

        return args -> {

            String systemMessage = systemPrompt.getContentAsString(Charset.defaultCharset()) +
                    memorySystemPrompt.getContentAsString(Charset.defaultCharset()) +
                    """
                            记住：一定记得在处理了长期记忆后记得同时处理MEMORY.md
                            """;

            ChatClient chatClient = ChatClient.builder(openAiChatModel)
                    .defaultAdvisors(
                            sessionMemorySummarizationAdvisor,
                            SimpleLoggerAdvisor.builder().build()
//                            MessageChatMemoryAdvisor.builder(chatMemory).build()
                    )
                    .defaultTools(
                            SkillsTool.builder().addSkillsResources(skillPaths).build(),
                            FileSystemTools.builder().build(),
                            ShellTools.builder().build(),
                            SmartWebFetchTool.builder(builder.clone().build()).build(),
                            //BraveWebSearchTool.builder(braveApiKey).resultCount(15).build(),
                            GrepTool.builder().build(),
                            AutoMemoryTools.builder().memoriesDir(memoryDir).build(),

                            AskUserQuestionTool.builder()
                                    .questionHandler(new CommandLineQuestionHandler())
                                    .answersValidation(false)
                                    .build(),
                            TodoWriteTool.builder().build()
                    )
                    .defaultTools(
                            toolCallbackProvider
                    )
                    // 角色预设  我是干嘛的， 我可以做什么， 我会怎么做， 你应该如何帮助我， 案例  信息.....
                    .defaultSystem(p -> p.text(systemMessage) // system prompt
                            .param(AgentEnvironment.ENVIRONMENT_INFO_KEY, AgentEnvironment.info())
                            .param(AgentEnvironment.GIT_STATUS_KEY, AgentEnvironment.gitStatus())
                            .param(AgentEnvironment.AGENT_MODEL_KEY, openAiChatModel)
                            .param(AgentEnvironment.AGENT_MODEL_KNOWLEDGE_CUTOFF_KEY, "Unknown")
                            .param("MEMORIES_ROOT_DIERCTORY", memoryDir)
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
                            .advisors(a -> a.param(SessionMemoryAdvisor.SESSION_ID_CONTEXT_KEY, "123"))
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
