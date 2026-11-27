
package org.openflexo.technologyadapter.mcp.model;

import static org.junit.Assert.*;

import java.util.logging.Logger;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.openflexo.foundation.resource.FlexoResourceCenter;
import org.openflexo.ta.mcp.AbstractTestMCP;
import org.openflexo.ta.mcp.MCPTechnologyAdapter;
import org.openflexo.ta.mcp.model.MCPModelFactory;
import org.openflexo.ta.mcp.model.MCPObject;
import org.openflexo.ta.mcp.model.MCPServer;
import org.openflexo.ta.mcp.model.MCPTool;
import org.openflexo.test.OrderedRunner;
import org.openflexo.test.TestOrder;


@RunWith(OrderedRunner.class)
public class TestMCPModelFactory extends AbstractTestMCP {

    protected static final Logger logger = Logger.getLogger(TestMCPModelFactory.class.getPackage().getName());

    private static MCPTechnologyAdapter technologicalAdapter;
    private static FlexoResourceCenter<?> resourceCenter;
    private static MCPModelFactory standaloneFactory;


    @Test
    @TestOrder(1)
    public void test0_SetupEnvironment() {
        log("test0_SetupEnvironment");

        instanciateTestServiceManager(MCPTechnologyAdapter.class);

        technologicalAdapter = serviceManager.getTechnologyAdapterService()
                .getTechnologyAdapter(MCPTechnologyAdapter.class);

        assertNotNull("MCP Technology Adapter not found", technologicalAdapter);

        logger.info("Setup complete");
    }


    @Test
    @TestOrder(2)
    public void test1_CreateStandaloneFactory() throws Exception {
        log("test1_CreateStandaloneFactory");

         standaloneFactory = new MCPModelFactory(null, null);
        assertNotNull("Standalone factory should be created", standaloneFactory);
        assertNull("Standalone factory should have null resource", standaloneFactory.getResource());

        logger.info("Standalone factory created successfully");
    }



    @Test
    @TestOrder(3)
    public void test2_MakeMCPServer() throws Exception {
        log("test2_MakeMCPServer");

        MCPServer server = standaloneFactory.makeMCPServer();
        assertNotNull("Server should not be null", server);

         assertTrue("Server should implement MCPObject", server instanceof MCPObject);
        assertTrue("Server should implement MCPServer", server instanceof MCPServer);

        logger.info("MCPServer created successfully");
    }

    @Test
    @TestOrder(4)
    public void test3_ServerDefaultState() throws Exception {
        log("test3_ServerDefaultState");

        MCPServer server = standaloneFactory.makeMCPServer();

         assertNull("Name should be null by default", server.getName());
        assertNull("Command should be null by default", server.getCommand());
        assertNotNull("Tools list should not be null", server.getTools());
        assertTrue("Tools list should be empty", server.getTools().isEmpty());
        assertFalse("Server should not be connected by default", server.isStarted());

        logger.info("Server default state verified");
    }

    @Test
    @TestOrder(5)
    public void test4_ServerPropertySetters() throws Exception {
        log("test4_ServerPropertySetters");

        MCPServer server = standaloneFactory.makeMCPServer();

         server.setName("test-server");
        server.setCommand("npx");
        server.setURI("mcp://test-server");

         assertEquals("Name should be set", "test-server", server.getName());
        assertEquals("Command should be set", "npx", server.getCommand());
        assertEquals("URI should be set", "mcp://server/test-server", server.getURI());

        logger.info("Server property setters verified");
    }

    @Test
    @TestOrder(6)
    public void test5_ServerArgsList() throws Exception {
        log("test5_ServerArgsList");

        MCPServer server = standaloneFactory.makeMCPServer();

         server.addToArgs("-y");
        server.addToArgs("@modelcontextprotocol/server-filesystem");
        server.addToArgs("/tmp/test");

        assertEquals("Should have 3 args", 3, server.getArgs().size());
        assertEquals("First arg should match", "-y", server.getArgs().get(0));
        assertEquals("Third arg should match", "/tmp/test", server.getArgs().get(2));

         server.removeFromArgs("-y");
        assertEquals("Should have 2 args after removal", 2, server.getArgs().size());

        logger.info("Server args list operations verified");
    }



    @Test
    @TestOrder(7)
    public void test6_MakeMCPTool() throws Exception {
        log("test6_MakeMCPTool");

        MCPTool tool = standaloneFactory.makeMCPTool("read_file", "Read a file from disk");
        assertNotNull("Tool should not be null", tool);
        assertTrue("Tool should implement MCPObject", tool instanceof MCPObject);

        assertEquals("Tool name should be set", "read_file", tool.getName());
        assertEquals("Tool description should be set", "Read a file from disk", tool.getDescription());

        logger.info("MCPTool created successfully");
    }

