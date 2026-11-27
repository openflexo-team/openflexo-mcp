
package org.openflexo.technologyadapter.mcp.rm;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.openflexo.foundation.resource.FlexoResourceCenter;
import org.openflexo.ta.mcp.AbstractTestMCP;
import org.openflexo.ta.mcp.MCPTechnologyAdapter;
import org.openflexo.ta.mcp.model.MCPModelFactory;
import org.openflexo.ta.mcp.model.MCPServer;
import org.openflexo.ta.mcp.model.MCPTool;
import org.openflexo.test.OrderedRunner;
import org.openflexo.test.TestOrder;

import java.util.logging.Logger;

import static org.junit.Assert.*;


@RunWith(OrderedRunner.class)
public class TestMCPResourcePersistence extends AbstractTestMCP {

    protected static final Logger logger = Logger.getLogger(TestMCPResourcePersistence.class.getPackage().getName());

    private static MCPTechnologyAdapter technologicalAdapter;
    private static FlexoResourceCenter<?> resourceCenter;


    @Test
    @TestOrder(1)
    public void test0_SetupEnvironment() {
        log("test0_SetupEnvironment");

        instanciateTestServiceManager(MCPTechnologyAdapter.class);

        technologicalAdapter = serviceManager.getTechnologyAdapterService()
                .getTechnologyAdapter(MCPTechnologyAdapter.class);
        assertNotNull("MCP Technology Adapter not found", technologicalAdapter);

        for (FlexoResourceCenter<?> rc : serviceManager.getResourceCenterService().getResourceCenters()) {
            if (rc.getDefaultBaseURI().contains("mcp")) {
                resourceCenter = rc;
                break;
            }
        }

        logger.info("Setup complete");
    }


    @Test
    @TestOrder(2)
    public void test1_ValidateJSONFormat() throws Exception {
        log("test1_ValidateJSONFormat");

        // Directly parse the .mcp file to validate JSON structure
        String mcpJson = "{\n" +
                "  \"name\": \"test-server\",\n" +
                "  \"command\": \"npx\",\n" +
                "  \"args\": [\"-y\", \"@modelcontextprotocol/server-filesystem\"],\n" +
                "  \"tools\": [\n" +
                "    {\"name\": \"read_file\", \"description\": \"Read a file\"}\n" +
                "  ]\n" +
                "}";

        JsonObject json = JsonParser.parseString(mcpJson).getAsJsonObject();

        assertTrue("Should have 'name'", json.has("name"));
        assertTrue("Should have 'command'", json.has("command"));
        assertTrue("Should have 'args'", json.has("args"));
        assertTrue("Should have 'tools'", json.has("tools"));

        assertEquals("Name should match", "test-server", json.get("name").getAsString());
        assertEquals("Command should match", "npx", json.get("command").getAsString());

        JsonArray args = json.getAsJsonArray("args");
        assertEquals("Should have 2 args", 2, args.size());

        JsonArray tools = json.getAsJsonArray("tools");
        assertEquals("Should have 1 tool", 1, tools.size());

        JsonObject tool = tools.get(0).getAsJsonObject();
        assertEquals("Tool name should match", "read_file", tool.get("name").getAsString());

        logger.info("JSON format validated");
    }


    @Test
    @TestOrder(3)
    public void test2_DeserializeSimpleServer() throws Exception {
        log("test2_DeserializeSimpleServer");

        String json = "{\"name\":\"my-server\",\"command\":\"node\",\"args\":[\"server.js\"],\"tools\":[]}";

        MCPServer server = deserializeFromJSON(json);
        assertNotNull("Server should be deserialized", server);
        assertEquals("Name should match", "my-server", server.getName());
        assertEquals("Command should match", "node", server.getCommand());
        assertEquals("Should have 1 arg", 1, server.getArgs().size());
        assertEquals("Arg should match", "server.js", server.getArgs().get(0));
        assertTrue("Tools should be empty", server.getTools().isEmpty());

        logger.info("Simple server deserialized successfully");
    }

    @Test
    @TestOrder(4)
    public void test3_DeserializeWithTools() throws Exception {
        log("test3_DeserializeWithTools");

        String json = "{" +
                "\"name\":\"tool-server\"," +
                "\"command\":\"python\"," +
                "\"args\":[]," +
                "\"tools\":[" +
                "  {\"name\":\"search\",\"description\":\"Search items\"}," +
                "  {\"name\":\"create\",\"description\":\"Create an item\"}" +
                "]}";

        MCPServer server = deserializeFromJSON(json);
        assertNotNull("Server should be deserialized", server);
        assertEquals("Should have 2 tools", 2, server.getTools().size());

        MCPTool tool1 = server.getTools().get(0);
        assertEquals("First tool name should match", "search", tool1.getName());
        assertEquals("First tool description should match", "Search items", tool1.getDescription());

        MCPTool tool2 = server.getTools().get(1);
        assertEquals("Second tool name should match", "create", tool2.getName());

        assertSame("Tool should reference its server", server, tool1.getServer());
        assertSame("Tool should reference its server", server, tool2.getServer());

        logger.info("Server with tools deserialized successfully");
    }

