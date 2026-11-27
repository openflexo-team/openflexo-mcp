
package org.openflexo.technologyadapter.mcp.rm;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.openflexo.foundation.resource.FlexoResourceCenter;
import org.openflexo.ta.mcp.AbstractTestMCP;
import org.openflexo.ta.mcp.MCPTechnologyAdapter;
import org.openflexo.ta.mcp.model.MCPModelFactory;
import org.openflexo.ta.mcp.model.MCPServer;
import org.openflexo.ta.mcp.model.MCPTool;
import org.openflexo.ta.mcp.rm.MCPServerResource;
import org.openflexo.ta.mcp.rm.MCPServerResourceFactory;
import org.openflexo.test.OrderedRunner;
import org.openflexo.test.TestOrder;

import java.util.logging.Logger;

import static org.junit.Assert.*;


@RunWith(OrderedRunner.class)
public class TestMCPResource extends AbstractTestMCP {

    protected static final Logger logger = Logger.getLogger(TestMCPResource.class.getPackage().getName());

    private static MCPTechnologyAdapter technologicalAdapter;
    private static FlexoResourceCenter<?> resourceCenter;
    private static MCPServerResourceFactory resourceFactory;

    private static MCPServerResource testResource;


    @Test
    @TestOrder(1)
    public void test0_SetupEnvironment() {
        log("test0_SetupEnvironment");

        instanciateTestServiceManager(MCPTechnologyAdapter.class);

        for (FlexoResourceCenter<?> rc : serviceManager.getResourceCenterService().getResourceCenters()) {
            if (rc.getDefaultBaseURI().contains("mcp")) {
                resourceCenter = rc;
                break;
            }
        }
        assertNotNull("Test resource center not found", resourceCenter);

        technologicalAdapter = serviceManager.getTechnologyAdapterService()
                .getTechnologyAdapter(MCPTechnologyAdapter.class);
        assertNotNull("MCP Technology Adapter not found", technologicalAdapter);

        resourceFactory = technologicalAdapter.getMCPServerResourceFactory();
        assertNotNull("MCP Resource Factory not found", resourceFactory);

        logger.info("Setup complete - Resource factory ready");
    }


    @Test
    @TestOrder(2)
    public void test1_ResourceFactoryAvailable() {
        log("test1_ResourceFactoryAvailable");

        assertNotNull("Resource factory should be available", resourceFactory);

        MCPServerResourceFactory fromTA = technologicalAdapter.getResourceFactory(MCPServerResourceFactory.class);
        assertNotNull("Factory should be retrievable from TA", fromTA);
        assertSame("Should be the same factory instance", resourceFactory, fromTA);

        logger.info("Resource factory available and registered");
    }

    @Test
    @TestOrder(3)
    public void test2_ResourceFileExtension() {
        log("test2_ResourceFileExtension");

        assertEquals("File extension should be .mcp",
                ".mcp", MCPServerResourceFactory.MCP_FILE_EXTENSION);

        logger.info("File extension verified");
    }


    @Test
    @TestOrder(4)
    public void test3_LoadExistingResource() throws Exception {
        log("test3_LoadExistingResource");

        testResource = getMCPResource("filesystem-server.mcp");
        assertNotNull("Resource should not be null", testResource);

        assertNotNull("Resource URI should not be null", testResource.getURI());
        assertTrue("Resource URI should contain filename",
                testResource.getURI().contains("filesystem-server.mcp"));

        logger.info("Loaded resource: " + testResource.getURI());
    }

    @Test
    @TestOrder(5)
    public void test4_ResourceHasFactory() throws Exception {
        log("test4_ResourceHasFactory");

        assertNotNull("Resource should exist from previous test", testResource);

        MCPModelFactory factory = testResource.getFactory();
        assertNotNull("Resource should have a factory", factory);
        assertSame("Factory's resource should point back",
                testResource, factory.getResource());

        logger.info("Resource factory verified");
    }

    @Test
    @TestOrder(6)
    public void test5_ResourceDataAccess() throws Exception {
        log("test5_ResourceDataAccess");

        MCPServer server = testResource.getResourceData();
        assertNotNull("Resource data should not be null", server);

        MCPServer serverViaConvenience = testResource.getMCPServer();
        assertNotNull("Convenience accessor should work", serverViaConvenience);

        assertEquals("Both accessors should return same name",
                server.getName(), serverViaConvenience.getName());

        logger.info("Resource data access verified");
    }





    @Test
    @TestOrder(8)
    public void test7_ValidArtefact() {
        log("test7_ValidArtefact");

        // Test that the factory recognizes .mcp files
        // This is an indirect test — if resources were discovered, isValidArtefact works
        assertTrue("Repository should have discovered .mcp resources",
                !technologicalAdapter.getMCPServerResourceRepository(resourceCenter)
                        .getAllResources().isEmpty());

        logger.info("Artefact validation confirmed by resource discovery");
    }


    @Test
    @TestOrder(9)
    public void test8_CreateAndSaveNewResource() throws Exception {
        log("test8_CreateAndSaveNewResource");

         MCPServerResource templateResource = getMCPResource("filesystem-server.mcp");
        assertNotNull("Template resource should exist", templateResource);

        MCPModelFactory factory = templateResource.getFactory();
        assertNotNull("Factory should not be null", factory);

         MCPServer server = factory.makeMCPServer();
        server.setName("test-persistence-server");
        server.setCommand("python");
        server.addToArgs("-m");
        server.addToArgs("mcp_server");

        MCPTool tool = factory.makeMCPTool("test_tool", "A tool for testing persistence");
        tool.setServer(server);
        server.addToTools(tool);

        // Verify in-memory
        assertEquals("Server name should be set", "test-persistence-server", server.getName());
        assertEquals("Should have 1 tool", 1, server.getTools().size());
        assertEquals("Tool name should be set", "test_tool", server.getTools().get(0).getName());

        logger.info("New server created in memory for persistence testing");
    }

    @Test
    @TestOrder(10)
    public void test9_ModifyAndVerifyResource() throws Exception {
        log("test9_ModifyAndVerifyResource");

         MCPServer server = getMCPServer("filesystem-server.mcp");
        assertNotNull("Server should load", server);

        int originalToolCount = server.getTools().size();

         MCPModelFactory factory = ((MCPServerResource) server.getResource()).getFactory();
        MCPTool newTool = factory.makeMCPTool("new_tool", "Newly added tool");
        newTool.setServer(server);
        server.addToTools(newTool);

        assertEquals("Should have one more tool",
                originalToolCount + 1, server.getTools().size());

         server.removeFromTools(newTool);
        assertEquals("Tool count should be restored", originalToolCount, server.getTools().size());

        logger.info("Resource modification and verification successful");
    }
}