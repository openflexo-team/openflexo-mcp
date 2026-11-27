

package org.openflexo.technologyadapter.mcp.integration;

import static org.junit.Assert.*;
import static org.junit.Assume.*;

import java.util.List;
import java.util.logging.Logger;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.openflexo.mcp.client.MCPClient;
import org.openflexo.mcp.client.MCPClientFactory;
import org.openflexo.mcp.model.Tool;
import org.openflexo.ta.mcp.AbstractTestMCP;
import org.openflexo.ta.mcp.MCPTechnologyAdapter;
import org.openflexo.ta.mcp.model.MCPModelFactory;
import org.openflexo.ta.mcp.model.MCPServer;
import org.openflexo.ta.mcp.model.MCPTool;
import org.openflexo.ta.mcp.rm.MCPServerResource;
import org.openflexo.test.OrderedRunner;
import org.openflexo.test.TestOrder;

@RunWith(OrderedRunner.class)
public class TestMCPEndToEnd extends AbstractTestMCP {

    private static final Logger logger = Logger.getLogger(TestMCPEndToEnd.class.getPackage().getName());

    // Shared state across ordered tests — mirrors what FML roles hold in a FlexoConceptInstance
    private static MCPServer serverModel;   // MCPServerRole equivalent
    private static MCPClient liveClient;    // the live MCP protocol connection
    private static MCPTool   readTool;      // MCPToolRole equivalent
    private static MCPTool   listTool;      // MCPToolRole equivalent
    private static String    lastResult;    // last CallMCPTool result

    // =========================================================================
    // TEST 1 — Service manager (required OpenFlexo bootstrap)
    // =========================================================================

    @Test
    @TestOrder(1)
    public void test01_SetupServiceManager() {
        logTestSection("SETUP: Service Manager");
        instanciateTestServiceManager(MCPTechnologyAdapter.class);
        assertNotNull("Service manager should be initialized", serviceManager);
        logger.info("Service manager ready");
    }

    // =========================================================================
    // TEST 2 — Environment gate: can we actually launch npx as a subprocess?
    //
    // NOTE: isCommandAvailable("npx") returning true is not enough on Windows.
    // `where npx` finds npx.cmd, but only `cmd /c npx` actually runs it.
    // After the StdioTransport fix (wraps with cmd /c on Windows), this probe
    // tests the real execution path, not just PATH presence.
    // =========================================================================

    @Test
    @TestOrder(2)
    public void test02_CheckEnvironment() {
        logTestSection("SETUP: Environment Check");

        boolean npxRunnable = isNpxRunnable();
        logger.info("npx runnable as subprocess: " + npxRunnable);
        logger.info("OS: " + System.getProperty("os.name"));

        assumeTrue(
                "Skipping live MCP tests — npx cannot be launched as a subprocess. " +
                        "Ensure Node.js is installed and StdioTransport uses cmd /c on Windows.",
                npxRunnable
        );

        logger.info("Environment OK — live tests will run");
    }

    // =========================================================================
    // TEST 3 — Load MCPServer from .mcp resource (PAMELA layer)
    //
    // FML equivalent: MCPModelSlot bound to filesystem-server.mcp at VM creation time.
    // =========================================================================

    @Test
    @TestOrder(3)
    public void test03_LoadServerResource() throws Exception {
        logTestSection("STEP 1: Load MCPServer from .mcp resource");

        serverModel = getMCPServer("filesystem-server.mcp");
        assertNotNull("Filesystem server should load from .mcp resource", serverModel);

        assertEquals("Server name should match", "filesystem-server", serverModel.getName());
        assertEquals("Command should be npx", "npx", serverModel.getCommand());
        assertNotNull("Server should have args", serverModel.getArgs());
        assertFalse("Server should have args", serverModel.getArgs().isEmpty());
        assertNotNull("Server should have resource back-reference", serverModel.getResource());
        assertTrue("Resource should be MCPServerResource",
                serverModel.getResource() instanceof MCPServerResource);

        // Not connected yet — resource was just deserialized from JSON
        assertFalse("Server should not be connected after load", serverModel.isStarted());
        assertNull("Client should be null before connect", serverModel.getClient());

        logger.info("Loaded server: " + serverModel.getName());
        logger.info("  Command: " + serverModel.getCommand());
        logger.info("  Args: " + serverModel.getArgs());
        logger.info("  Static tools from .mcp: " + serverModel.getTools().size());
    }

