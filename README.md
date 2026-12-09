# ypd-cloud

ypd-cloud 是一个基于 Spring Boot 和 Spring AI 的命令行 AI 编程助手，启动后以 **ypdCode** 的身份与用户交互。项目通过 OpenAI 兼容接口接入智谱 GLM，将流式对话、文件与命令行工具、技能扩展、会话摘要和长期记忆整合到同一个终端中。

当前项目是控制台应用，不提供 Web 页面或 HTTP API。

## 功能概览

### 流式对话与工具调用

- 在终端输入自然语言请求，模型响应以流式方式输出。
- 支持连续多轮对话，并在请求中使用同一会话上下文。
- 向系统提示词注入运行环境、Git 状态及模型等信息。
- 注册多种智能体工具，由模型根据任务选择调用；实际执行效果取决于模型能力、权限、网络及本机环境。

| 工具 | 用途 |
| --- | --- |
| `FileSystemTools` | 文件系统操作，辅助读取与修改项目文件 |
| `ShellTools` | 执行命令行任务，调用本地开发工具 |
| `GrepTool` | 搜索文件内容，定位代码和关键文本 |
| `SmartWebFetchTool` | 获取并处理指定网页内容 |
| `SkillsTool` | 加载技能，为任务提供领域知识与工作流程 |
| `AutoMemoryTools` | 管理保存在本地目录的长期记忆 |
| `AskUserQuestionTool` | 在命令行中向用户提问，收集补充信息 |
| `TodoWriteTool` | 管理任务待办列表 |

网页获取不等于全网搜索：源码中的 `BraveWebSearchTool` 目前被注释，未启用。

### 技能扩展

默认同时加载项目内置技能和用户目录中的技能：

```properties
agent.skills.paths=classpath:/.claude/skills,file:${user.home}/.agents/skills
```

内置技能位于 `src/main/resources/.claude/skills/`：

| 技能 | 作用 |
| --- | --- |
| `alibaba-java-development-guide` | 提供阿里巴巴 Java 开发规约，覆盖编码、异常日志、测试、安全、数据库、工程结构与设计 |
| `find-skills` | 提供发现和安装扩展技能的工作流程 |
| `skill-creator` | 提供技能创建、改进与评估的工作流程 |

可在 `${user.home}/.agents/skills/` 下添加包含 `SKILL.md` 的技能目录。技能附带的脚本或安装流程可能还需要 Node.js、Python 或其他外部工具，需按相应技能说明准备环境。

### 会话摘要与长期记忆

项目区分两类记忆：

- **会话上下文**：使用 `InMemorySessionRepository` 保存，应用重启后丢失。当前聊天入口采用递归摘要压缩策略，配置为 `TurnCountTrigger(20)`、`maxEventsToKeep(10)`、`overlapSize(2)`。
- **长期记忆**：通过 `AutoMemoryTools` 管理本地文件，默认目录为 `${user.home}/.agents/memory`，可跨进程保留。系统提示词要求处理长期记忆时同步维护 `MEMORY.md`；这不等同于自动持久化全部聊天记录。

当前会话 ID 和默认用户 ID 均固定为 `123`，尚未实现多用户或会话切换。

`ChatClientConfig` 还提供了滑动窗口压缩的 Advisor，但当前聊天入口使用的是 `sessionMemorySummarizationAdvisor`。

### MCP 工具扩展

项目引入 Spring AI MCP Client，并通过 `ToolCallbackProvider` 接入工具回调。仓库提供了基于 Docker 的 GitHub MCP 配置示例。

**默认未加载仓库中的 stdio MCP 配置**：`application.properties` 中对应配置项处于注释状态。启用并成功连接 MCP 服务后，才可使用对应外部工具。

## 技术栈

