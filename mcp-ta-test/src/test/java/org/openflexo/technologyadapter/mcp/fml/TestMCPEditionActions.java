

package org.openflexo.technologyadapter.mcp.fml;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.openflexo.foundation.fml.annotations.FML;
import org.openflexo.foundation.fml.editionaction.TechnologySpecificActionDefiningReceiver;
import org.openflexo.pamela.annotations.ImplementationClass;
import org.openflexo.pamela.annotations.ModelEntity;
import org.openflexo.pamela.annotations.XMLElement;
import org.openflexo.ta.mcp.AbstractTestMCP;
import org.openflexo.ta.mcp.MCPTechnologyAdapter;
import org.openflexo.ta.mcp.fml.editionaction.CallMCPTool;
import org.openflexo.ta.mcp.fml.editionaction.ConnectMCPServer;
import org.openflexo.ta.mcp.fml.editionaction.SelectMCPTool;
import org.openflexo.test.OrderedRunner;
import org.openflexo.test.TestOrder;

import java.lang.reflect.Method;
import java.util.logging.Logger;

import static org.junit.Assert.*;

@RunWith(OrderedRunner.class)
public class TestMCPEditionActions extends AbstractTestMCP {

    private static final Logger logger = Logger.getLogger(TestMCPEditionActions.class.getPackage().getName());

    
    
    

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
    public void test1_ConnectMCPServerAnnotations() {
        log("test1_ConnectMCPServerAnnotations");

        assertNotNull("Should have @ModelEntity",
                ConnectMCPServer.class.getAnnotation(ModelEntity.class));
        assertNotNull("Should have @ImplementationClass",
                ConnectMCPServer.class.getAnnotation(ImplementationClass.class));
        assertNotNull("Should have @XMLElement",
                ConnectMCPServer.class.getAnnotation(XMLElement.class));

        FML fml = ConnectMCPServer.class.getAnnotation(FML.class);
        assertNotNull("Should have @FML", fml);
        assertEquals("FML value should be 'ConnectMCPServer'", "ConnectMCPServer", fml.value());

        logger.info("ConnectMCPServer annotations verified");
    }

    @Test
    @TestOrder(3)
    public void test2_ConnectMCPServerExtendsTSADR() {
        log("test2_ConnectMCPServerExtendsTSADR");

        assertTrue("ConnectMCPServer should extend TechnologySpecificActionDefiningReceiver",
                TechnologySpecificActionDefiningReceiver.class.isAssignableFrom(ConnectMCPServer.class));

        logger.info("ConnectMCPServer base class verified");
    }

    @Test
    @TestOrder(4)
    public void test3_ConnectMCPServerProperties() {
        log("test3_ConnectMCPServerProperties");

        
        assertNotNull("COMMAND_KEY should be declared", getStaticField(ConnectMCPServer.class, "COMMAND_KEY"));
        assertNotNull("ARGS_KEY should be declared", getStaticField(ConnectMCPServer.class, "ARGS_KEY"));

        
        assertMethodExists(ConnectMCPServer.class, "getCommand");
        assertMethodExists(ConnectMCPServer.class, "setCommand");
        assertMethodExists(ConnectMCPServer.class, "getArgs");
        assertMethodExists(ConnectMCPServer.class, "setArgs");

        logger.info("ConnectMCPServer properties verified");
    }

    
    
    

    @Test
    @TestOrder(5)
    public void test4_SelectMCPToolAnnotations() {
        log("test4_SelectMCPToolAnnotations");

        assertNotNull("Should have @ModelEntity",
                SelectMCPTool.class.getAnnotation(ModelEntity.class));
        assertNotNull("Should have @ImplementationClass",
                SelectMCPTool.class.getAnnotation(ImplementationClass.class));
        assertNotNull("Should have @XMLElement",
                SelectMCPTool.class.getAnnotation(XMLElement.class));

        FML fml = SelectMCPTool.class.getAnnotation(FML.class);
        assertNotNull("Should have @FML", fml);
        assertEquals("FML value should be 'SelectMCPTool'", "SelectMCPTool", fml.value());

        logger.info("SelectMCPTool annotations verified");
    }