    // =========================================================================
    // TEST 4 — Connect + initialize live server (ConnectMCPServer action logic)
    //
    // FML equivalent:
    //   server = MCP::ConnectMCPServer(command="npx", args="-y,...")
    //
    // Key: connect() alone is not enough — initialize() MUST be called before
    // any tool operation. This is the gap currently in MCPServer.connect().
    // Here we call both explicitly to validate the full protocol handshake.
    // =========================================================================

    @Test
    @TestOrder(4)
    public void test04_ConnectAndInitialize() throws Exception {
        logTestSection("STEP 2: Connect + initialize live MCP server");

        assumeNotNull("Server must be loaded first", serverModel);

        // Build the command array from the .mcp config
        List<String> args = serverModel.getArgs();
        String[] fullCommand = new String[1 + args.size()];
        fullCommand[0] = serverModel.getCommand();
        for (int i = 0; i < args.size(); i++) {
            fullCommand[i + 1] = args.get(i);
        }

        logger.info("Spawning: " + String.join(" ", fullCommand));

        // After StdioTransport fix, this correctly uses cmd /c npx ... on Windows
        liveClient = MCPClientFactory.createStdioClient(fullCommand);

        // Step 1: start process
        liveClient.connect();
        assertTrue("Client should be connected after connect()", liveClient.isConnected());

        // Step 2: MCP protocol handshake — REQUIRED before listTools() or callTool()
        // This is the missing call in MCPServer.connect() — see test10 for the fix.
        liveClient.initialize("OpenFlexo-MCP-Test", "1.0.0");

        logger.info("Connected and initialized");
        logger.info("Server capabilities: " + liveClient.getServerCapabilities());
     //   logger.info("Supports tools: " + liveClient.getServerCapabilities().isSupportsTools());
    }

    // =========================================================================
    // TEST 5 — List and select tools (SelectMCPTool fetch logic)
    //
    // FML equivalent:
    //   readTool = MCP ::SelectMCPTool(toolName = "read_file") in server
    //   listTool = MCP::SelectMCPTool(toolName = "list_directory") in server
    //
    // FIXED assumption: check client != null AND connected — not just non-null.
    // (MCPClientFactory.createStdioClient() sets client before connect() runs,
    //  so assumeNotNull(client) would pass even when connect() failed.)
    // =========================================================================

    @Test
    @TestOrder(5)
    public void test05_SelectTools() throws Exception {
        logTestSection("STEP 3: SelectMCPTool — list and pick tools from live server");

        // Guard: require a live, initialized connection — not just a non-null reference
        assumeTrue(
                "Client must be connected and initialized (test04 must have passed)",
                liveClient != null && liveClient.isConnected()
        );
        assumeNotNull("serverModel must be loaded", serverModel);

        // Query the live server — same as SelectMCPTool.execute() calling client.listTools()
        List<Tool> liveTools = liveClient.listTools();

        assertNotNull("Tool list should not be null", liveTools);
        assertFalse("Server should expose at least one tool", liveTools.isEmpty());

        logger.info("Live server exposes " + liveTools.size() + " tools:");
        for (Tool t : liveTools) {
            logger.info("  - " + t.getName() + ": " + t.getDescription());
        }

        // Wrap matching tools as MCPTool PAMELA entities — same as SelectMCPTool.execute()
        MCPModelFactory factory = ((MCPServerResource) serverModel.getResource()).getFactory();

        for (Tool t : liveTools) {
            if ("read_file".equals(t.getName())) {
                readTool = factory.makeMCPTool(t.getName(), t.getDescription());
                readTool.setServer(serverModel);
                serverModel.addToTools(readTool);
            }
            if ("list_directory".equals(t.getName())) {
                listTool = factory.makeMCPTool(t.getName(), t.getDescription());
                listTool.setServer(serverModel);
                serverModel.addToTools(listTool);
            }
        }

        // At least one usable tool must be found
        assertTrue(
                "Should find at least one of: read_file, list_directory",
                readTool != null || listTool != null
        );

        if (readTool != null) {
            assertEquals("read_file", readTool.getName());
            assertNotNull("readTool.getServer() should point back to server", readTool.getServer());
            logger.info("read_file tool selected as MCPTool PAMELA entity");
        }
        if (listTool != null) {
            assertEquals("list_directory", listTool.getName());
            logger.info("list_directory tool selected as MCPTool PAMELA entity");
        }
    }

