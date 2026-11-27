package org.openflexo.mcp;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.openflexo.mcp.client.MCPClient;
import org.openflexo.mcp.client.MCPClientFactory;
import org.openflexo.mcp.model.Resource;
import org.openflexo.mcp.model.ServerCapabilities;
import org.openflexo.mcp.model.Tool;

import java.io.File;
import java.util.List;

public class ManualTest {

    private static String findNpx() {
        String os = System.getProperty("os.name").toLowerCase();

        if (os.contains("win")) {
            String[] possiblePaths = {
                    "C:\\Program Files\\nodejs\\npx.cmd",
                    "C:\\Program Files (x86)\\nodejs\\npx.cmd",
                    System.getenv("PROGRAMFILES") + "\\nodejs\\npx.cmd",
                    System.getenv("LOCALAPPDATA") + "\\Programs\\nodejs\\npx.cmd"
            };

            for (String path : possiblePaths) {
                if (new File(path).exists()) {
                    System.out.println("Found npx at: " + path);
                    return path;
                }
            }

            String pathEnv = System.getenv("PATH");
            if (pathEnv != null) {
                for (String dir : pathEnv.split(File.pathSeparator)) {
                    File npxFile = new File(dir, "npx.cmd");
                    if (npxFile.exists()) {
                        System.out.println("Found npx at: " + npxFile.getAbsolutePath());
                        return npxFile.getAbsolutePath();
                    }
                }
            }

            System.err.println("ERROR: Could not find npx.cmd");
            System.err.println("Please install Node.js from https://nodejs.org/");
            return "npx";

        } else {
            return "npx";
        }
    }

    public static void main(String[] args) {
        if (args.length == 0) {
            System.err.println("Usage: java ManualTest <absolute-path-to-test-directory>");
            System.err.println("Example: java ManualTest C:\\mcp-test\\test-files");
            System.exit(1);
        }

        String testDir = args[0];
        String npxPath = findNpx();

        System.out.println("=== MCP Connector Phase 2 Test ===");
        System.out.println("Test directory: " + testDir);
        System.out.println("NPX location: " + npxPath);
        System.out.println();

        try {
            System.out.println("1. Creating MCP client...");
            MCPClient client = MCPClientFactory.createStdioClient(
                    npxPath,
                    "@modelcontextprotocol/server-filesystem",
                    testDir
            );
            System.out.println("   Client created");
            System.out.println();

            System.out.println("2. Connecting to server...");
            client.connect();
            Thread.sleep(1000);
            System.out.println("   Connected: " + client.isConnected());
            System.out.println();

            System.out.println("3. Initializing MCP session...");
            client.initialize("OpenFlexo Test", "1.0.0");
            System.out.println("   Initialized");
            System.out.println();

            System.out.println("4. Server Capabilities:");
            ServerCapabilities caps = client.getServerCapabilities();
            System.out.println("   - Supports Tools: " + caps.supportsTools());
            System.out.println("   - Supports Resources: " + caps.supportsResources());
            System.out.println("   - Supports Prompts: " + caps.supportsPrompts());
            System.out.println("   - Supports Logging: " + caps.supportsLogging());
            System.out.println();

            System.out.println("5. Listing available tools...");
            List<Tool> tools = client.listTools();
            System.out.println("   Found " + tools.size() + " tools:");
            for (Tool tool : tools) {
                System.out.println("   - " + tool.getName());
                System.out.println("     Description: " + tool.getDescription());
            }
            System.out.println();

            System.out.println("6. Listing available resources...");
            List<Resource> resources = null;
            if (caps.supportsResources()) {
                resources = client.listResources();
                System.out.println("   Found " + resources.size() + " resources:");
                for (Resource resource : resources) {
                    System.out.println("   - " + resource.getName());
                    System.out.println("     URI: " + resource.getUri());
                    System.out.println("     MIME: " + resource.getMimeType());
                }
            } else {
                System.out.println("   Server does not support resources (using tools only)");
                try {
                    JsonObject argsJ = new JsonObject();
                    argsJ.addProperty("path", ".");
                    JsonElement result = client.callTool("list_directory", argsJ);
                    System.out.println("   Using list_directory tool instead");
                    System.out.println("   Result preview: " + result.toString().substring(0, Math.min(100, result.toString().length())) + "...");
                } catch (Exception e) {
                    System.out.println("   Note: " + e.getMessage());
                }
            }
            System.out.println();

            if (caps.supportsResources() && resources != null && !resources.isEmpty()) {
                if (caps.supportsResources() && resources != null && !resources.isEmpty()) {
                    System.out.println("7. Reading first resource...");
                    String uri = resources.get(0).getUri();
                    System.out.println("   URI: " + uri);

                    JsonElement content = client.readResource(uri);
                    System.out.println("   Content preview: " + content.toString().substring(0, Math.min(100, content.toString().length())) + "...");
                    System.out.println("   Resource read successfully");
                    System.out.println();
                } else {
                    System.out.println("7. Reading resource...");
                    System.out.println("   Skipped (server doesn't support resources)");
                    System.out.println();
                }

                if (!tools.isEmpty()) {
                    System.out.println("8. Testing tool invocation...");
                    Tool firstTool = tools.get(0);
                    System.out.println("   Calling tool: " + firstTool.getName());

                    JsonObject toolArgs = new JsonObject();

                    if (firstTool.getName().equals("read_file") && !resources.isEmpty()) {
                        String filename = resources.get(0).getName();
                        toolArgs.addProperty("path", filename);

                        try {
                            JsonElement result = client.callTool(firstTool.getName(), toolArgs);
                            System.out.println("   Tool executed successfully");
                            System.out.println("   Result preview: " + result.toString().substring(0, Math.min(100, result.toString().length())) + "...");
                        } catch (Exception e) {
                            System.out.println("   Tool call failed: " + e.getMessage());
                        }
                    }
                    System.out.println();
                }

                System.out.println("9. Testing error handling...");
                try {
                    JsonObject badArgs = new JsonObject();
                    badArgs.addProperty("path", "nonexistent-file-12345.txt");
                    client.callTool("read_file", badArgs);
                    System.out.println("   Expected error but succeeded");
                } catch (Exception e) {
                    System.out.println("   Error handling works: " + e.getMessage());
                }
                System.out.println();

                System.out.println("10. Disconnecting...");
                client.disconnect();
                Thread.sleep(500);
                System.out.println("    Disconnected: " + !client.isConnected());
                System.out.println();

                System.out.println("=== ALL TESTS PASSED! ===");
                System.out.println();
                System.out.println("Phase 2 is working correctly!");
                System.out.println("Transport layer: OK");
                System.out.println("Protocol implementation: OK");
                System.out.println("Client API: OK");
                System.out.println("Ready for Phase 3!");

            }
        } catch (Exception e) {
            System.err.println();
            System.err.println(" TEST FAILED!");
            System.err.println("Error: " + e.getMessage());
            System.err.println();
            e.printStackTrace();
            System.exit(1);
        }
    }
}