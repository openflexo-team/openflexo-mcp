# openflexo-mcp — Backlog

Features and evolutions to develop in openflexo-mcp, user requests included (with a **Requested by.** paragraph). Known bugs go to
`KNOWN_DEFECTS.md` (identifiers `MCP-D-<n>`), not here.

Identifiers are stable and never reused: `MCP-F-<n>`. Reference them from commits and from other entries.

Status legend: `TODO` · `IN PROGRESS` · `BLOCKED` · `NOT REPRODUCED` · `DONE` · `DEFERRED`.

---

## Standards

### MCP-F-1 — Bring the adapter up to the technology-adapter standards  ·  `TODO`

**GitHub:** [openflexo-team/openflexo-mcp#2](https://github.com/openflexo-team/openflexo-mcp/issues/2)

**Problem.** The adapter joined the 3.0 workspace as a proof of concept (2026-11-27). The port to 3.0 already gave its edition actions typed
FML errors and separated the tests that need live MCP servers; the gaps left against the standards of `TA-CATALOG.md` of
openflexo-technology-adapters (formerly TA-F-3 there, and T-MCP-1 to T-MCP-5 before) are:
- no `mcp-ta-ui` module (controller, icons, inspectors, module view);
- 33 Java files without licence header;
- business logic in the `MCPServer` PAMELA interface (the `callToolWith*` overloads), to move to the implementation;
- `new MCPModelFactory(null, null)` in `ConnectMCPServer` and `SelectMCPTool`: the factory should come from the resource;
- dependencies written by hand (`httpclient5`, `slf4j`, `rxjava`, `mockito`), to declare as helpers of the build plugin;
- tests in `org.openflexo.technologyadapter.mcp` while the main code is in `org.openflexo.ta.mcp`, and a test resource center laid out
  as `FML/AutomatedTests` instead of `TestResourceCenter/AutomatedTests`;
- no `KNOWN_DEFECTS.md` / `BACKLOG.md` before this one, no inspector validation, no error-kind scripts.

**Done when.** `audit.py mcp` reports no gap for an Active adapter, and the status can move from POC to Active.

### MCP-F-2 — Move the scenarios that federate CSV and OWL data to the integration tests  ·  `TODO`

**GitHub:** [openflexo-team/openflexo-mcp#3](https://github.com/openflexo-team/openflexo-mcp/issues/3)

**Problem.** The satellite scenarios run by `AutomatedTests` and `TestScript` combine MCP servers with the CSV and OWL adapters, so
`mcp-ta-test` depends on `csv-ta` and `owl-ta`, while an adapter never depends on another one. These federations belong to
`openflexo-integration-tests`.

**Done when.** `mcp-ta-test` depends on no other adapter, and the scenarios run from `openflexo-integration-tests`.