    // =========================================================================
    // TEST 6 — Call list_directory (CallMCPTool action logic)
    //
    // FML equivalent:
    //   result = MCP :: CallMCPTool(tool=listTool, arguments='{"path":"/tmp"}') in server
    // =========================================================================

    @Test
    @TestOrder(6)
    public void test06_CallListDirectory() throws Exception {
        logTestSection("STEP 4: CallMCPTool — list_directory");

        assumeTrue("Client must be connected", liveClient != null && liveClient.isConnected());
        assumeNotNull("listTool must have been selected", listTool);

        JsonObject arguments = new JsonObject();
        arguments.addProperty("path", "C:\\Users\\hayaoumo\\another_dev\\openflexo-mcp\\mcp-test-environment\\test-files\\test-subdir");

        logger.info("Calling: " + listTool.getName() + " args=" + arguments);

        JsonElement rawResult = liveClient.callTool(listTool.getName(), arguments);

        assertNotNull("Tool result should not be null", rawResult);

        lastResult = extractTextContent(rawResult);
        assertNotNull("Extracted text should not be null", lastResult);
        assertFalse("Result should not be empty", lastResult.trim().isEmpty());

        logger.info("list_directory result:");
        logger.info(lastResult);
    }

    // =========================================================================
    // TEST 7 — Call read_file (CallMCPTool action logic, second tool)
    //
    // FML equivalent:
    //   content =  MCP :: CallMCPTool(tool=readTool, arguments='{"path":"/tmp"}') in server ;
    // =========================================================================

    @Test
    @TestOrder(7)
    public void test07_CallReadFile() throws Exception {
        logTestSection("STEP 5: CallMCPTool — read_file");

        assumeTrue("Client must be connected", liveClient != null && liveClient.isConnected());
        assumeNotNull("readTool must have been selected", readTool);

        JsonObject arguments = new JsonObject();
        arguments.addProperty("path", "C:\\Users\\hayaoumo\\another_dev\\openflexo-mcp\\mcp-test-environment\\test-files\\test-subdir\\nested-file.txt");

        logger.info("Calling: " + readTool.getName() + " args=" + arguments);

        JsonElement rawResult = liveClient.callTool(readTool.getName(), arguments);

        assertNotNull("read_file result should not be null", rawResult);

        String text = extractTextContent(rawResult);
        assertNotNull("Extracted text should not be null", text);
        assertFalse("Result should not be empty", text.trim().isEmpty());

        logger.info("read_file result:");
        logger.info(text);
    }

    // =========================================================================
    // TEST 8 — Verify PAMELA object graph integrity (actor reference basis)
    //
    // This is what MCPActorReference.getModellingElement() relies on:
    // URI identity must be stable and bidirectional links must hold.
    // =========================================================================

    @Test
    @TestOrder(8)
    public void test08_VerifyPamelaObjectGraph() {
        logTestSection("STEP 6: Verify PAMELA object graph integrity");

        assumeNotNull("serverModel must exist", serverModel);

        if (readTool != null) {
            assertSame("readTool.getServer() must be the same MCPServer instance",
                    serverModel, readTool.getServer());
            assertNotNull("readTool URI must not be null", readTool.getURI());
            assertTrue("readTool URI should contain tool name",
                    readTool.getURI().contains("read_file"));
            assertTrue("readTool URI should contain server name",
                    readTool.getURI().contains(serverModel.getName()));
        }

        if (listTool != null) {
            assertSame("listTool.getServer() must be the same MCPServer instance",
                    serverModel, listTool.getServer());
        }

        // Resource back-reference must survive tool calls
        assertNotNull("server.getResource() must still be set after tool calls",
                serverModel.getResource());

        String serverURI = serverModel.getURI();
        assertNotNull("Server URI must not be null", serverURI);

        logger.info("PAMELA graph OK:");
        logger.info("  server URI    = " + serverURI);
        if (readTool != null) logger.info("  readTool URI  = " + readTool.getURI());
        if (listTool != null) logger.info("  listTool URI  = " + listTool.getURI());
    }

    // =========================================================================
    // TEST 9 — Disconnect cleanly
    // =========================================================================

    @Test
    @TestOrder(9)
    public void test09_Disconnect() throws Exception {
        logTestSection("STEP 7: Disconnect");

        if (liveClient != null && liveClient.isConnected()) {
            liveClient.disconnect();
            assertFalse("Client should be disconnected", liveClient.isConnected());
            logger.info("Disconnected cleanly");
        } else {
            logger.info("Client was not connected — nothing to disconnect");
        }
    }

