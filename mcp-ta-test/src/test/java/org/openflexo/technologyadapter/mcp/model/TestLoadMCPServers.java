 

package org.openflexo.technologyadapter.mcp.model;

import static org.junit.Assert.*;

import java.util.logging.Logger;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.openflexo.foundation.resource.FlexoResourceCenter;
import org.openflexo.ta.mcp.AbstractTestMCP;
import org.openflexo.ta.mcp.MCPTechnologyAdapter;
import org.openflexo.ta.mcp.model.MCPServer;
import org.openflexo.ta.mcp.model.MCPTool;
import org.openflexo.ta.mcp.rm.MCPServerResource;
import org.openflexo.ta.mcp.rm.MCPServerResourceRepository;
import org.openflexo.test.OrderedRunner;
import org.openflexo.test.TestOrder;

 
@RunWith(OrderedRunner.class)
public class TestLoadMCPServers extends AbstractTestMCP {

    private static final Logger logger = Logger.getLogger(TestLoadMCPServers.class.getPackage().getName());

    private static MCPTechnologyAdapter mcpTechnologyAdapter;
    private static MCPServerResourceRepository<?> mcpResourceRepository;
    private static FlexoResourceCenter<?> resourceCenter;

    

    @Test
    @TestOrder(1)
    public void testInitializeServiceManager() throws Exception {
        log("testInitializeServiceManager");

        instanciateTestServiceManager(MCPTechnologyAdapter.class);

         for (FlexoResourceCenter<?> rc : serviceManager.getResourceCenterService().getResourceCenters()) {
            if (rc.getDefaultBaseURI().contains("mcp")) {
                resourceCenter = rc;
                break;
            }
        }
        assertNotNull("MCP test resource center should be available", resourceCenter);

        mcpTechnologyAdapter = serviceManager.getTechnologyAdapterService()
                .getTechnologyAdapter(MCPTechnologyAdapter.class);
        assertNotNull("MCP Technology Adapter should not be null", mcpTechnologyAdapter);

        mcpResourceRepository = mcpTechnologyAdapter.getMCPServerResourceRepository(resourceCenter);
        assertNotNull("MCP Resource Repository should not be null", mcpResourceRepository);

        logger.info("=== Available MCP Resources ===");
        for (MCPServerResource r : mcpResourceRepository.getAllResources()) {
            logger.info("Resource: " + r.getName() + " - URI: " + r.getURI());
        }
    }

    
    
    

    @Test
    @TestOrder(2)
    public void testResourceDiscovery() {
        logTestSection("TEST: Resource Discovery");

        
        assertFalse("Repository should contain resources",
                mcpResourceRepository.getAllResources().isEmpty());

        logger.info("Found " + mcpResourceRepository.getAllResources().size() + " MCP resources");
    }

    
    
    

    @Test
    @TestOrder(3)
    public void testLoadFilesystemServer() throws Exception {
        logTestSection("TEST: Load Filesystem Server");

        MCPServer server = getMCPServer("filesystem-server.mcp");
        assertNotNull("Filesystem server should load", server);

        
        assertEquals("Server name should match", "filesystem-server", server.getName());
        assertEquals("Command should be npx", "npx", server.getCommand());

        
        assertNotNull("Args should not be null", server.getArgs());
        assertFalse("Args should not be empty", server.getArgs().isEmpty());
        assertEquals("Should have 3 args", 3, server.getArgs().size());
        assertEquals("First arg should be -y", "-y", server.getArgs().get(0));

        
        assertNotNull("Tools should not be null", server.getTools());
        assertEquals("Should have 3 tools", 3, server.getTools().size());

        
        MCPTool readFile = server.getTools().get(0);
        assertEquals("First tool should be read_file", "read_file", readFile.getName());
        assertNotNull("Tool description should not be null", readFile.getDescription());

        
        assertNotNull("Server should have resource", server.getResource());
        assertTrue("Resource should be MCPServerResource",
                server.getResource() instanceof MCPServerResource);

        logger.info("Filesystem server loaded successfully");
        logger.info("  - Name: " + server.getName());
        logger.info("  - Command: " + server.getCommand());
        logger.info("  - Args: " + server.getArgs());
        logger.info("  - Tools: " + server.getTools().size());
    }

    
    
    

