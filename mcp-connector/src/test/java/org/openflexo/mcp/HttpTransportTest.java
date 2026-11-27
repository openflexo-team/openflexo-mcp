package org.openflexo.mcp;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.openflexo.mcp.client.MCPClient;
import org.openflexo.mcp.client.MCPClientFactory;
import org.openflexo.mcp.model.ServerCapabilities;
import org.openflexo.mcp.model.Tool;

import java.util.List;


public class HttpTransportTest {

    private static final String GREEN = "\u001B[32m";
    private static final String RED = "\u001B[31m";
    private static final String BLUE = "\u001B[34m";
    private static final String YELLOW = "\u001B[33m";
    private static final String RESET = "\u001B[0m";

    public static void main(String[] args) {

        String endpoint = args.length > 0 ? args[0] : "http://localhost:3001/mcp";

        System.out.println("╔════════════════════════════════════════════════════════════════╗");
        System.out.println("║         MCP Connector - HTTP Transport Test                                                                         ║");
        System.out.println("╚════════════════════════════════════════════════════════════════╝");
        System.out.println();
        System.out.println(BLUE + "Testing with endpoint: " + endpoint + RESET);
        System.out.println();

        MCPClient client = null;

        try {
             System.out.println(BLUE + "1. Creating MCP client for HTTP transport..." + RESET);
            client = MCPClientFactory.createHttpClient(endpoint);
            client.connect();
            System.out.println(GREEN + "   Connected via HTTP transport" + RESET);
            System.out.println();

             System.out.println(BLUE + "2. Initializing MCP session..." + RESET);
            client.initialize("OpenFlexo HTTP Test", "1.0.0");
            ServerCapabilities caps = client.getServerCapabilities();
            System.out.println(GREEN + "   Initialized successfully" + RESET);
            System.out.println("   Tools supported: " + caps.supportsTools());
            System.out.println();

             System.out.println(BLUE + "3. Listing available tools..." + RESET);
            List<Tool> tools = client.listTools();
            System.out.println(GREEN + "   Found " + tools.size() + " tool(s):" + RESET);
            for (Tool tool : tools) {
                System.out.println("     - " + YELLOW + tool.getName() + RESET);
                System.out.println("       " + tool.getDescription());
            }
            System.out.println();

             System.out.println("═══════════════════════════════════════════════════════════════");
            System.out.println(YELLOW + "TEST: Call ask_claude tool over HTTP" + RESET);
            System.out.println("───────────────────────────────────────────────────────────────");
            System.out.println("Prompt: 'Write a one-line Java hello world'");
            System.out.println();

            JsonObject toolArgs = new JsonObject();
            toolArgs.addProperty("prompt", "Write a one-line Java hello world");

            JsonElement result = client.callTool("ask_claude", toolArgs);

            System.out.println(GREEN + "Tool call succeeded!" + RESET);
            System.out.println();
            System.out.println("Result preview:");
            String resultStr = result.toString();
            System.out.println(resultStr.substring(0, Math.min(500, resultStr.length())) + "...");
            System.out.println();

            // Success
            System.out.println(GREEN + "╔════════════════════════════════════════════════════════════════╗" + RESET);
            System.out.println(GREEN + "║              HTTP TRANSPORT TEST SUCCESSFUL!                                                                   ║" + RESET);
            System.out.println(GREEN + "╚════════════════════════════════════════════════════════════════╝" + RESET);
            System.out.println();

        } catch (Exception e) {
            System.err.println();
            System.err.println(RED + "TEST FAILED!" + RESET);
            System.err.println();
            if (e.getMessage() != null && e.getMessage().contains("Connection refused")) {
                System.err.println("Could not connect to " + endpoint);
                System.err.println("Make sure the server is running:");
                System.err.println("  ANTHROPIC_API_KEY=your-key node claude-server-http.js");
            } else {
                e.printStackTrace();
            }
            System.exit(1);
        } finally {
            if (client != null) {
                try {
                    client.disconnect();
                    System.out.println(BLUE + "Disconnected from HTTP server" + RESET);
                } catch (Exception e) {

                }
            }
        }
    }
}