    // =========================================================================
    // TEST 10 — Document the MCPServer.connect() gap
    //
    // This is the remaining fix needed in MCPServerImpl before ConnectMCPServer
    // edition action works fully end-to-end in FML. After the StdioTransport fix,
    // spawning the process works. But MCPServer.connect() still doesn't call
    // initialize(), so SelectMCPTool and CallMCPTool will get "Client not initialized".
    //
    // The fix is ONE LINE in MCPServerImpl.connect():
    //   client.connect();
    //   client.initialize("OpenFlexo", "1.0.0");  // ← add this
    //   setConnected(true);
    // =========================================================================

    @Test
    @TestOrder(10)
    public void test10_DocumentMCPServerConnectGap() throws Exception {
        logTestSection("BONUS: Document MCPServer.connect() initialize() gap");

        assumeTrue("Requires runnable npx", isNpxRunnable());

        MCPModelFactory factory = new MCPModelFactory(null, null);
        MCPServer transientServer = factory.makeMCPServer();
        transientServer.setName("transient-filesystem");
        transientServer.setCommand("npx");
        transientServer.addToArgs("-y");
        transientServer.addToArgs("@modelcontextprotocol/server-filesystem");
        transientServer.addToArgs("/tmp");

        assertNull("Transient server should have no resource", transientServer.getResource());
        assertFalse("Should not be connected yet", transientServer.isStarted());

        logger.info("Transient server PAMELA state: OK");
        logger.info("REQUIRED FIX — MCPServerImpl.connect() must call initialize():");
        logger.info("  BEFORE: client.connect(); setConnected(true);");
        logger.info("  AFTER:  client.connect(); client.initialize(\"OpenFlexo\", \"1.0.0\"); setConnected(true);");
        logger.info("  Without this fix, SelectMCPTool and CallMCPTool will throw:");
        logger.info("  'Client not initialized. Call initialize() first.'");
    }

    // =========================================================================
    // Cleanup
    // =========================================================================

//    @AfterClass
//    public static void tearDown() {
//        if (liveClient != null && liveClient.isConnected()) {
//            try {
//                liveClient.disconnect();
//            } catch (Exception e) {
//                // best effort
//            }
//        }
//    }

    // =========================================================================
    // Helpers
    // =========================================================================

    /**
     * Mirrors CallMCPTool.extractTextContent() exactly.
     * MCP result format: {"content": [{"type": "text", "text": "..."}]}
     */
    private String extractTextContent(JsonElement result) {
        try {
            if (result.isJsonObject()) {
                JsonObject obj = result.getAsJsonObject();
                if (obj.has("content") && obj.get("content").isJsonArray()) {
                    StringBuilder sb = new StringBuilder();
                    for (JsonElement item : obj.getAsJsonArray("content")) {
                        if (item.isJsonObject() && item.getAsJsonObject().has("text")) {
                            if (sb.length() > 0) sb.append("\n");
                            sb.append(item.getAsJsonObject().get("text").getAsString());
                        }
                    }
                    if (sb.length() > 0) return sb.toString();
                }
            }
        } catch (Exception e) {
            logger.fine("Could not extract structured text: " + e.getMessage());
        }
        return result.toString();
    }

    /**
     * Tests whether npx can actually be launched as a subprocess in this environment.
     *
     * Uses the same execution path as StdioTransport (after the cmd/c fix):
     * - Windows: cmd /c npx --version
     * - Unix:    npx --version
     *
     * This catches the case where `where npx` succeeds but npx.cmd cannot be
     * spawned directly (the original failure mode before the StdioTransport fix).
     */
    private boolean isNpxRunnable() {
        try {
            String[] testCmd = isWindows()
                    ? new String[]{"cmd", "/c", "npx", "--version"}
                    : new String[]{"npx", "--version"};
            Process p = new ProcessBuilder(testCmd)
                    .redirectErrorStream(true)
                    .start();
            // Drain output to prevent blocking
            byte[] buf = new byte[512];
            while (p.getInputStream().read(buf) != -1) { /* discard */ }            int exit = p.waitFor();
            return exit == 0;
        } catch (Exception e) {
            logger.info("npx not runnable: " + e.getMessage());
            return false;
        }
    }

    private boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }
}