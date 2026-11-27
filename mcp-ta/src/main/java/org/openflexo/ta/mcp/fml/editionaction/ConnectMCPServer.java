package org.openflexo.ta.mcp.fml.editionaction;

import java.lang.reflect.Type;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.openflexo.connie.DataBinding;
import org.openflexo.foundation.fml.annotations.FML;
import org.openflexo.foundation.fml.annotations.FMLAttribute;
import org.openflexo.foundation.fml.editionaction.TechnologySpecificActionDefiningReceiver;
import org.openflexo.foundation.fml.rt.error.FMLEvaluation;
import org.openflexo.foundation.fml.rt.error.FMLExecutionException;
import org.openflexo.foundation.fml.rt.error.FMLNullReferenceError;
import org.openflexo.foundation.fml.rt.error.FMLTechnologyError;
import org.openflexo.foundation.fml.rt.error.FMLInternalError;
import org.openflexo.foundation.fml.rt.RunTimeEvaluationContext;
import org.openflexo.pamela.annotations.Getter;
import org.openflexo.pamela.annotations.ImplementationClass;
import org.openflexo.pamela.annotations.ModelEntity;
import org.openflexo.pamela.annotations.PropertyIdentifier;
import org.openflexo.pamela.annotations.Setter;
import org.openflexo.pamela.annotations.XMLAttribute;
import org.openflexo.pamela.annotations.XMLElement;
import org.openflexo.ta.mcp. MCPModelSlot;
import org.openflexo.ta.mcp.model.MCPEnvVar;
import org.openflexo.ta.mcp.model.MCPModelFactory;
import org.openflexo.ta.mcp.model.MCPServer;


@ModelEntity
@ImplementationClass(ConnectMCPServer.ConnectMCPServerImpl.class)
@XMLElement
@FML("ConnectMCPServer")
public interface ConnectMCPServer
        extends TechnologySpecificActionDefiningReceiver<MCPModelSlot, MCPServer, MCPServer> {

    @PropertyIdentifier(type = DataBinding.class)
    String COMMAND_KEY = "command";

    @PropertyIdentifier(type = DataBinding.class)
    String ARGS_KEY = "args";

    @Getter(value = COMMAND_KEY)
    @XMLAttribute
    @FMLAttribute(value = COMMAND_KEY)
    DataBinding<String> getCommand();

    @Setter(COMMAND_KEY)
    void setCommand(DataBinding<String> command);

    @Getter(value = ARGS_KEY)
    @XMLAttribute
    @FMLAttribute(value = ARGS_KEY)
    DataBinding<String> getArgs();

    @Setter(ARGS_KEY)
    void setArgs(DataBinding<String> args);

    @PropertyIdentifier(type = DataBinding.class)
    String ENV_VARS_KEY = "envVars";

    @Getter(value = ENV_VARS_KEY)
    @XMLAttribute
    @FMLAttribute(value = ENV_VARS_KEY)
    DataBinding<String> getEnvVars();

    @Setter(ENV_VARS_KEY)
    void setEnvVars(DataBinding<String> envVars);

    public static abstract class ConnectMCPServerImpl
            extends TechnologySpecificActionDefiningReceiverImpl<MCPModelSlot, MCPServer, MCPServer>
            implements ConnectMCPServer {

        private static final Logger logger = Logger.getLogger(ConnectMCPServer.class.getPackage().getName());

        @Override
        public Type getAssignableType() {
            return MCPServer.class;
        }

        @Override
        public MCPServer execute(RunTimeEvaluationContext evaluationContext) throws FMLExecutionException {
            String command = FMLEvaluation.evaluate(getCommand(), evaluationContext, this);
            String argsStr = FMLEvaluation.evaluate(getArgs(), evaluationContext, this);
            if (command == null || command.isEmpty()) {
                throw new FMLNullReferenceError("Connecting to an MCP server requires its command");
            }

            MCPModelFactory factory;
            try {
                factory = new MCPModelFactory(null, null);
            } catch (Exception e) {
                throw new FMLInternalError("Cannot build the MCP model factory", e);
            }
            MCPServer server = factory.makeMCPServer();
            server.setName(command);
            server.setCommand(command);
            if (argsStr != null && !argsStr.isEmpty()) {
                for (String arg : argsStr.split(",")) {
                    server.addToArgs(arg.trim());
                }
            }

            String envVarsStr = FMLEvaluation.evaluate(getEnvVars(), evaluationContext, this);
            if (envVarsStr != null && !envVarsStr.isEmpty()) {
                for (String pair : envVarsStr.split(",")) {
                    String[] kv = pair.split("=", 2);
                    if (kv.length == 2) {
                        server.addToEnvVars(factory.makeMCPEnvVar(kv[0].trim(), kv[1].trim()));
                    }
                }
            }

            if (logger.isLoggable(Level.INFO)) {
                logger.info("Connecting to MCP server: " + command + " " + argsStr);
            }
            try {
                server.start();
            } catch (Exception e) {
                throw new FMLTechnologyError("Cannot connect to the MCP server " + command + ": " + e.getMessage(), e);
            }
            return server;
        }
    }
}