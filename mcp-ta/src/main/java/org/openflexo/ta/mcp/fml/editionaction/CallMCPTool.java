package org.openflexo.ta.mcp.fml.editionaction;

import java.lang.reflect.Type;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.openflexo.connie.DataBinding;
import org.openflexo.foundation.fml.annotations.FML;
import org.openflexo.foundation.fml.annotations.FMLAttribute;
import org.openflexo.foundation.fml.editionaction.TechnologySpecificActionDefiningReceiver;
import org.openflexo.foundation.fml.rt.error.FMLEvaluation;
import org.openflexo.foundation.fml.rt.error.FMLExecutionException;
import org.openflexo.foundation.fml.rt.error.FMLNullReferenceError;
import org.openflexo.foundation.fml.rt.error.FMLTechnologyError;
import org.openflexo.foundation.fml.rt.RunTimeEvaluationContext;
import org.openflexo.mcp.client.MCPClient;
import org.openflexo.pamela.annotations.Getter;
import org.openflexo.pamela.annotations.ImplementationClass;
import org.openflexo.pamela.annotations.ModelEntity;
import org.openflexo.pamela.annotations.PropertyIdentifier;
import org.openflexo.pamela.annotations.Setter;
import org.openflexo.pamela.annotations.XMLAttribute;
import org.openflexo.pamela.annotations.XMLElement;
import org.openflexo.ta.mcp.MCPModelSlot;
import org.openflexo.ta.mcp.model.MCPServer;
import org.openflexo.ta.mcp.model.MCPTool;


@ModelEntity
@ImplementationClass(CallMCPTool.CallMCPToolImpl.class)
@XMLElement
@FML("CallMCPTool")
public interface CallMCPTool
        extends TechnologySpecificActionDefiningReceiver<MCPModelSlot, MCPServer, String> {

    @PropertyIdentifier(type = DataBinding.class)
    String TOOL_KEY = "tool";

    @PropertyIdentifier(type = DataBinding.class)
    String ARGUMENTS_KEY = "arguments";

    @Getter(value = TOOL_KEY)
    @XMLAttribute
    @FMLAttribute(value = TOOL_KEY)
    DataBinding<MCPTool> getTool();

    @Setter(TOOL_KEY)
    void setTool(DataBinding<MCPTool> tool);

    @Getter(value = ARGUMENTS_KEY)
    @XMLAttribute
    @FMLAttribute(value = ARGUMENTS_KEY)
    DataBinding<String> getArguments();

    @Setter(ARGUMENTS_KEY)
    void setArguments(DataBinding<String> arguments);

    public static abstract class CallMCPToolImpl
            extends TechnologySpecificActionDefiningReceiverImpl<MCPModelSlot, MCPServer, String>
            implements CallMCPTool {

        private static final Logger logger = Logger.getLogger(CallMCPTool.class.getPackage().getName());

        @Override
        public Type getAssignableType() {
            return String.class;
        }

        @Override
        public String execute(RunTimeEvaluationContext evaluationContext) throws FMLExecutionException {
            MCPServer server = getReceiver(evaluationContext);
            if (server == null) {
                throw new FMLNullReferenceError("Cannot call a tool of a null MCP server");
            }
            MCPTool tool = FMLEvaluation.evaluate(getTool(), evaluationContext, this);
            if (tool == null) {
                throw new FMLNullReferenceError("Calling an MCP tool requires the tool");
            }
            String argsJson = FMLEvaluation.evaluate(getArguments(), evaluationContext, this);
            if (argsJson == null || argsJson.trim().isEmpty()) {
                argsJson = "{}";
            }
            String unescapedArgsJson = argsJson.replace("\\\"", "\"").replace("\\\\", "\\");
            JsonObject arguments = parseJsonArguments(tool, unescapedArgsJson);

            JsonElement result;
            try {
                if (!server.isStarted()) {
                    server.start();
                }
                MCPClient client = server.getClient();
                if (client == null) {
                    throw new FMLTechnologyError("No client for the MCP server " + server.getName() + " after its connection");
                }
                result = client.callTool(tool.getName(), arguments);
            } catch (FMLExecutionException e) {
                throw e;
            } catch (Exception e) {
                throw new FMLTechnologyError("Calling the MCP tool " + tool.getName() + " failed: " + e.getMessage(), e);
            }
            return result != null ? extractTextContent(result) : null;
        }


        private JsonObject parseJsonArguments(MCPTool tool, String json) throws FMLTechnologyError {
            if (json == null || json.trim().isEmpty() || json.trim().equals("{}")) {
                return new JsonObject();
            }
            JsonElement element;
            try {
                element = JsonParser.parseString(json);
            } catch (Exception e) {
                throw new FMLTechnologyError("The arguments of the MCP tool " + tool.getName() + " are not valid JSON: " + json, e);
            }
            if (!element.isJsonObject()) {
                throw new FMLTechnologyError("The arguments of the MCP tool " + tool.getName() + " are not a JSON object: " + json);
            }
            return element.getAsJsonObject();
        }


        private String extractTextContent(JsonElement result) {
            try {
                if (result.isJsonObject()) {
                    JsonObject resultObj = result.getAsJsonObject();

                     if (resultObj.has("content") && resultObj.get("content").isJsonArray()) {
                        StringBuilder sb = new StringBuilder();
                        for (JsonElement contentItem : resultObj.getAsJsonArray("content")) {
                            if (contentItem.isJsonObject()) {
                                JsonObject item = contentItem.getAsJsonObject();
                                if (item.has("text")) {
                                    if (sb.length() > 0) {
                                        sb.append("\n");
                                    }
                                    sb.append(item.get("text").getAsString());
                                }
                            }
                        }
                        if (sb.length() > 0) {
                            return sb.toString();
                        }
                    }
                }
            } catch (Exception e) {
                if (logger.isLoggable(Level.FINE)) {
                    logger.fine("Could not extract structured text, using toString(): " + e.getMessage());
                }
            }

             return result.toString();
        }
    }
}