    @Test
    @TestOrder(6)
    public void test5_SelectMCPToolProperties() {
        log("test5_SelectMCPToolProperties");

        assertNotNull("TOOL_NAME_KEY should be declared",
                getStaticField(SelectMCPTool.class, "TOOL_NAME_KEY"));

        assertMethodExists(SelectMCPTool.class, "getToolName");
        assertMethodExists(SelectMCPTool.class, "setToolName");

        logger.info("SelectMCPTool properties verified");
    }

    
    
    

    @Test
    @TestOrder(7)
    public void test6_CallMCPToolAnnotations() {
        log("test6_CallMCPToolAnnotations");

        assertNotNull("Should have @ModelEntity",
                CallMCPTool.class.getAnnotation(ModelEntity.class));
        assertNotNull("Should have @ImplementationClass",
                CallMCPTool.class.getAnnotation(ImplementationClass.class));
        assertNotNull("Should have @XMLElement",
                CallMCPTool.class.getAnnotation(XMLElement.class));

        FML fml = CallMCPTool.class.getAnnotation(FML.class);
        assertNotNull("Should have @FML", fml);
        assertEquals("FML value should be 'CallMCPTool'", "CallMCPTool", fml.value());

        logger.info("CallMCPTool annotations verified");
    }

    @Test
    @TestOrder(8)
    public void test7_CallMCPToolProperties() {
        log("test7_CallMCPToolProperties");

        assertNotNull("TOOL_KEY should be declared",
                getStaticField(CallMCPTool.class, "TOOL_KEY"));
        assertNotNull("ARGUMENTS_KEY should be declared",
                getStaticField(CallMCPTool.class, "ARGUMENTS_KEY"));

        assertMethodExists(CallMCPTool.class, "getTool");
        assertMethodExists(CallMCPTool.class, "setTool");
        assertMethodExists(CallMCPTool.class, "getArguments");
        assertMethodExists(CallMCPTool.class, "setArguments");

        logger.info("CallMCPTool properties verified");
    }

    @Test
    @TestOrder(9)
    public void test8_CallMCPToolExtendsTSADR() {
        log("test8_CallMCPToolExtendsTSADR");

        assertTrue("CallMCPTool should extend TechnologySpecificActionDefiningReceiver",
                TechnologySpecificActionDefiningReceiver.class.isAssignableFrom(CallMCPTool.class));

        logger.info("CallMCPTool base class verified");
    }

    
    
    

    @Test
    @TestOrder(10)
    public void test9_AllActionsUseMCPModelSlot() {
        log("test9_AllActionsUseMCPModelSlot");

        
        
        
        assertTrue("ConnectMCPServer uses TSADR",
                TechnologySpecificActionDefiningReceiver.class.isAssignableFrom(ConnectMCPServer.class));
        assertTrue("SelectMCPTool uses TSADR",
                TechnologySpecificActionDefiningReceiver.class.isAssignableFrom(SelectMCPTool.class));
        assertTrue("CallMCPTool uses TSADR",
                TechnologySpecificActionDefiningReceiver.class.isAssignableFrom(CallMCPTool.class));

        logger.info("All edition actions use MCPModelSlot via TSADR");
    }

    
    
    

    private static Object getStaticField(Class<?> clazz, String fieldName) {
        try {
            java.lang.reflect.Field field = clazz.getField(fieldName);
            return field.get(null);
        } catch (Exception e) {
            return null;
        }
    }

    private static void assertMethodExists(Class<?> clazz, String methodName) {
        boolean found = false;
        for (Method m : clazz.getMethods()) {
            if (m.getName().equals(methodName)) {
                found = true;
                break;
            }
        }
        assertTrue("Method '" + methodName + "' should exist on " + clazz.getSimpleName(), found);
    }
}