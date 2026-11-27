# openflexo-mcp — Known defects

Defects of openflexo-mcp that are known and not fixed yet: symptom, what is verified, how to reproduce. Identifiers are stable and never
reused: `MCP-D-<n>`. Fixed defects go to `FIXED_DEFECTS.md`.

Status legend: `TODO` · `IN PROGRESS` · `BLOCKED` · `NOT REPRODUCED` · `DONE` · `DEFERRED`.

---

## Tests

### MCP-D-1 — Three live scenarios load VirtualModels that were never committed  ·  `TODO`

**GitHub:** [openflexo-team/openflexo-mcp#1](https://github.com/openflexo-team/openflexo-mcp/issues/1)

**Symptom.** The scripts of `mcp-ta-test-rc/src/main/resources/FML/LiveServerTests/` `TestPureMCP.fmlscript`,
`TestPureMCPS2.fmlscript` and `TestSatelliteSync.fmlscript` load `http://www.openflexo.org/test/mcp/FML/SatelliteConsistencyCheckerPureMCP.fml`,
`.../SecondSenario.fml` and `.../SatelliteSynchronizer.fml`. None of these VirtualModels is in the test resource center, neither in the
contributor's repository nor in the snapshot imported in openflexo-team: the scripts fail on an invalid binding before any server is
contacted.

**What is verified (2026-11-27).** The three URIs, and the content of the test resource center of both lines of the repository.

**Direction.** Recover the VirtualModels from their author, or remove the three scripts.
