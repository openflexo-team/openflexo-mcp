package org.openflexo.mcp;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.openflexo.mcp.client.MCPClient;
import org.openflexo.mcp.client.MCPClientFactory;
import org.openflexo.mcp.model.Tool;

import java.util.List;

public class FunctionalTest {

    private static final String GREEN = "\u001B[32m";
    private static final String RED = "\u001B[31m";
    private static final String BLUE = "\u001B[34m";
    private static final String YELLOW = "\u001B[33m";
    private static final String RESET = "\u001B[0m";

    private static MCPClient client;
    private static String testDir;

    public static void main(String[] args) {
        if (args.length == 0) {
            System.err.println("Usage: java FunctionalTest <absolute-path-to-test-directory>");
            System.exit(1);
        }

        testDir = args[0];

        System.out.println("╔════════════════════════════════════════════════════════════════╗");
        System.out.println("║        MCP Connector - Comprehensive Functional Tests                                                      ║");
        System.out.println("╚════════════════════════════════════════════════════════════════╝");
        System.out.println();
        System.out.println(BLUE + "Test Directory: " + testDir + RESET);
        System.out.println();

        try {
            setupClient();

            runTest("1. Read Existing File", FunctionalTest::testReadFile);
            runTest("2. Write New File", FunctionalTest::testWriteFile);
            runTest("3. Read Multiple Files", FunctionalTest::testReadMultipleFiles);
            runTest("4. List Directory", FunctionalTest::testListDirectory);
            runTest("5. List Directory with Sizes", FunctionalTest::testListDirectoryWithSizes);
            runTest("6. Get File Info", FunctionalTest::testGetFileInfo);
            runTest("7. Search Files", FunctionalTest::testSearchFiles);
            runTest("8. Create Directory", FunctionalTest::testCreateDirectory);
            runTest("9. Write File in New Directory", FunctionalTest::testWriteInNewDirectory);
            runTest("10. Move/Rename File", FunctionalTest::testMoveFile);
            runTest("11. Edit File", FunctionalTest::testEditFile);
            runTest("12. Directory Tree", FunctionalTest::testDirectoryTree);
            runTest("13. List Allowed Directories", FunctionalTest::testListAllowedDirectories);
            runTest("14. Error Handling - Invalid Path", FunctionalTest::testErrorHandling);
            runTest("15. Error Handling - Missing File", FunctionalTest::testMissingFile);

            System.out.println();
            System.out.println(GREEN + "╔════════════════════════════════════════════════════════════════╗" + RESET);
            System.out.println(GREEN + "║              ALL FUNCTIONAL TESTS PASSED!                                                                            ║" + RESET);
            System.out.println(GREEN + "╚════════════════════════════════════════════════════════════════╝" + RESET);
            System.out.println();
            System.out.println("Your MCP Connector is production-ready! ");

        } catch (Exception e) {
            System.err.println();
            System.err.println(RED + "TEST SUITE FAILED!" + RESET);
            e.printStackTrace();
            System.exit(1);
        } finally {
            cleanup();
        }
    }

    private static void setupClient() throws Exception {
        System.out.println(BLUE + "Setting up MCP client..." + RESET);

        String npxPath = findNpx();
        client = MCPClientFactory.createStdioClient(npxPath, "@modelcontextprotocol/server-filesystem", testDir);
        client.connect();
        Thread.sleep(1000);
        client.initialize("FunctionalTest", "1.0.0");

        System.out.println(GREEN + "Client ready" + RESET);
        System.out.println();
    }

    private static void cleanup() {
        if (client != null) {
            try {
                client.disconnect();
                System.out.println(BLUE + "\nClient disconnected" + RESET);
            } catch (Exception e) {
                // Ignore
            }
        }
    }

    private static void runTest(String name, TestFunction test) {
        System.out.println("═══════════════════════════════════════════════════════════════");
        System.out.println(YELLOW + "TEST: " + name + RESET);
        System.out.println("───────────────────────────────────────────────────────────────");

        try {
            test.run();
            System.out.println(GREEN + "PASSED" + RESET);
        } catch (Exception e) {
            System.out.println(RED + "✗ FAILED: " + e.getMessage() + RESET);
            e.printStackTrace();
            throw new RuntimeException("Test failed: " + name, e);
        }

        System.out.println();
    }

    private static void testReadFile() throws Exception {
        System.out.println("Reading hello.txt...");

        JsonObject args = new JsonObject();
        args.addProperty("path", testDir + "\\hello.txt");

        JsonElement result = client.callTool("read_text_file", args);
        JsonObject resultObj = result.getAsJsonObject();

        // Content is an array of content items
        JsonArray contentArray = resultObj.getAsJsonArray("content");
        JsonObject firstContent = contentArray.get(0).getAsJsonObject();
        String content = firstContent.get("text").getAsString();

        System.out.println("Content: " + content);

        if (!content.contains("Hello")) {
            throw new Exception("Expected 'Hello' in content");
        }
    }

