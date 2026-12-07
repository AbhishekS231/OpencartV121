package mcp;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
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

	private static final String PROJECT_PATH =
			"C:\\Users\\Abhishek Sharma\\eclipse-workspace\\OpencartV121";

	private static final String MAVEN_PATH =
			"C:\\apache-maven-3.9.16\\bin\\mvn.cmd";

	private static final int MAX_EXECUTION_MINUTES = 10;

	// Approved test classes exposed by the run_test MCP tool.
	private static final List<String> APPROVED_TESTS = List.of(
			"TC001_AccountRegistrationTest",
			"TC002_LoginTest",
			"TC003_LoginDDT",
			"TC_004_Search");

	// Retain the server reference for the lifetime of the Java process.
	private static McpSyncServer server;

	public static void main(String[] args) {
		// STDIO is required because this server is launched as a child process.
		StdioServerTransportProvider transport =
				new StdioServerTransportProvider(McpJsonDefaults.getMapper());

		server = McpServer.sync(transport)
				.serverInfo("selenium-mcp-server", "1.3.0")
				.capabilities(ServerCapabilities.builder().tools(true).build())
				.toolCall(createRunTestTool(), SeleniumMcpServer::runTest)
				.build();

		// MCP protocol traffic must stay on stdout; this status message uses stderr.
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
		if (!(argument instanceof String)) {
			return errorResult("testClass is required.");
		}

		String testClass = (String) argument;
		if (!APPROVED_TESTS.contains(testClass)) {
			return errorResult("Test not allowed: " + testClass);
		}

		Process process = null;
		Thread outputReader = null;

		try {
			List<String> command = new ArrayList<>();
			command.add(MAVEN_PATH);
			command.add("--batch-mode");

			if ("TC_004_Search".equals(testClass)) {
				// Search.XML contains the os and browser parameters required by BaseClass.
				command.add("-Dsurefire.suiteXmlFiles=Search.XML");
			} else {
				command.add("-Dtest=" + testClass);
			}

			command.add("test");

			ProcessBuilder processBuilder = new ProcessBuilder(command);
			processBuilder.directory(new File(PROJECT_PATH));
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
				process.destroyForcibly();
				if (outputReader.isAlive()) {
					outputReader.join(2000);
				}
				return errorResult("Test execution timed out.\n" + snapshot(output));
			}

			outputReader.join(5000);
			int exitCode = process.exitValue();
			String response = "Test: " + testClass
					+ "\nExit code: " + exitCode
					+ "\n\n" + snapshot(output);

			return McpSchema.CallToolResult.builder()
					.content(List.of(McpSchema.TextContent.builder(response).build()))
					.isError(exitCode != 0)
					.build();

		} catch (Exception exception) {
			if (process != null && process.isAlive()) {
				process.destroyForcibly();
			}
			return errorResult("Error starting or running the test: " + exception.getMessage());
		}
	}

	private static void readOutput(Process process, StringBuilder output) {
		try (BufferedReader reader = new BufferedReader(
				new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {

			String line;
			while ((line = reader.readLine()) != null) {
				synchronized (output) {
					output.append(line).append(System.lineSeparator());
				}
			}
		} catch (Exception exception) {
			synchronized (output) {
				output.append("Output error: ")
						.append(exception.getMessage())
						.append(System.lineSeparator());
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