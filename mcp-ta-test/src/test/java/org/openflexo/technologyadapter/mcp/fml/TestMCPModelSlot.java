
package org.openflexo.technologyadapter.mcp.fml;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.openflexo.foundation.fml.annotations.DeclareActorReferences;
import org.openflexo.foundation.fml.annotations.DeclareEditionActions;
import org.openflexo.foundation.fml.annotations.DeclareFetchRequests;
import org.openflexo.foundation.fml.annotations.DeclareFlexoRoles;
import org.openflexo.ta.mcp.AbstractTestMCP;
import org.openflexo.ta.mcp.MCPTechnologyAdapter;
import org.openflexo.ta.mcp.fml.MCPActorReference;
import org.openflexo.ta.mcp.MCPModelSlot;
import org.openflexo.ta.mcp.fml.editionaction.CallMCPTool;
import org.openflexo.ta.mcp.fml.editionaction.ConnectMCPServer;
import org.openflexo.ta.mcp.fml.editionaction.SelectMCPTool;
import org.openflexo.ta.mcp.fml.role.MCPServerRole;
import org.openflexo.ta.mcp.fml.role.MCPToolRole;
import org.openflexo.test.OrderedRunner;
import org.openflexo.test.TestOrder;

import java.util.logging.Logger;

import static org.junit.Assert.*;


@RunWith(OrderedRunner.class)
public class TestMCPModelSlot extends AbstractTestMCP {

    private static final Logger logger = Logger.getLogger(TestMCPModelSlot.class.getPackage().getName());

    
    
    

    @Test
    @TestOrder(1)
    public void test0_SetupEnvironment() {
        log("test0_SetupEnvironment");
        instanciateTestServiceManager(MCPTechnologyAdapter.class);
        assertNotNull(serviceManager);
        logger.info("Setup complete");
    }

    
    
    

    @Test
    @TestOrder(2)
    public void test1_DeclareActorReferencesAnnotation() {
        log("test1_DeclareActorReferencesAnnotation");

        DeclareActorReferences annotation = MCPModelSlot.class.getAnnotation(DeclareActorReferences.class);
        assertNotNull("@DeclareActorReferences should be present", annotation);

        Class<?>[] actorRefs = annotation.value();
        assertEquals("Should declare 1 actor reference type", 1, actorRefs.length);
        assertEquals("Should declare MCPActorReference", MCPActorReference.class, actorRefs[0]);

        logger.info("@DeclareActorReferences verified");
    }

    @Test
    @TestOrder(3)
    public void test2_DeclareFlexoRolesAnnotation() {
        log("test2_DeclareFlexoRolesAnnotation");

        DeclareFlexoRoles annotation = MCPModelSlot.class.getAnnotation(DeclareFlexoRoles.class);
        assertNotNull("@DeclareFlexoRoles should be present", annotation);

        Class<?>[] roles = annotation.value();
        assertEquals("Should declare 2 roles", 2, roles.length);

        boolean hasMCPServerRole = false;
        boolean hasMCPToolRole = false;
        for (Class<?> role : roles) {
            if (role == MCPServerRole.class) hasMCPServerRole = true;
            if (role == MCPToolRole.class) hasMCPToolRole = true;
        }
        assertTrue("Should declare MCPServerRole", hasMCPServerRole);
        assertTrue("Should declare MCPToolRole", hasMCPToolRole);

        logger.info("@DeclareFlexoRoles verified");
    }

    @Test
    @TestOrder(4)
    public void test3_DeclareEditionActionsAnnotation() {
        log("test3_DeclareEditionActionsAnnotation");

        DeclareEditionActions annotation = MCPModelSlot.class.getAnnotation(DeclareEditionActions.class);
        assertNotNull("@DeclareEditionActions should be present", annotation);

        Class<?>[] actions = annotation.value();
        assertEquals("Should declare 3 edition actions", 3, actions.length);

        boolean hasConnect = false;
        boolean hasSelectTool = false;
        boolean hasCallTool = false;
        for (Class<?> action : actions) {
            if (action == ConnectMCPServer.class) hasConnect = true;
            if (action == SelectMCPTool.class) hasSelectTool = true;
            if (action == CallMCPTool.class) hasCallTool = true;
        }
        assertTrue("Should declare ConnectMCPServer", hasConnect);
        assertTrue("Should declare SelectMCPTool", hasSelectTool);
        assertTrue("Should declare CallMCPTool", hasCallTool);

        logger.info("@DeclareEditionActions verified");
    }

    @Test
    @TestOrder(5)
    public void test4_DeclareFetchRequestsAnnotation() {
        log("test4_DeclareFetchRequestsAnnotation");

        DeclareFetchRequests annotation = MCPModelSlot.class.getAnnotation(DeclareFetchRequests.class);
        assertNotNull("@DeclareFetchRequests should be present", annotation);

        Class<?>[] fetchRequests = annotation.value();
        // SelectMCPTool is an edition action (it connects to the server and lists its tools), not a fetch request
        assertEquals("Should declare no fetch request", 0, fetchRequests.length);

        logger.info("@DeclareFetchRequests verified");
    }

    
    
    

    @Test
    @TestOrder(6)
    public void test5_ModelSlotIsForMCPServer() {
        log("test5_ModelSlotIsForMCPServer");

        
        
        assertTrue("MCPModelSlot should be assignable from FreeModelSlot",
                org.openflexo.foundation.technologyadapter.FreeModelSlot.class
                        .isAssignableFrom(MCPModelSlot.class));

        logger.info("Model slot type verified");
    }

    
    
    

    @Test
    @TestOrder(7)
    public void test6_ModelEntityAnnotation() {
        log("test6_ModelEntityAnnotation");

        assertNotNull("MCPModelSlot should have @ModelEntity",
                MCPModelSlot.class.getAnnotation(
                        org.openflexo.pamela.annotations.ModelEntity.class));

        logger.info("@ModelEntity verified");
    }

    
    
    

    @Test
    @TestOrder(8)
    public void test7_FMLAnnotation() {
        log("test7_FMLAnnotation");

        org.openflexo.foundation.fml.annotations.FML fmlAnnotation =
                MCPModelSlot.class.getAnnotation(
                        org.openflexo.foundation.fml.annotations.FML.class);
        assertNotNull("MCPModelSlot should have @FML", fmlAnnotation);
        assertEquals("FML value should be 'MCPModelSlot'", "MCPModelSlot", fmlAnnotation.value());

        logger.info("@FML annotation verified");
    }
}