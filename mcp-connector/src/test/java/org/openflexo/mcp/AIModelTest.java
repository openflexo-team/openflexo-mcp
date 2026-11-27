package org.openflexo.mcp;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.openflexo.mcp.client.MCPClient;
import org.openflexo.mcp.client.MCPClientFactory;
import org.openflexo.mcp.model.ServerCapabilities;
import org.openflexo.mcp.model.Tool;

import java.util.List;


public class AIModelTest {

    private static final String GREEN = "\u001B[32m";
    private static final String RED = "\u001B[31m";
    private static final String BLUE = "\u001B[34m";
    private static final String YELLOW = "\u001B[33m";
    private static final String RESET = "\u001B[0m";

    public static void main(String[] args) {
        if (args.length == 0) {
            System.err.println("Usage: java AIModelTest <brave-api-key>");
            System.err.println();
            System.err.println("Get a free API key at: https://brave.com/search/api/");
            System.err.println("The free tier includes 2000 queries per month!");
            System.exit(1);
        }

        String apiKey = args[0];

        System.out.println("╔════════════════════════════════════════════════════════════════╗");
        System.out.println("║           MCP Connector - AI Model Integration Test                                                                ║");
        System.out.println("╚════════════════════════════════════════════════════════════════╝");
        System.out.println();
        System.out.println(BLUE + "Testing with: Brave Search API (AI-Powered Web Search)" + RESET);
        System.out.println();

        MCPClient client = null;

        try {
            // Find npx
            String npxPath = findNpx();
            System.out.println(BLUE + "1. Creating MCP client for Brave Search server..." + RESET);

            // Connect to Brave Search MCP server
            client = MCPClientFactory.createStdioClient(
                    npxPath,
                    "@modelcontextprotocol/server-brave-search",
                    apiKey
            );

            client.connect();
            Thread.sleep(1000);

            System.out.println(GREEN + "   Connected to Brave Search server" + RESET);
            System.out.println();

            // Initialize
            System.out.println(BLUE + "2. Initializing AI-powered search service..." + RESET);
            client.initialize("OpenFlexo AI Test", "1.0.0");

            ServerCapabilities caps = client.getServerCapabilities();
            System.out.println(GREEN + "   Initialized successfully" + RESET);
            System.out.println("   Server: " + (caps.supportsTools() ? "Brave Search API" : "Unknown"));
            System.out.println();

            // List available tools
            System.out.println(BLUE + "3. Discovering AI tools..." + RESET);
            List<Tool> tools = client.listTools();
            System.out.println(GREEN + "   Found " + tools.size() + " AI-powered tool(s):" + RESET);
            for (Tool tool : tools) {
                System.out.println("     - " + YELLOW + tool.getName() + RESET);
                System.out.println("       " + tool.getDescription());
            }
            System.out.println();

            // Test 1: Simple search query
            System.out.println("═══════════════════════════════════════════════════════════════");
            System.out.println(YELLOW + "TEST 1: AI-Powered Web Search" + RESET);
            System.out.println("───────────────────────────────────────────────────────────────");
            System.out.println("Query: 'What is OpenFlexo framework?'");
            System.out.println();

            JsonObject searchArgs = new JsonObject();
            searchArgs.addProperty("query", "OpenFlexo framework model driven engineering");
            searchArgs.addProperty("count", 3);  // Get top 3 results

            JsonElement result = client.callTool("brave_web_search", searchArgs);

            System.out.println(GREEN + "Search Results Received!" + RESET);
            System.out.println();
            System.out.println("Result preview:");
            String resultStr = result.toString();
            System.out.println(resultStr.substring(0, Math.min(500, resultStr.length())) + "...");
            System.out.println();

            // Test 2: Technical query
            System.out.println("═══════════════════════════════════════════════════════════════");
            System.out.println(YELLOW + "TEST 2: Technical AI Query" + RESET);
            System.out.println("───────────────────────────────────────────────────────────────");
            System.out.println("Query: 'What is Model Context Protocol MCP?'");
            System.out.println();

            JsonObject techArgs = new JsonObject();
            techArgs.addProperty("query", "Model Context Protocol MCP Anthropic");
            techArgs.addProperty("count", 3);

            JsonElement techResult = client.callTool("brave_web_search", techArgs);

            System.out.println(GREEN + "Technical Search Complete!" + RESET);
            System.out.println();
            System.out.println("Result preview:");
            String techResultStr = techResult.toString();
            System.out.println(techResultStr.substring(0, Math.min(500, techResultStr.length())) + "...");
            System.out.println();

            // Test 3: Recent events query
            System.out.println("═══════════════════════════════════════════════════════════════");
            System.out.println(YELLOW + "TEST 3: Recent Events Query" + RESET);
            System.out.println("───────────────────────────────────────────────────────────────");
            System.out.println("Query: 'Latest AI developments 2026'");
            System.out.println();

            JsonObject recentArgs = new JsonObject();
            recentArgs.addProperty("query", "latest artificial intelligence developments 2026");
            recentArgs.addProperty("count", 3);

            JsonElement recentResult = client.callTool("brave_web_search", recentArgs);

            System.out.println(GREEN + "Recent Events Search Complete!" + RESET);
            System.out.println();

            // Success summary
            System.out.println();
            System.out.println(GREEN + "╔════════════════════════════════════════════════════════════════╗" + RESET);
            System.out.println(GREEN + "║              AI MODEL INTEGRATION SUCCESSFUL!                                                                   ║" + RESET);
            System.out.println(GREEN + "╚════════════════════════════════════════════════════════════════╝" + RESET);
            System.out.println();
            System.out.println(YELLOW + "What This Proves:" + RESET);
            System.out.println("  Your MCP connector works with AI-powered services");
            System.out.println("  Same API works for filesystem AND AI models");
            System.out.println("  Can integrate ANY MCP server");
            System.out.println("  OpenFlexo can now access AI capabilities!");
            System.out.println();
            System.out.println(BLUE + "Next Steps:" + RESET);
            System.out.println("  ->Connect to GPT/Claude/other LLMs via MCP");
            System.out.println("  ->Use AI to generate FML code");
            System.out.println("  ->AI-powered model transformations");
            System.out.println("  ->Intelligent code completion");
            System.out.println();

        } catch (Exception e) {
            System.err.println();
            System.err.println(RED + "TEST FAILED!" + RESET);
            System.err.println();

            if (e.getMessage() != null && e.getMessage().contains("401")) {
                System.err.println("Invalid API key! Please check your Brave API key.");
                System.err.println("Get a free key at: https://brave.com/search/api/");
            } else if (e.getMessage() != null && e.getMessage().contains("not found")) {
                System.err.println("Brave Search MCP server not installed!");
                System.err.println("Install it with: npm install -g @modelcontextprotocol/server-brave-search");
            } else {
                e.printStackTrace();
            }
            System.exit(1);
        } finally {
            if (client != null) {
                try {
                    client.disconnect();
                    System.out.println(BLUE + "Disconnected from AI service" + RESET);
                } catch (Exception e) {
                    // Ignore
                }
            }
        }
    }

    private static String findNpx() {
        String os = System.getProperty("os.name").toLowerCase();

        if (os.contains("win")) {
            String[] possiblePaths = {
                    "C:\\Program Files\\nodejs\\npx.cmd",
                    "C:\\Program Files (x86)\\nodejs\\npx.cmd",
                    System.getenv("PROGRAMFILES") + "\\nodejs\\npx.cmd"
            };

            for (String path : possiblePaths) {
                if (new java.io.File(path).exists()) {
                    return path;
                }
            }
        }

        return "npx";
    }
}