    @Test
    @TestOrder(4)
    public void testLoadMinimalServer() throws Exception {
        logTestSection("TEST: Load Minimal Server");

        MCPServer server = getMCPServer("minimal-server.mcp");
        assertNotNull("Minimal server should load", server);

        assertEquals("Server name should match", "minimal-server", server.getName());
        assertEquals("Command should be echo", "echo", server.getCommand());
        assertNotNull("Args should not be null even if empty", server.getArgs());
        assertTrue("Args should be empty", server.getArgs().isEmpty());
        assertNotNull("Tools should not be null", server.getTools());
        assertTrue("Tools should be empty", server.getTools().isEmpty());

        logger.info("Minimal server loaded successfully");
    }

    
    
    

    @Test
    @TestOrder(5)
    public void testLoadMultiToolServer() throws Exception {
        logTestSection("TEST: Load Multi-Tool Server");

        MCPServer server = getMCPServer("multi-tool-server.mcp");
        assertNotNull("Multi-tool server should load", server);

        assertEquals("Should have 5 tools", 5, server.getTools().size());

        
        for (MCPTool tool : server.getTools()) {
            assertNotNull("Tool name should not be null", tool.getName());
            assertNotNull("Tool description should not be null", tool.getDescription());
            assertFalse("Tool name should not be empty", tool.getName().isEmpty());
            assertFalse("Tool description should not be empty", tool.getDescription().isEmpty());
        }

        
        boolean foundSearch = false;
        boolean foundGetStatus = false;
        for (MCPTool tool : server.getTools()) {
            if ("search".equals(tool.getName())) foundSearch = true;
            if ("get_status".equals(tool.getName())) foundGetStatus = true;
        }
        assertTrue("Should contain 'search' tool", foundSearch);
        assertTrue("Should contain 'get_status' tool", foundGetStatus);

        logger.info("Multi-tool server loaded with " + server.getTools().size() + " tools");
    }

    
    
    

    @Test
    @TestOrder(6)
    public void testLoadEmptyServer() throws Exception {
        logTestSection("TEST: Load Empty Server");

        MCPServer server = getMCPServer("empty-server.mcp");
        assertNotNull("Empty server should load", server);

        assertEquals("Name should match", "empty-server", server.getName());
        assertTrue("Tools should be empty", server.getTools().isEmpty());
        assertTrue("Args should be empty", server.getArgs().isEmpty());

        logger.info("Empty server loaded successfully");
    }

    
    
    

    @Test
    @TestOrder(7)
    public void testLoadSingleToolServer() throws Exception {
        logTestSection("TEST: Load Single-Tool Server");

        MCPServer server = getMCPServer("single-tool-server.mcp");
        assertNotNull("Single-tool server should load", server);

        assertEquals("Should have exactly 1 tool", 1, server.getTools().size());

        MCPTool echoTool = server.getTools().get(0);
        assertEquals("Tool name should be echo", "echo", echoTool.getName());

        logger.info("Single-tool server loaded successfully");
    }

    
    
    

    @Test
    @TestOrder(8)
    public void testToolServerRelationshipAfterLoad() throws Exception {
        logTestSection("TEST: Tool-Server Relationship After Load");

        MCPServer server = getMCPServer("filesystem-server.mcp");
        assertNotNull("Server should load", server);

        for (MCPTool tool : server.getTools()) {
            assertNotNull("Tool's server reference should be set", tool.getServer());
            assertSame("Tool's server should be the loaded server", server, tool.getServer());
        }

        logger.info("Tool-server relationships verified for all " + server.getTools().size() + " tools");
    }

    
    
    

    @Test
    @TestOrder(9)
    public void testToolURIsAfterLoad() throws Exception {
        logTestSection("TEST: Tool URIs After Load");

        MCPServer server = getMCPServer("filesystem-server.mcp");
        assertNotNull("Server should load", server);

        for (MCPTool tool : server.getTools()) {
            String uri = tool.getURI();
            assertNotNull("Tool URI should not be null", uri);
            assertTrue("Tool URI should contain server name",
                    uri.contains(server.getName()));
            assertTrue("Tool URI should contain tool name",
                    uri.contains(tool.getName()));
        }

        logger.info("Tool URIs verified after load");
    }

    
    
    

    @Test
    @TestOrder(10)
    public void testResourceMetadata() throws Exception {
        logTestSection("TEST: Resource Metadata");

        MCPServerResource resource = getMCPResource("filesystem-server.mcp");
        assertNotNull("Resource should not be null", resource);
        assertNotNull("Resource URI should not be null", resource.getURI());
        assertTrue("Resource URI should contain .mcp",
                resource.getURI().contains("filesystem-server.mcp"));

        
        MCPServer server = resource.getMCPServer();
        assertNotNull("getMCPServer() convenience accessor should work", server);
        assertEquals("Convenience accessor should return same data",
                server.getName(), resource.getResourceData().getName());

        logger.info("Resource metadata verified: " + resource.getURI());
    }
}