    @Test
    @TestOrder(5)
    public void test4_DeserializeMultipleArgs() throws Exception {
        log("test4_DeserializeMultipleArgs");

        String json = "{\"name\":\"multi-arg\",\"command\":\"npx\"," +
                "\"args\":[\"-y\",\"@mcp/server\",\"/path/to/dir\",\"--verbose\"]," +
                "\"tools\":[]}";

        MCPServer server = deserializeFromJSON(json);
        assertEquals("Should have 4 args", 4, server.getArgs().size());
        assertEquals("First arg", "-y", server.getArgs().get(0));
        assertEquals("Last arg", "--verbose", server.getArgs().get(3));

        logger.info("Multiple args deserialized successfully");
    }

    @Test
    @TestOrder(6)
    public void test5_DeserializeEmptyServer() throws Exception {
        log("test5_DeserializeEmptyServer");

        String json = "{\"name\":\"\",\"command\":\"\",\"args\":[],\"tools\":[]}";

        MCPServer server = deserializeFromJSON(json);
        assertNotNull("Server should be deserialized even when empty", server);
        assertEquals("Name should be empty string", "", server.getName());
        assertTrue("Tools should be empty", server.getTools().isEmpty());
        assertTrue("Args should be empty", server.getArgs().isEmpty());

        logger.info("Empty server deserialized successfully");
    }


    @Test
    @TestOrder(7)
    public void test6_SerializeServer() throws Exception {
        log("test6_SerializeServer");

        MCPModelFactory factory = new MCPModelFactory(null, null);

        MCPServer server = factory.makeMCPServer();
        server.setName("serialization-test");
        server.setCommand("python");
        server.addToArgs("-m");
        server.addToArgs("mcp_server");

        MCPTool tool = factory.makeMCPTool("test_tool", "A test tool");
        tool.setServer(server);
        server.addToTools(tool);

        String json = serializeToJSON(server);
        assertNotNull("JSON output should not be null", json);
        assertFalse("JSON output should not be empty", json.isEmpty());

        JsonObject parsed = JsonParser.parseString(json).getAsJsonObject();
        assertEquals("Name should be in output", "serialization-test", parsed.get("name").getAsString());
        assertEquals("Command should be in output", "python", parsed.get("command").getAsString());
        assertEquals("Should have 2 args", 2, parsed.getAsJsonArray("args").size());
        assertEquals("Should have 1 tool", 1, parsed.getAsJsonArray("tools").size());
        assertEquals("Tool name should be in output", "test_tool",
                parsed.getAsJsonArray("tools").get(0).getAsJsonObject().get("name").getAsString());

        logger.info("Server serialized to JSON: " + json);
    }


    @Test
    @TestOrder(8)
    public void test7_RoundTripIntegrity() throws Exception {
        log("test7_RoundTripIntegrity");

        MCPModelFactory factory = new MCPModelFactory(null, null);

        MCPServer original = factory.makeMCPServer();
        original.setName("round-trip-server");
        original.setCommand("npx");
        original.addToArgs("-y");
        original.addToArgs("@modelcontextprotocol/server-filesystem");
        original.addToArgs("/tmp/data");

        MCPTool t1 = factory.makeMCPTool("read_file", "Read a file");
        MCPTool t2 = factory.makeMCPTool("write_file", "Write a file");
        MCPTool t3 = factory.makeMCPTool("list_dir", "List directory");

        t1.setServer(original);
        t2.setServer(original);
        t3.setServer(original);
        original.addToTools(t1);
        original.addToTools(t2);
        original.addToTools(t3);

        String json = serializeToJSON(original);

        MCPServer loaded = deserializeFromJSON(json);

        assertEquals("Name should survive round-trip", original.getName(), loaded.getName());
        assertEquals("Command should survive round-trip", original.getCommand(), loaded.getCommand());
        assertEquals("Args count should survive round-trip",
                original.getArgs().size(), loaded.getArgs().size());

        for (int i = 0; i < original.getArgs().size(); i++) {
            assertEquals("Arg " + i + " should match",
                    original.getArgs().get(i), loaded.getArgs().get(i));
        }

        assertEquals("Tool count should survive round-trip",
                original.getTools().size(), loaded.getTools().size());

        for (int i = 0; i < original.getTools().size(); i++) {
            MCPTool origTool = original.getTools().get(i);
            MCPTool loadTool = loaded.getTools().get(i);
            assertEquals("Tool " + i + " name should match", origTool.getName(), loadTool.getName());
            assertEquals("Tool " + i + " description should match",
                    origTool.getDescription(), loadTool.getDescription());
        }

        logger.info("Round-trip integrity verified for " + original.getTools().size() + " tools");
    }