| 组件 | 当前配置 |
| --- | --- |
| Java | 17 |
| Spring Boot | 4.2.0 |
| Spring AI | 2.0.0 |
| Spring AI Session BOM | 0.7.0 |
| Spring AI Agent Utils BOM | 0.10.0 |
| 模型接口 | OpenAI 兼容接口，默认接入智谱 |
| 默认模型 | `glm-5.3-flashx` |
| 构建工具 | Maven，包含 Maven Wrapper |

版本以 `pom.xml` 和 `application.properties` 为准。

## 快速开始

### 1. 准备环境

- 安装 JDK 17，并正确设置 `JAVA_HOME`。
- 准备有效的智谱 API Key，确认账号有权访问配置的模型。
- 确保能够访问 Maven 仓库及模型接口；首次运行需要下载依赖。
- 使用 MCP 的 Docker 示例时，还需要安装并启动 Docker；普通聊天不依赖 Docker。

以下命令在项目根目录的 PowerShell 中执行。

### 2. 设置 API Key

```powershell
$env:ZHIPUAI_API_KEY="替换为你的智谱 API Key"
```

该设置仅对当前 PowerShell 会话及其子进程生效。通过 IDEA 启动时，需要在运行配置中设置同名环境变量。

不要将真实密钥写入源码或提交到 Git。

### 3. 启动应用

```powershell
.\mvnw.cmd spring-boot:run
```

若希望使用 UTF-8 控制台并完整显示启动 Banner，可使用项目提供的脚本：

```powershell
.\run.ps1
```

脚本会调整当前终端编码，并向应用 JVM 传递 UTF-8 参数。如果系统执行策略不允许运行脚本，可先使用 Maven Wrapper 启动。

macOS / Linux 可在设置同名环境变量后运行：

```bash
export ZHIPUAI_API_KEY="替换为你的智谱 API Key"
./mvnw spring-boot:run
```

### 4. 在终端中交互

启动后会显示身份提示与输入入口：

```text
我是ypdCode:.

> 你:
```

可输入以下任务，例如：

```text
介绍当前项目的结构和主要功能。
按照阿里巴巴 Java 开发规约，检查指定 Java 文件并提出改进建议。
读取指定网页，概括其中与 Spring AI 工具调用相关的内容。
将当前任务拆成待办事项，并先向我确认需要补充的信息。
记住这个项目的一项开发约定，并更新长期记忆。
```

以上是请求示例，不代表已经验证了每项任务的执行结果。涉及代码修改或命令执行时，请明确目标路径和允许的操作范围。

退出程序请使用 `Ctrl+C`。当前没有单独实现 `exit` 或 `quit` 指令。

## 配置说明

主配置文件为 `src/main/resources/application.properties`。

| 配置项 | 默认值 / 作用 |
| --- | --- |
| `spring.application.name` | `ypd-cloud` |
| `spring.ai.openai.base-url` | `https://open.bigmodel.cn/api/paas/v4/` |
| `spring.ai.openai.chat.model` | `glm-5.3-flashx` |
| `spring.ai.openai.api-key` | 从 `${ZHIPUAI_API_KEY}` 读取 |
| `agent.skills.paths` | 项目内置技能目录及用户技能目录 |
| `agent.memory.dir` | `${user.home}/.agents/memory` |
| `spring.ai.mcp.client.stdio.servers-configuration` | 默认注释，按需启用 |

`${user.home}` 是 Java 用户主目录，不是项目根目录。自定义技能和记忆路径时，应确保目录存在或可创建，且当前进程具备所需权限。

切换到其他 OpenAI 兼容服务时，需要同时核对接口地址、模型名称、凭证和工具调用兼容性。

### 启用 GitHub MCP 示例

1. 参考 `src/main/resources/mcp/mcp-servers-config.example.json`，将配置保存在项目外，例如 `${user.home}/.agents/mcp-servers-config.json`。
2. 将示例中的凭证占位内容替换为具有必要权限的 GitHub Personal Access Token，并保护该本地文件。
3. 确保 Docker 可用，并核对示例中的 `mcp/github` 镜像是否可访问、是否适合当前环境。
4. 在 `application.properties` 中增加以下配置，然后重启应用：