    @Test
    @TestOrder(8)
    public void test7_ToolWithNullValues() throws Exception {
        log("test7_ToolWithNullValues");

        MCPTool tool = standaloneFactory.makeMCPTool(null, null);
        assertNotNull("Tool should still be created with nulls", tool);
        assertNull("Name should be null", tool.getName());
        assertNull("Description should be null", tool.getDescription());

        logger.info("Tool with null values handled correctly");
    }

    @Test
    @TestOrder(9)
    public void test8_ToolServerRelationship() throws Exception {
        log("test8_ToolServerRelationship");

        MCPServer server = standaloneFactory.makeMCPServer();
        server.setName("test-server");

        MCPTool tool = standaloneFactory.makeMCPTool("search", "Search for items");

         tool.setServer(server);
        server.addToTools(tool);

         assertSame("Tool's server should be the created server", server, tool.getServer());
        assertEquals("Server should have 1 tool", 1, server.getTools().size());
        assertSame("Server's tool should be the created tool", tool, server.getTools().get(0));

        logger.info("Tool-Server relationship verified");
    }



    @Test
    @TestOrder(10)
    public void test9_ServerDefaultURI() throws Exception {
        log("test9_ServerDefaultURI");

        MCPServer server = standaloneFactory.makeMCPServer();
         String uri = server.getURI();
        assertNotNull("Server URI should not be null", uri);
        assertEquals("Default URI should be mcp://unknown", "mcp://server/unknown", uri);

        logger.info("Server default URI verified");
    }

    @Test
    @TestOrder(11)
    public void test10_ToolURIGeneration() throws Exception {
        log("test10_ToolURIGeneration");

        MCPServer server = standaloneFactory.makeMCPServer();
        server.setName("my-server");

        MCPTool tool = standaloneFactory.makeMCPTool("my-tool", "A test tool");
        tool.setServer(server);

        String uri = tool.getURI();
        assertNotNull("Tool URI should not be null", uri);
        assertTrue("Tool URI should contain server name", uri.contains("my-server"));
        assertTrue("Tool URI should contain tool name", uri.contains("my-tool"));

        logger.info("Tool URI generation verified: " + uri);
    }

    @Test
    @TestOrder(12)
    public void test11_ToolURIWithoutServer() throws Exception {
        log("test11_ToolURIWithoutServer");

        MCPTool tool = standaloneFactory.makeMCPTool("orphan-tool", "Tool without server");

        String uri = tool.getURI();
        assertNotNull("Tool URI should not be null even without server", uri);
        assertTrue("URI should contain 'unknown' for server", uri.contains("unknown"));
        assertTrue("URI should contain tool name", uri.contains("orphan-tool"));

        logger.info("Tool URI without server verified: " + uri);
    }



    @Test
    @TestOrder(13)
    public void test12_CreateMultipleToolsOnServer() throws Exception {
        log("test12_CreateMultipleToolsOnServer");

        MCPServer server = standaloneFactory.makeMCPServer();
        server.setName("multi-tool-server");

        MCPTool tool1 = standaloneFactory.makeMCPTool("read_file", "Read file");
        MCPTool tool2 = standaloneFactory.makeMCPTool("write_file", "Write file");
        MCPTool tool3 = standaloneFactory.makeMCPTool("list_dir", "List directory");

        tool1.setServer(server);
        tool2.setServer(server);
        tool3.setServer(server);

        server.addToTools(tool1);
        server.addToTools(tool2);
        server.addToTools(tool3);

        assertEquals("Server should have 3 tools", 3, server.getTools().size());

         server.removeFromTools(tool2);
        assertEquals("Server should have 2 tools after removal", 2, server.getTools().size());
        assertFalse("Removed tool should not be in list", server.getTools().contains(tool2));

        logger.info("Multiple tools on server verified");
    }

    @Test
    @TestOrder(14)
    public void test13_MultipleServersFromSameFactory() throws Exception {
        log("test13_MultipleServersFromSameFactory");

        MCPServer server1 = standaloneFactory.makeMCPServer();
        server1.setName("server-1");

        MCPServer server2 = standaloneFactory.makeMCPServer();
        server2.setName("server-2");

        assertNotSame("Servers should be different instances", server1, server2);
        assertNotEquals("Server names should differ", server1.getName(), server2.getName());

        logger.info("Multiple servers from same factory verified");
    }
}