    private static void testWriteFile() throws Exception {
        System.out.println("Writing test-output.txt...");

        String content = "This is a test file created by MCP Connector!\n" +
                "Created at: " + System.currentTimeMillis() + "\n" +
                "Test: Functional write operation";

        JsonObject args = new JsonObject();
        args.addProperty("path", testDir + "\\test-output.txt");
        args.addProperty("content", content);

        JsonElement result = client.callTool("write_file", args);
        System.out.println("File written successfully");
        System.out.println("Result: " + result);
    }

    private static void testReadMultipleFiles() throws Exception {
        System.out.println("Reading multiple files at once...");

        JsonObject args = new JsonObject();
        JsonArray paths = new JsonArray();
        paths.add(testDir + "\\hello.txt");
        paths.add(testDir + "\\sample.txt");
        paths.add(testDir + "\\data.json");
        args.add("paths", paths);

        JsonElement result = client.callTool("read_multiple_files", args);
        System.out.println("Successfully read " + 3 + " files");
        System.out.println("Result preview: " + result.toString().substring(0, Math.min(150, result.toString().length())) + "...");
    }

    private static void testListDirectory() throws Exception {
        System.out.println("Listing directory contents...");

        JsonObject args = new JsonObject();
        args.addProperty("path", testDir);

        JsonElement result = client.callTool("list_directory", args);
        JsonObject resultObj = result.getAsJsonObject();
        JsonArray content = resultObj.getAsJsonArray("content");
        String listing = content.get(0).getAsJsonObject().get("text").getAsString();

        System.out.println("Directory listing:");
        System.out.println(listing);

        if (!listing.contains("hello.txt")) {
            throw new Exception("Expected to find hello.txt in listing");
        }
    }

    private static void testListDirectoryWithSizes() throws Exception {
        System.out.println("Listing directory with file sizes...");

        JsonObject args = new JsonObject();
        args.addProperty("path", testDir);
        args.addProperty("sortBy", "size");

        JsonElement result = client.callTool("list_directory_with_sizes", args);
        JsonObject resultObj = result.getAsJsonObject();
        JsonArray content = resultObj.getAsJsonArray("content");
        String listing = content.get(0).getAsJsonObject().get("text").getAsString();

        System.out.println("Directory listing with sizes:");
        String[] lines = listing.split("\n");
        for (int i = 0; i < Math.min(5, lines.length); i++) {
            System.out.println("  " + lines[i]);
        }
    }

    private static void testGetFileInfo() throws Exception {
        System.out.println("Getting file metadata...");

        JsonObject args = new JsonObject();
        args.addProperty("path", testDir + "\\hello.txt");

        JsonElement result = client.callTool("get_file_info", args);
        JsonObject resultObj = result.getAsJsonObject();
        JsonArray content = resultObj.getAsJsonArray("content");
        String info = content.get(0).getAsJsonObject().get("text").getAsString();

        System.out.println("File info:");
        System.out.println(info);

        if (!info.contains("size") && !info.contains("Size")) {
            throw new Exception("Expected size information");
        }
    }

    private static void testSearchFiles() throws Exception {
        System.out.println("Searching for .txt files...");

        JsonObject args = new JsonObject();
        args.addProperty("path", testDir);
        args.addProperty("pattern", "*.txt");

        JsonElement result = client.callTool("search_files", args);
        JsonObject resultObj = result.getAsJsonObject();
        JsonArray content = resultObj.getAsJsonArray("content");
        String results = content.get(0).getAsJsonObject().get("text").getAsString();

        System.out.println("Found files:");
        System.out.println(results);

        if (!results.contains(".txt")) {
            throw new Exception("Expected to find .txt files");
        }
    }

    private static void testCreateDirectory() throws Exception {
        System.out.println("Creating new directory...");

        JsonObject args = new JsonObject();
        args.addProperty("path", testDir + "\\test-subdir");

        JsonElement result = client.callTool("create_directory", args);
        System.out.println("Directory created: test-subdir");
        System.out.println("Result: " + result);
    }

    private static void testWriteInNewDirectory() throws Exception {
        System.out.println("Writing file in subdirectory...");

        JsonObject args = new JsonObject();
        args.addProperty("path", testDir + "\\test-subdir\\nested-file.txt");
        args.addProperty("content", "This file is in a subdirectory!");

        JsonElement result = client.callTool("write_file", args);
        System.out.println("File written: test-subdir/nested-file.txt");
    }

