/*
 * Copyright (c) 2024, OpenFlexo
 */

package org.openflexo.technologyadapter.mcp.fml;

import static org.junit.Assert.*;

import java.util.logging.Logger;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.openflexo.foundation.fml.annotations.FML;
import org.openflexo.foundation.fml.rt.ActorReference;
import org.openflexo.pamela.annotations.ImplementationClass;
import org.openflexo.pamela.annotations.ModelEntity;
import org.openflexo.pamela.annotations.XMLElement;
import org.openflexo.ta.mcp.AbstractTestMCP;
import org.openflexo.ta.mcp.MCPTechnologyAdapter;
import org.openflexo.ta.mcp.fml.MCPActorReference;
import org.openflexo.ta.mcp.model.MCPObject;
import org.openflexo.test.OrderedRunner;
import org.openflexo.test.TestOrder;


@RunWith(OrderedRunner.class)
public class TestMCPActorReference extends AbstractTestMCP {

    private static final Logger logger = Logger.getLogger(TestMCPActorReference.class.getPackage().getName());

    
    
    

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
    public void test1_ModelEntityAnnotation() {
        log("test1_ModelEntityAnnotation");

        assertNotNull("MCPActorReference should have @ModelEntity",
                MCPActorReference.class.getAnnotation(ModelEntity.class));

        logger.info("@ModelEntity verified");
    }

    @Test
    @TestOrder(3)
    public void test2_ImplementationClassAnnotation() {
        log("test2_ImplementationClassAnnotation");

        ImplementationClass impl = MCPActorReference.class.getAnnotation(ImplementationClass.class);
        assertNotNull("Should have @ImplementationClass", impl);

        logger.info("@ImplementationClass verified");
    }

    @Test
    @TestOrder(4)
    public void test3_XMLElementAnnotation() {
        log("test3_XMLElementAnnotation");

        assertNotNull("Should have @XMLElement",
                MCPActorReference.class.getAnnotation(XMLElement.class));

        logger.info("@XMLElement verified");
    }

    
    
    

    @Test
    @TestOrder(5)
    public void test4_FMLAnnotation() {
        log("test4_FMLAnnotation");

        FML fml = MCPActorReference.class.getAnnotation(FML.class);
        assertNotNull("Should have @FML", fml);
        assertEquals("FML value should be 'MCPActorReference'", "MCPActorReference", fml.value());

        logger.info("@FML annotation verified");
    }

    
    
    

    @Test
    @TestOrder(6)
    public void test5_ExtendsActorReference() {
        log("test5_ExtendsActorReference");

        assertTrue("MCPActorReference should extend ActorReference",
                ActorReference.class.isAssignableFrom(MCPActorReference.class));

        logger.info("ActorReference inheritance verified");
    }

    
    
    

    @Test
    @TestOrder(7)
    public void test6_ObjectURIPropertyExists() {
        log("test6_ObjectURIPropertyExists");

        
        Object uriKey = getStaticField(MCPActorReference.class, "OBJECT_URI_KEY");
        assertNotNull("OBJECT_URI_KEY should be declared", uriKey);
        assertTrue("OBJECT_URI_KEY should be a String", uriKey instanceof String);

        logger.info("OBJECT_URI_KEY verified: " + uriKey);
    }

    @Test
    @TestOrder(8)
    public void test7_GetterSetterMethods() {
        log("test7_GetterSetterMethods");

        assertMethodExists(MCPActorReference.class, "getObjectURI");
        assertMethodExists(MCPActorReference.class, "setObjectURI");

        logger.info("Getter/setter methods verified");
    }

    
    
    

    @Test
    @TestOrder(9)
    public void test8_GenericTypeParameter() {
        log("test8_GenericTypeParameter");

        
        
        java.lang.reflect.TypeVariable<?>[] typeParams = MCPActorReference.class.getTypeParameters();
        assertEquals("Should have 1 type parameter", 1, typeParams.length);

        java.lang.reflect.Type[] bounds = typeParams[0].getBounds();
        assertTrue("Type parameter should be bounded by MCPObject",
                bounds.length > 0);

        
        boolean boundByMCPObject = false;
        for (java.lang.reflect.Type bound : bounds) {
            if (bound == MCPObject.class) {
                boundByMCPObject = true;
                break;
            }
        }
        assertTrue("Type parameter should be bounded by MCPObject", boundByMCPObject);

        logger.info("Generic type parameter verified: <T extends MCPObject>");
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
        for (java.lang.reflect.Method m : clazz.getMethods()) {
            if (m.getName().equals(methodName)) {
                found = true;
                break;
            }
        }
        assertTrue("Method '" + methodName + "' should exist on " + clazz.getSimpleName(), found);
    }
}