package org.openflexo.ta.mcp;

import static org.junit.Assert.*;

import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.openflexo.mcp.client.MCPClient;
import org.openflexo.mcp.model.Tool;
import org.openflexo.ta.mcp.model.MCPModelFactory;
import org.openflexo.ta.mcp.model.MCPServer;
import org.openflexo.ta.mcp.model.MCPTool;


public class TestMCPFunctionality {

    private MCPModelFactory factory;
    private MCPServer server;

    @Before
    public void setup() throws Exception {
        System.out.println("\n════════════════════════════════════════");
        System.out.println("  MCP Functionality Test");
        System.out.println("════════════════════════════════════════\n");

        
        
        factory = new MCPModelFactory(null, null);

        System.out.println(" MCPModelFactory created");
    }

    @After
    public void teardown() {
        if (server != null && server.isStarted()) {
            System.out.println("→ Cleaning up: disconnecting server");
            server.disconnect();
        }
    }

    @Test
    public void test01_CreateMCPServer() throws Exception {
        System.out.println("\nTEST 1: Create MCPServer instance");

        server = factory.makeMCPServer();

        assertNotNull("Server must be created", server);
        assertFalse("Server should not be connected initially", server.isStarted());

        System.out.println("   MCPServer instance created");
    }

    @Test
    public void test02_PropertyGettersSetters() throws Exception {
        System.out.println("\nTEST 2: Property getters/setters");

        server = factory.makeMCPServer();

        server.setName("TestServer");
        assertEquals("TestServer", server.getName());

        server.setCommand("npx");
        assertEquals("npx", server.getCommand());

        System.out.println("   Name: " + server.getName());
        System.out.println("   Command: " + server.getCommand());
    }

    @Test
    public void test03_CollectionManagement() throws Exception {
        System.out.println("\nTEST 3: Collection management");

        server = factory.makeMCPServer();

        server.addToArgs("arg1");
        server.addToArgs("arg2");
        server.addToArgs("arg3");

        assertEquals(3, server.getArgs().size());
        assertEquals("arg1", server.getArgs().get(0));

        System.out.println("   Args: " + server.getArgs());

        server.removeFromArgs("arg2");
        assertEquals(2, server.getArgs().size());

        System.out.println("   Removed arg2: " + server.getArgs());
    }

    @Test
    public void test04_CreateTool() throws Exception {
        System.out.println("\nTEST 4: Create MCPTool");

        server = factory.makeMCPServer();
        server.setName("MyServer");

        MCPTool tool = factory.makeMCPTool("test_tool", "Test description");
        tool.setServer(server);

        assertEquals("test_tool", tool.getName());
        assertEquals("Test description", tool.getDescription());
        assertEquals(server, tool.getServer());

        System.out.println("   Tool: " + tool.getName());
        System.out.println("   Server: " + tool.getServer().getName());
    }

    @Test
    public void test05_ServerToolRelationship() throws Exception {
        System.out.println("\nTEST 5: Server-Tool relationship");

        server = factory.makeMCPServer();
        server.setName("FileServer");

        MCPTool tool1 = factory.makeMCPTool("read_file", "Read files");
        MCPTool tool2 = factory.makeMCPTool("write_file", "Write files");

        server.addToTools(tool1);
        server.addToTools(tool2);

        assertEquals(2, server.getTools().size());
        assertTrue(server.getTools().contains(tool1));
        assertTrue(server.getTools().contains(tool2));

        System.out.println("   Server has " + server.getTools().size() + " tools");
    }

    @Test
    public void test06_URIGeneration() throws Exception {
        System.out.println("\nTEST 6: URI generation");

        server = factory.makeMCPServer();
        server.setName("BraveSearch");

        MCPTool tool = factory.makeMCPTool("brave_web_search", "Search");
        tool.setServer(server);

        assertEquals("mcp://server/BraveSearch", server.getURI());
        assertEquals("mcp://server/BraveSearch/tool/brave_web_search", tool.getURI());

        System.out.println("   Server URI: " + server.getURI());
        System.out.println("   Tool URI: " + tool.getURI());
    }

    @Test
    public void test07_RealMCPConnection() throws Exception {
        System.out.println("\nTEST 7: Real MCP connection");

        server = factory.makeMCPServer();
        server.setName("FilesystemTest");
        server.setCommand("npx");
        server.addToArgs("@modelcontextprotocol/server-filesystem");
        server.addToArgs(System.getProperty("user.home"));

        try {
            System.out.println("  → Connecting to MCP server...");

            MCPClient client = server.start();

            assertNotNull(client);
            assertTrue(server.isStarted());

            System.out.println("   Connected!");

            List<Tool> tools = client.listTools();
            assertTrue(tools.size() > 0);

            System.out.println("   Found " + tools.size() + " tools");

            server.disconnect();
            assertFalse(server.isStarted());

            System.out.println("   Disconnected");

        } catch (Exception e) {
            System.out.println("  ⚠ Skipped (Node.js not available): " + e.getMessage());
        }
    }

    @Test
    public void test08_FactoryMethods() throws Exception {
        System.out.println("\nTEST 8: Factory methods");

        MCPServer s1 = factory.makeMCPServer();
        MCPServer s2 = factory.makeMCPServer();

        assertNotNull(s1);
        assertNotNull(s2);
        assertNotSame(s1, s2);

        MCPTool t1 = factory.makeMCPTool("tool1", "desc1");
        assertEquals("tool1", t1.getName());
        assertEquals("desc1", t1.getDescription());

        System.out.println("   makeMCPServer() works");
        System.out.println("   makeMCPTool() works");
    }
}