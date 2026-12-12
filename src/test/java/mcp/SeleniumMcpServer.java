package mcp;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import io.modelcontextprotocol.json.McpJsonDefaults;
import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.McpSyncServer;
import io.modelcontextprotocol.server.McpSyncServerExchange;
import io.modelcontextprotocol.server.transport.StdioServerTransportProvider;
import io.modelcontextprotocol.spec.McpSchema;
import io.modelcontextprotocol.spec.McpSchema.ServerCapabilities;

public class SeleniumMcpServer {

	private static final Path PROJECT_PATH =
			Path.of("C:\\Users\\Abhishek Sharma\\eclipse-workspace\\OpencartV121");

	private static final Path MAVEN_PATH =
			Path.of("C:\\apache-maven-3.9.16\\bin\\mvn.cmd");

	private static final int MAX_EXECUTION_MINUTES = 10;
	private static final int MAX_OUTPUT_CHARS = 100_000;
	private static final int PROCESS_CLEANUP_SECONDS = 5;

	private static final List<String> APPROVED_TESTS = List.of(
			"TC001_AccountRegistrationTest",
			"TC002_LoginTest",
			"TC003_LoginDDT",
			"TC_004_Search");

	private static McpSyncServer server;

	public static void main(String[] args) {
		StdioServerTransportProvider transport =
				new StdioServerTransportProvider(McpJsonDefaults.getMapper());

		server = McpServer.sync(transport)
				.serverInfo("selenium-mcp-server", "1.3.0")
				.capabilities(ServerCapabilities.builder().tools(true).build())
				.toolCall(createRunTestTool(), SeleniumMcpServer::runTest)
				.build();

		System.err.println("Selenium MCP Server initialized (version 1.3.0).");
	}

	private static McpSchema.Tool createRunTestTool() {
		Map<String, Object> testClassProperty = Map.of(
				"type", "string",
				"enum", APPROVED_TESTS);

		Map<String, Object> properties = Map.of("testClass", testClassProperty);
		Map<String, Object> inputSchema = Map.of(
				"type", "object",
				"properties", properties,
				"required", List.of("testClass"));

		return McpSchema.Tool.builder("run_test", inputSchema)
				.description("Run an approved Selenium TestNG test class")
				.build();
	}

	private static McpSchema.CallToolResult runTest(
			McpSyncServerExchange exchange,
			McpSchema.CallToolRequest request) {

		Object argument = request.arguments().get("testClass");
		if (!(argument instanceof String testClass) || testClass.isBlank()) {
			return errorResult("testClass is required.");
		}
		if (!APPROVED_TESTS.contains(testClass)) {
			return errorResult("Test not allowed: " + testClass);
		}

		String configurationError = validateExecutionEnvironment();
		if (configurationError != null) {
			return errorResult(configurationError);
		}

		Process process = null;
		Thread outputReader = null;

		try {
			List<String> command = new ArrayList<>();
			command.add(MAVEN_PATH.toString());
			command.add("--batch-mode");

			if ("TC_004_Search".equals(testClass)) {
				command.add("-Dsurefire.suiteXmlFiles=Search.XML");
			} else {
				command.add("-Dtest=" + testClass);
			}
			command.add("test");

			ProcessBuilder processBuilder = new ProcessBuilder(command);
			processBuilder.directory(PROJECT_PATH.toFile());
			processBuilder.redirectErrorStream(true);

			process = processBuilder.start();
			StringBuilder output = new StringBuilder();

			Process activeProcess = process;
			outputReader = new Thread(() -> readOutput(activeProcess, output));
			outputReader.setName("selenium-mcp-maven-output");
			outputReader.setDaemon(true);
			outputReader.start();

			boolean completed = process.waitFor(MAX_EXECUTION_MINUTES, TimeUnit.MINUTES);
			if (!completed) {
				destroyProcess(process);
				joinOutputReader(outputReader);
				return errorResult("Test execution timed out.\n" + snapshot(output));
			}

			joinOutputReader(outputReader);
			int exitCode = process.exitValue();
			String response = "Test: " + testClass
					+ "\nExit code: " + exitCode
					+ "\n\n" + snapshot(output);

			return McpSchema.CallToolResult.builder()
					.content(List.of(McpSchema.TextContent.builder(response).build()))
					.isError(exitCode != 0)
					.build();

		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			if (process != null && process.isAlive()) {
				destroyProcess(process);
			}
			return errorResult("Test execution was interrupted.");
		} catch (IOException | SecurityException exception) {
			if (process != null && process.isAlive()) {
				destroyProcess(process);
			}
			return errorResult("Error starting or running the test: " + exception.getMessage());
		}
	}

	private static String validateExecutionEnvironment() {
		if (!Files.isDirectory(PROJECT_PATH)) {
			return "Project directory not found: " + PROJECT_PATH;
		}
		if (!Files.isRegularFile(MAVEN_PATH)) {
			return "Maven executable not found: " + MAVEN_PATH;
		}
		return null;
	}

	private static void destroyProcess(Process process) {
		process.destroy();
		try {
			if (!process.waitFor(PROCESS_CLEANUP_SECONDS, TimeUnit.SECONDS)) {
				process.destroyForcibly();
			}
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			process.destroyForcibly();
		}
	}

	private static void joinOutputReader(Thread outputReader) {
		try {
			outputReader.join(5000);
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
		}
	}

	private static void readOutput(Process process, StringBuilder output) {
		try (BufferedReader reader = new BufferedReader(
				new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {

			String line;
			while ((line = reader.readLine()) != null) {
				appendOutput(output, line);
			}
		} catch (IOException exception) {
			appendOutput(output, "Output error: " + exception.getMessage());
		}
	}

	private static void appendOutput(StringBuilder output, String line) {
		synchronized (output) {
			if (output.length() >= MAX_OUTPUT_CHARS) {
				return;
			}

			String separator = System.lineSeparator();
			int remaining = MAX_OUTPUT_CHARS - output.length();
			String text = line + separator;
			if (text.length() > remaining) {
				output.append(text, 0, Math.max(0, remaining));
				output.append("\n[Output truncated]");
			} else {
				output.append(text);
			}
		}
	}

	private static String snapshot(StringBuilder output) {
		synchronized (output) {
			return output.toString();
		}
	}

	private static McpSchema.CallToolResult errorResult(String message) {
		return McpSchema.CallToolResult.builder()
				.content(List.of(McpSchema.TextContent.builder(message).build()))
				.isError(true)
				.build();
	}
}