```properties
spring.ai.mcp.client.stdio.servers-configuration=file:${user.home}/.agents/mcp-servers-config.json
```

也可以使用源码中已注释的 `classpath:/mcp/mcp-servers-config.json` 配置。该实际配置文件已被 `.gitignore` 排除，但 **Git 忽略规则不会阻止 Maven 将资源文件打进 JAR**；含凭证的配置建议保存在项目外，不随构建产物分发。

## 项目结构

```text
ypd-cloud/
├── pom.xml                              # 依赖与构建配置
├── mvnw / mvnw.cmd                       # Maven Wrapper
├── run.ps1                              # Windows UTF-8 启动脚本
├── skills-lock.json                     # 技能来源与锁定信息
└── src/
    ├── main/
    │   ├── java/com/zp/ypdcloud/
    │   │   ├── YpdCloudApplication.java  # 入口、工具注册、流式聊天循环
    │   │   ├── config/ChatClientConfig.java # 会话与摘要策略
    │   │   └── service/ToolService.java  # 自定义工具占位实现
    │   └── resources/
    │       ├── application.properties   # 模型、技能、记忆与 MCP 配置
    │       ├── banner.txt               # 启动 Banner
    │       ├── .claude/skills/           # 内置技能及其配套资源
    │       └── mcp/                     # MCP 配置示例与本地配置
    └── test/java/com/zp/ypdcloud/
        └── YpdCloudApplicationTests.java # Spring 上下文加载测试
```

聊天入口从 classpath 加载 `prompt/MAIN_AGENT_SYSTEM_PROMPT_V2.md` 与 `prompt/AUTO_MEMORY_TOOLS_SYSTEM_PROMPT.md`。若更换依赖或自定义提示词，需要保证这些资源在运行时可解析。

## 构建与测试

仅构建应用、跳过测试：

```powershell
.\mvnw.cmd -DskipTests package
```

构建成功后可运行：

```powershell
java -jar .\target\ypd-cloud-0.0.1-SNAPSHOT.jar
```

运行前仍需设置 `ZHIPUAI_API_KEY`。在 Windows 下直接运行 JAR 时，应注意终端与 JVM 编码一致。

执行现有测试：

```powershell
.\mvnw.cmd test
```

当前测试仅包含 `@SpringBootTest` 上下文加载测试，没有覆盖模型调用、工具执行、MCP 或记忆管理。由于应用包含交互式 `CommandLineRunner`，上下文测试可能受凭证、启动依赖及标准输入环境影响；它不是完全隔离的离线功能测试。

## 当前限制与安全注意事项

- 仅提供命令行交互，没有 Web 前端、HTTP API、用户认证或多用户隔离。
- 会话历史保存在内存中；本地长期记忆不能替代完整的聊天记录持久化。
- 输入循环未实现专用退出命令、输入结束处理及完善的异常恢复。
- `ToolService.shellCommandTool` 目前只打印命令并返回“执行成功”，不执行命令，也未在聊天入口注册；实际命令行能力来自 `ShellTools`。
- 未提供 Dockerfile 或项目级容器镜像构建配置。GitHub MCP 示例使用 Docker，不代表主应用已经容器化。
- 文件与 Shell 工具可影响本地文件和运行环境。当前入口未显式配置项目级沙箱或逐次执行审批，应使用最小权限账号，在可信目录中运行，并备份重要文件。
- 模型请求、网页处理及会话摘要可能产生网络调用和费用；发送代码、日志或记忆内容前，应检查是否包含敏感信息。
- API Key、GitHub Token 和含敏感内容的记忆文件不应提交或分发；若凭证已泄露，应及时撤销并重新生成。

本说明依据当前源码与配置整理，不表示模型接口、MCP 服务或所有工具已完成端到端运行验证。