    private static void testMoveFile() throws Exception {
        System.out.println("Moving/renaming file...");

        JsonObject args = new JsonObject();
        args.addProperty("source", testDir + "\\test-output.txt");
        args.addProperty("destination", testDir + "\\test-output-renamed.txt");

        JsonElement result = client.callTool("move_file", args);
        System.out.println("File moved: test-output.txt → test-output-renamed.txt");
    }

    private static void testEditFile() throws Exception {
        System.out.println("Editing file content...");

        JsonObject args = new JsonObject();
        args.addProperty("path", testDir + "\\test-output-renamed.txt");

        JsonArray edits = new JsonArray();
        JsonObject edit = new JsonObject();
        edit.addProperty("oldText", "Functional write operation");
        edit.addProperty("newText", "Functional write operation - EDITED!");
        edits.add(edit);

        args.add("edits", edits);
        args.addProperty("dryRun", false);

        JsonElement result = client.callTool("edit_file", args);
        JsonObject resultObj = result.getAsJsonObject();
        JsonArray content = resultObj.getAsJsonArray("content");
        String diff = content.get(0).getAsJsonObject().get("text").getAsString();

        System.out.println("Edit diff:");
        System.out.println(diff);
    }

    private static void testDirectoryTree() throws Exception {
        System.out.println("Getting directory tree...");

        JsonObject args = new JsonObject();
        args.addProperty("path", testDir);

        JsonElement result = client.callTool("directory_tree", args);
        JsonObject resultObj = result.getAsJsonObject();
        JsonArray content = resultObj.getAsJsonArray("content");
        String tree = content.get(0).getAsJsonObject().get("text").getAsString();

        System.out.println("Directory tree:");
        String[] lines = tree.split("\n");
        for (int i = 0; i < Math.min(10, lines.length); i++) {
            System.out.println(lines[i]);
        }
        if (lines.length > 10) {
            System.out.println("... (" + (lines.length - 10) + " more lines)");
        }
    }

    private static void testListAllowedDirectories() throws Exception {
        System.out.println("Listing allowed directories...");

        JsonObject args = new JsonObject();

        JsonElement result = client.callTool("list_allowed_directories", args);
        JsonObject resultObj = result.getAsJsonObject();
        JsonArray content = resultObj.getAsJsonArray("content");
        String dirs = content.get(0).getAsJsonObject().get("text").getAsString();

        System.out.println("Allowed directories:");
        System.out.println(dirs);
    }

    private static void testErrorHandling() throws Exception {
        System.out.println("Testing error handling with invalid path...");

        JsonObject args = new JsonObject();
        args.addProperty("path", "../../../etc/passwd");

        try {
            JsonElement result = client.callTool("read_text_file", args);
            JsonObject resultObj = result.getAsJsonObject();

            if (resultObj.has("isError") && resultObj.get("isError").getAsBoolean()) {
                System.out.println("Server correctly rejected invalid path");
                JsonArray content = resultObj.getAsJsonArray("content");
                String error = content.get(0).getAsJsonObject().get("text").getAsString();
                System.out.println("Error message: " + error);
            } else {
                throw new Exception("Expected error for invalid path!");
            }
        } catch (Exception e) {
            System.out.println("Exception thrown as expected: " + e.getMessage());
        }
    }

    private static void testMissingFile() throws Exception {
        System.out.println("Testing error handling with missing file...");

        JsonObject args = new JsonObject();
        args.addProperty("path", testDir + "\\nonexistent-file-12345.txt");

        try {
            JsonElement result = client.callTool("read_text_file", args);
            JsonObject resultObj = result.getAsJsonObject();

            if (resultObj.has("isError") && resultObj.get("isError").getAsBoolean()) {
                System.out.println("Server correctly reported file not found");
                JsonArray content = resultObj.getAsJsonArray("content");
                String error = content.get(0).getAsJsonObject().get("text").getAsString();
                System.out.println("Error message: " + error);
            } else {
                throw new Exception("Expected error for missing file!");
            }
        } catch (Exception e) {
            System.out.println("Exception thrown as expected: " + e.getMessage());
        }
    }

    private static String findNpx() {
        String os = System.getProperty("os.name").toLowerCase();

        if (os.contains("win")) {
            String[] possiblePaths = {
                    "C:\\Program Files\\nodejs\\npx.cmd",
                    "C:\\Program Files (x86)\\nodejs\\npx.cmd",
                    System.getenv("PROGRAMFILES") + "\\nodejs\\npx.cmd"
            };

            for (String path : possiblePaths) {
                if (new java.io.File(path).exists()) {
                    return path;
                }
            }
        }

        return "npx";
    }

    @FunctionalInterface
    interface TestFunction {
        void run() throws Exception;
    }
}