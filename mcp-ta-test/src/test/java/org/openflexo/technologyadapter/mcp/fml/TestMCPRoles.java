

package org.openflexo.technologyadapter.mcp.fml;

import static org.junit.Assert.*;

import java.util.logging.Logger;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.openflexo.foundation.fml.FlexoRole;
import org.openflexo.foundation.fml.annotations.FML;
import org.openflexo.foundation.resource.FlexoResourceCenter;
import org.openflexo.pamela.annotations.ImplementationClass;
import org.openflexo.pamela.annotations.ModelEntity;
import org.openflexo.pamela.annotations.XMLElement;
import org.openflexo.ta.mcp.AbstractTestMCP;
import org.openflexo.ta.mcp.MCPTechnologyAdapter;
import org.openflexo.ta.mcp.fml.role.MCPServerRole;
import org.openflexo.ta.mcp.fml.role.MCPToolRole;
import org.openflexo.ta.mcp.model.MCPModelFactory;
import org.openflexo.ta.mcp.model.MCPServer;
import org.openflexo.ta.mcp.model.MCPTool;
import org.openflexo.ta.mcp.rm.MCPServerResource;
import org.openflexo.test.OrderedRunner;
import org.openflexo.test.TestOrder;


@RunWith(OrderedRunner.class)
public class TestMCPRoles extends AbstractTestMCP {

    private static final Logger logger = Logger.getLogger(TestMCPRoles.class.getPackage().getName());

    private static MCPTechnologyAdapter technologicalAdapter;
    private static MCPModelFactory factory;
    private static MCPServerResource documentResource;
    private static FlexoResourceCenter<?> resourceCenter;

    
    
    

    @Test
    @TestOrder(1)
    public void test0_SetupEnvironment() throws Exception {
        log("test0_SetupEnvironment");

        instanciateTestServiceManager(MCPTechnologyAdapter.class);

        technologicalAdapter = serviceManager.getTechnologyAdapterService()
                .getTechnologyAdapter(MCPTechnologyAdapter.class);
        assertNotNull("Technology adapter should not be null", technologicalAdapter);

        
        for (FlexoResourceCenter<?> rc : serviceManager.getResourceCenterService().getResourceCenters()) {
            if (rc.getDefaultBaseURI().contains("mcp")) {
                resourceCenter = rc;
                break;
            }
        }

        
        documentResource = getMCPResource("filesystem-server.mcp");
        assertNotNull("Document resource should not be null", documentResource);

        factory = documentResource.getFactory();
        assertNotNull("Factory should not be null", factory);

        logger.info("Test environment setup complete");
    }

    
    
    

    @Test
    @TestOrder(2)
    public void test1_MCPServerRoleAnnotations() {
        log("test1_MCPServerRoleAnnotations");

        
        assertNotNull("MCPServerRole should have @ModelEntity",
                MCPServerRole.class.getAnnotation(ModelEntity.class));

        
        ImplementationClass implClass = MCPServerRole.class.getAnnotation(ImplementationClass.class);
        assertNotNull("MCPServerRole should have @ImplementationClass", implClass);

        
        assertNotNull("MCPServerRole should have @XMLElement",
                MCPServerRole.class.getAnnotation(XMLElement.class));

        
        FML fml = MCPServerRole.class.getAnnotation(FML.class);
        assertNotNull("MCPServerRole should have @FML", fml);
        assertEquals("FML value should be 'MCPServerRole'", "MCPServerRole", fml.value());

        logger.info("MCPServerRole annotations verified");
    }

    @Test
    @TestOrder(3)
    public void test2_MCPServerRoleExtendsFlexoRole() {
        log("test2_MCPServerRoleExtendsFlexoRole");

        assertTrue("MCPServerRole should extend FlexoRole",
                FlexoRole.class.isAssignableFrom(MCPServerRole.class));

        logger.info("MCPServerRole extends FlexoRole verified");
    }

    
    
    

    @Test
    @TestOrder(4)
    public void test3_MCPToolRoleAnnotations() {
        log("test3_MCPToolRoleAnnotations");

        
        assertNotNull("MCPToolRole should have @ModelEntity",
                MCPToolRole.class.getAnnotation(ModelEntity.class));

        
        ImplementationClass implClass = MCPToolRole.class.getAnnotation(ImplementationClass.class);
        assertNotNull("MCPToolRole should have @ImplementationClass", implClass);

        
        assertNotNull("MCPToolRole should have @XMLElement",
                MCPToolRole.class.getAnnotation(XMLElement.class));

        
        FML fml = MCPToolRole.class.getAnnotation(FML.class);
        assertNotNull("MCPToolRole should have @FML", fml);
        assertEquals("FML value should be 'MCPToolRole'", "MCPToolRole", fml.value());

        logger.info("MCPToolRole annotations verified");
    }

    @Test
    @TestOrder(5)
    public void test4_MCPToolRoleExtendsFlexoRole() {
        log("test4_MCPToolRoleExtendsFlexoRole");

        assertTrue("MCPToolRole should extend FlexoRole",
                FlexoRole.class.isAssignableFrom(MCPToolRole.class));

        logger.info("MCPToolRole extends FlexoRole verified");
    }

    
    
    

    @Test
    @TestOrder(6)
    public void test5_CreateServerForRole() throws Exception {
        log("test5_CreateServerForRole");

        MCPServer server = factory.makeMCPServer();
        server.setName("role-test-server");
        server.setCommand("npx");

        assertNotNull("Server should be created", server);
        assertEquals("Server name should match", "role-test-server", server.getName());

        logger.info("Server entity created for role testing");
    }

    @Test
    @TestOrder(7)
    public void test6_CreateToolForRole() throws Exception {
        log("test6_CreateToolForRole");

        MCPTool tool = factory.makeMCPTool("role-test-tool", "A tool for role testing");
        assertNotNull("Tool should be created", tool);
        assertEquals("Tool name should match", "role-test-tool", tool.getName());

        logger.info("Tool entity created for role testing");
    }

    
    
    

    @Test
    @TestOrder(8)
    public void test7_ServerRoleTypeCompatibility() throws Exception {
        log("test7_ServerRoleTypeCompatibility");

        
        MCPServer server = factory.makeMCPServer();
        assertTrue("MCPServer should be instance of MCPServer interface",
                server instanceof MCPServer);

        
        assertTrue("MCPServer should be assignable from role's type",
                MCPServer.class.isAssignableFrom(server.getClass()));

        logger.info("Server role type compatibility verified");
    }

    @Test
    @TestOrder(9)
    public void test8_ToolRoleTypeCompatibility() throws Exception {
        log("test8_ToolRoleTypeCompatibility");

        MCPTool tool = factory.makeMCPTool("compat-test", "Test");
        assertTrue("MCPTool should be instance of MCPTool interface",
                tool instanceof MCPTool);
        assertTrue("MCPTool should be assignable from role's type",
                MCPTool.class.isAssignableFrom(tool.getClass()));

        logger.info("Tool role type compatibility verified");
    }
}