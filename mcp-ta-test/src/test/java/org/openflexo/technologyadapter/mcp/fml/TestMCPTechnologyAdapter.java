

package org.openflexo.technologyadapter.mcp.fml;

import static org.junit.Assert.*;

import java.util.logging.Logger;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.openflexo.foundation.fml.FMLTechnologyAdapter;
import org.openflexo.foundation.resource.FlexoResourceCenter;
import org.openflexo.foundation.resource.FlexoResourceCenterService;
import org.openflexo.foundation.technologyadapter.TechnologyAdapterService;
import org.openflexo.ta.mcp.AbstractTestMCP;
import org.openflexo.ta.mcp.MCPTechnologyAdapter;
import org.openflexo.ta.mcp.fml.binding.MCPBindingFactory;
import org.openflexo.ta.mcp.rm.MCPServerResourceFactory;
import org.openflexo.ta.mcp.rm.MCPServerResourceRepository;
import org.openflexo.test.OrderedRunner;
import org.openflexo.test.TestOrder;


@RunWith(OrderedRunner.class)
public class TestMCPTechnologyAdapter extends AbstractTestMCP {

    private static final Logger logger = Logger.getLogger(TestMCPTechnologyAdapter.class.getPackage().getName());

    private static MCPTechnologyAdapter mcpTA;

    
    
    

    @Test
    @TestOrder(1)
    public void test0_InitializeServiceManager() {
        log("test0_InitializeServiceManager");

        instanciateTestServiceManager(MCPTechnologyAdapter.class);

        
        assertNotNull(serviceManager.getService(FlexoResourceCenterService.class));
        assertNotNull(serviceManager.getService(TechnologyAdapterService.class));

        TechnologyAdapterService taService = serviceManager.getTechnologyAdapterService();
        assertEquals(taService, serviceManager.getService(TechnologyAdapterService.class));

        
        mcpTA = taService.getTechnologyAdapter(MCPTechnologyAdapter.class);
        assertNotNull("MCP Technology Adapter should be activated", mcpTA);

        logger.info("MCP Technology Adapter successfully activated");
        logger.info("  TA Name: " + mcpTA.getName());
        logger.info("  TA Identifier: " + mcpTA.getIdentifier());
    }

    
    
    

    @Test
    @TestOrder(2)
    public void test1_AdapterProperties() {
        log("test1_AdapterProperties");

        assertEquals("Name should be 'MCP Technology'", "MCP Technology", mcpTA.getName());
        assertEquals("Identifier should be 'MCP'", "MCP", mcpTA.getIdentifier());

        logger.info("Adapter properties verified");
    }

    
    
    

    @Test
    @TestOrder(3)
    public void test2_BindingFactory() {
        log("test2_BindingFactory");

        assertNotNull("Binding factory should not be null",
                mcpTA.getTechnologyAdapterBindingFactory());
        assertTrue("Binding factory should be MCPBindingFactory",
                mcpTA.getTechnologyAdapterBindingFactory() instanceof MCPBindingFactory);

        
        assertSame("Binding factory should be a singleton",
                mcpTA.getTechnologyAdapterBindingFactory(),
                mcpTA.getTechnologyAdapterBindingFactory());

        logger.info("Binding factory verified");
    }

    
    
    

    @Test
    @TestOrder(4)
    public void test3_ResourceFactory() {
        log("test3_ResourceFactory");

        MCPServerResourceFactory factory = mcpTA.getMCPServerResourceFactory();
        assertNotNull("Resource factory should be available", factory);

        
        MCPServerResourceFactory factoryGeneric =
                mcpTA.getResourceFactory(MCPServerResourceFactory.class);
        assertNotNull("Generic accessor should work", factoryGeneric);
        assertSame("Should return same factory", factory, factoryGeneric);

        logger.info("Resource factory verified");
    }

    
    
    

    @Test
    @TestOrder(5)
    public void test4_RepositoryCreation() {
        log("test4_RepositoryCreation");

        for (FlexoResourceCenter<?> rc : serviceManager.getResourceCenterService().getResourceCenters()) {
            MCPServerResourceRepository<?> repo = mcpTA.getMCPServerResourceRepository(rc);
            assertNotNull("Repository should be created for RC: " + rc.getDefaultBaseURI(), repo);
        }

        logger.info("Repositories created for all resource centers");
    }

    @Test
    @TestOrder(6)
    public void test5_RepositoryIdempotent() {
        log("test5_RepositoryIdempotent");

        FlexoResourceCenter<?> rc = serviceManager.getResourceCenterService()
                .getResourceCenters().get(0);

        MCPServerResourceRepository<?> repo1 = mcpTA.getMCPServerResourceRepository(rc);
        MCPServerResourceRepository<?> repo2 = mcpTA.getMCPServerResourceRepository(rc);

        assertSame("Getting repository twice should return same instance", repo1, repo2);

        logger.info("Repository idempotent creation verified");
    }

    
    
    

    @Test
    @TestOrder(7)
    public void test6_FMLTACoexistence() {
        log("test6_FMLTACoexistence");

        FMLTechnologyAdapter fmlTA = serviceManager.getTechnologyAdapterService()
                .getTechnologyAdapter(FMLTechnologyAdapter.class);
        assertNotNull("FML Technology Adapter should also be available", fmlTA);

        
        assertNotSame("MCP TA should be different from FML TA", mcpTA, fmlTA);

        logger.info("FML and MCP Technology Adapters coexist");
    }

    
    
    












    
    
    

    @Test
    @TestOrder(9)
    public void test8_IsIgnorable() {
        log("test8_IsIgnorable");

        FlexoResourceCenter<?> rc = serviceManager.getResourceCenterService()
                .getResourceCenters().get(0);

        
        assertFalse("isIgnorable should return false",
                mcpTA.isIgnorable(rc, null));

        logger.info("isIgnorable behavior verified");
    }
}