    @Test
    @TestOrder(9)
    public void test8_LoadedResourceContentMatchesJSON() throws Exception {
        log("test8_LoadedResourceContentMatchesJSON");

        // Load from test resource center
        MCPServer server = getMCPServer("filesystem-server.mcp");
        assertNotNull("Should load from test RC", server);

        // The loaded content should match the JSON in the file
        assertEquals("Name should match file content", "filesystem-server", server.getName());
        assertEquals("Command should match file content", "npx", server.getCommand());
        assertEquals("Should have 3 args", 3, server.getArgs().size());
        assertEquals("Should have 3 tools", 3, server.getTools().size());

        logger.info("Loaded resource content matches expected JSON structure");
    }

    @Test
    @TestOrder(10)
    public void test9_DeserializeWithSpecialCharacters() throws Exception {
        log("test9_DeserializeWithSpecialCharacters");

        String json = "{\"name\":\"server with spaces\"," +
                "\"command\":\"path/to/server\"," +
                "\"args\":[\"--option=value with spaces\",\"arg with 'quotes'\"]," +
                "\"tools\":[{\"name\":\"tool-with-dashes\",\"description\":\"A description with \\\"escaped quotes\\\"\"}]}";

        MCPServer server = deserializeFromJSON(json);
        assertNotNull("Should handle special characters", server);
        assertEquals("Name with spaces", "server with spaces", server.getName());
        assertEquals("Tool with dashes", "tool-with-dashes", server.getTools().get(0).getName());

        logger.info("Special character handling verified");
    }

    @Test
    @TestOrder(11)
    public void test10_DeserializeMissingOptionalFields() throws Exception {
        log("test10_DeserializeMissingOptionalFields");

        String json = "{\"name\":\"minimal\",\"command\":\"cmd\"}";

        MCPServer server = deserializeFromJSON(json);
        assertNotNull("Should handle missing optional fields", server);
        assertEquals("Name should be set", "minimal", server.getName());
        // Args and tools should default to empty collections
        assertNotNull("Args should not be null", server.getArgs());
        assertNotNull("Tools should not be null", server.getTools());

        logger.info("Missing optional fields handled gracefully");
    }



    private MCPServer deserializeFromJSON(String json) throws Exception {
        MCPModelFactory factory = new MCPModelFactory(null, null);

        JsonObject root = JsonParser.parseString(json).getAsJsonObject();

        MCPServer server = factory.makeMCPServer();
        server.setName(getStringOrNull(root, "name"));
        server.setCommand(getStringOrNull(root, "command"));

        if (root.has("args") && root.get("args").isJsonArray()) {
            JsonArray argsArray = root.getAsJsonArray("args");
            for (JsonElement arg : argsArray) {
                server.addToArgs(arg.getAsString());
            }
        }

        if (root.has("tools") && root.get("tools").isJsonArray()) {
            JsonArray toolsArray = root.getAsJsonArray("tools");
            for (JsonElement toolElement : toolsArray) {
                JsonObject toolObj = toolElement.getAsJsonObject();
                String toolName = getStringOrNull(toolObj, "name");
                String toolDesc = getStringOrNull(toolObj, "description");

                MCPTool tool = factory.makeMCPTool(toolName, toolDesc);
                tool.setServer(server);
                server.addToTools(tool);
            }
        }

        return server;
    }

    private String serializeToJSON(MCPServer server) {
        JsonObject root = new JsonObject();
        root.addProperty("name", server.getName());
        root.addProperty("command", server.getCommand());

        JsonArray argsArray = new JsonArray();
        if (server.getArgs() != null) {
            for (String arg : server.getArgs()) {
                argsArray.add(arg);
            }
        }
        root.add("args", argsArray);

        JsonArray toolsArray = new JsonArray();
        if (server.getTools() != null) {
            for (MCPTool tool : server.getTools()) {
                JsonObject toolObj = new JsonObject();
                toolObj.addProperty("name", tool.getName());
                toolObj.addProperty("description", tool.getDescription());
                toolsArray.add(toolObj);
            }
        }
        root.add("tools", toolsArray);

        return new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(root);
    }

    private String getStringOrNull(JsonObject obj, String key) {
        if (obj.has(key) && !obj.get(key).isJsonNull()) {
            return obj.get(key).getAsString();
        }
        return null;
    }
}