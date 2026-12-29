# Item Instance State — client synchronization smoke test

## Purpose

This is a manual integration smoke test for the real Minecraft client/server connection. It supplements, but does not replace, the JVM `StreamCodec` test and server-side GameTests.

The test uses:
- the production `ItemRpgInstanceStateServerService` facade to mutate a server-owned player inventory stack;
- the registered `DataComponentType.networkSynchronized` codec;
- a client-only NeoForge Test Framework event test that reads the local client's inventory after normal network processing.

A `GameTestPlayer` is intentionally not used as evidence of client synchronization. NeoForge's test framework creates it with an `EmbeddedChannel`/mock connection, not a real game client.

## Development-only probe command

The command `/modulerpg syncprobe` is registered only when the JVM system property
`modulerpg.enableNetworkSmokeTests=true` is present. The Gradle `client` and `server`
run configurations set this property and use separate directories under
`run/network-smoke/`.

The command requires permission level 2 (operator). It overwrites player inventory slot 35
(the last slot of the main inventory) with a Nether Star carrying level 41, then invokes
`ItemRpgInstanceStateServerService.adjustPlayerInventoryItemLevel(player, 35, 1)`.
The expected server-owned result is level 42.

The command is a development diagnostic only. It is not a gameplay API and is not registered
in ordinary production launches unless the opt-in system property is explicitly supplied.

## Automated checks

Run from the repository root:

```powershell
.\gradlew.bat clean test
.\gradlew.bat runGameTestServer
```

These checks do not replace the real client smoke test below.

## Real client/server procedure

Use two PowerShell terminals.

### 1. Start the dedicated server

Terminal 1:

```powershell
.\gradlew.bat runServer
```

Wait until the server reports that it is ready. For a local development server, if authentication prevents the dev client from joining, set `online-mode=false` in
`run/network-smoke/server/server.properties` and restart the server. Keep this server bound to localhost; do not expose an offline-mode server to the public internet.

### 2. Start the client and connect

Terminal 2:

```powershell
.\gradlew.bat runClient
```

Join `localhost`. Grant operator permission from the server console:

```text
op <your-player-name>
```

The client-only event tests are enabled by default. They observe the actual client-side
`LocalPlayer` inventory on `ClientTickEvent.Post`; they do not read the server's inventory.

### 3. Verify initial server-to-client update

In the connected client chat, run:

```text
/modulerpg syncprobe
```

Expected:
- the server command reports that the probe was created;
- client test `m0_item_instance_state_client_receives_server_component` changes to PASSED;
- the client has received a Nether Star with Item Instance State level 42 in inventory slot 35.

The test only passes after the local client-side ItemStack contains the expected component value.

### 4. Verify slot movement

Open the inventory and move the probe Nether Star from slot 35 to slot 34.

Expected:
- client test `m0_item_instance_state_client_observes_inventory_slot_move` changes to PASSED only after the local client inventory reports level 42 in slot 34.

This checks that the component remains attached while the server accepts and synchronizes a normal inventory slot move.

### 5. Verify late login / initial inventory synchronization

Leave the server without discarding the probe item, then reconnect with the same player.

NeoForge's Test Framework resets and re-enables default-enabled client tests on each client login. The receive test therefore runs again after reconnect and should pass when the player's existing inventory state arrives from the server.

This proves the reconnect/late-login path for the same player account. It is not a two-distinct-client test.

## Evidence and limitations

- The JVM test proves the component StreamCodec round-trip only.
- The GameTests prove server-side mutation, inventory transactions and lifecycle behaviour only.
- **Developer-confirmed live smoke (2026-12-29):** the dedicated server created the level-42 probe in slot 35; the real client reported `m0_item_instance_state_client_receives_server_component` as PASSED.
- **Slot movement:** after moving the probe from slot 35 to slot 34, `m0_item_instance_state_client_observes_inventory_slot_move` reported PASSED.
- **Reconnect:** after disconnecting and reconnecting with the same player while retaining the item, both client tests reported PASSED again. This confirms initial inventory synchronization for that returning player.
- **Full process restart (2026-12-29):** the developer stopped both client and dedicated server, then launched `runClient` and `runServer` again. The server loaded the existing `world`, the same player logged in, and both client tests again reported PASSED. This provides additional evidence that the level-42 component persisted with the player's saved inventory across a server shutdown/startup and was synchronized to the client after login. The new server log shows the player login; the client log shows both component-observer tests passing.
- Server log confirmed the original probe command created the level-42 item. Client logs confirmed both tests passed after initial creation, slot movement, same-player reconnect, and the later full process restart.
- This probe does not attempt malicious packet forgery or creative-mode component injection. It does not establish a general anti-cheat boundary against arbitrary modified clients.
- It does not yet test a second distinct client observing another player's held item or a shared container.
- **Status:** the documented one-client smoke path, same-player reconnect, and saved-player-inventory persistence across a full dedicated-server restart are verified by developer-provided server/client logs and test statuses. The evidence remains limited to one player's inventory; it does not cover a second distinct client, shared-container observation, modified-client packet forgery, or a general anti-cheat boundary.

## Validated client intent and two-client shared-container smoke (PR #42)

This additional development-only path exercises a real client-to-server custom PLAY payload. The request contains only:
- the slot index in the sender's currently open menu;
- the item level the sender observed (optimistic stale-state check).

The server derives the sender from `IPayloadContext.player()`, resolves the current open menu and backing container/slot itself, rejects the player's own inventory slots, checks that the menu is still valid, verifies the current Item Instance State equals the observed level, and computes the next level server-side. The client never sends a player identifier, ItemStack, resulting level, or arbitrary container reference.

The smoke-test input is available only in development runs with `modulerpg.enableNetworkSmokeTests=true`. The registered key mappings are handled from NeoForge's raw `InputEvent.Key` event rather than polling `KeyMapping.consumeClick()` on client ticks. This lets the smoke inputs be recognized while a chest screen is open, without opening chat:
- **F8** — request level 42 → 43 for the probe in the currently open non-player container;
- **F9** — deliberately send an out-of-date expected level for a probe currently at level 42 or 43; server must reject with `STALE_STATE`;
- **F10** — deliberately send menu slot 999; server must reject with `INVALID_MENU_SLOT`.

The bindings can be changed under Options → Controls → Key Binds → Misc. The client log records whether an input was received, whether a matching probe was found, and whether a request was sent. The server writes the action outcome and typed rejection reason to its log. The real client observer test `m0_item_instance_state_second_client_observes_shared_container_action` passes only after that client sees level 43 in a non-player container slot.

The client command equivalents remain available for diagnostics, but commands are not suitable for the success/rejection steps while the chest must remain open because opening chat can close the active container screen.

### Two-client procedure

Use three PowerShell terminals and a local dedicated server.

1. Terminal 1 — start server:
   ```powershell
   .\gradlew.bat runServer
   ```
2. Terminal 2 — start first client:
   ```powershell
   .\gradlew.bat runClient
   ```
3. Terminal 3 — start second client with its isolated game directory and distinct offline username:
   ```powershell
   .\gradlew.bat runClient2
   ```
4. If authentication requires offline mode for this local development test, set `online-mode=false` and `server-ip=127.0.0.1` in `run/network-smoke/server/server.properties`, then restart the server. Do not expose an offline-mode server to a LAN or public network.
5. Join both clients to `127.0.0.1`. Grant operator permission to the first player from the server console if needed.
6. In the first client, run `/modulerpg syncprobe`; move the level-42 Nether Star from inventory slot 35 into a chest.
7. Have both clients open the same chest and remain within its usable range. Confirm the observer test `m0_item_instance_state_second_client_observes_shared_container_action` is enabled on the observing client.
8. While both clients keep the chest open, press **F8** on the first client. Do not open chat for this action.

Expected success:
- Client log reports that the F8 request was sent with a menu slot and observed level.
- Server log reports `Container action applied`, with level 42 → 43.
- Both clients observe the changed item through the vanilla shared-container synchronization path.
- The observing client's observer test reports PASSED only after its own local open-container view contains level 43.

### Rejection checks

These can be tested with the chest still open. F9 works with the probe at either level 42 or 43, so it can be run independently of F8.

- Press **F9** on client one. The client log must confirm that a stale request was sent; the server log must report `reason=STALE_STATE`; no mutation transaction is called.
- Press **F10** on client one. The client log must confirm that the invalid-slot request was sent; the server log must report `reason=INVALID_MENU_SLOT`; no container slot is changed.

If F8 or F9 cannot find a matching probe in the currently open non-player container, the client log explicitly says that no request was sent. This distinguishes a local probe-selection problem from a network or server-handler problem.

These are intentional development diagnostics, not production gameplay commands. This smoke verifies a narrow server-authoritative action boundary and one shared vanilla container. It does not establish general anti-cheat protection, arbitrary third-party container atomicity, or every multiplayer visibility rule.


## Developer-confirmed two-client execution evidence — PR #42 (2026-12-29)

The developer ran the procedure on the tested PR head `8dea2281d163ba51c0d9238f9fe946ff5c8f957e`. Both clients kept the same chest open throughout the key sequence.

Observed server log, in order:
- `Container action rejected for Dev: menuSlot=0, expectedLevel=43, reason=STALE_STATE` — F9 before mutation.
- `Container action applied for Dev: menuSlot=0, containerSlot=0, level 42 -> 43` — F8 success.
- `Container action rejected for Dev: menuSlot=0, expectedLevel=44, reason=STALE_STATE` — F9 after mutation.
- `Container action rejected for Dev: menuSlot=999, expectedLevel=42, reason=INVALID_MENU_SLOT` — F10 invalid slot.

Client log confirmed the F9/F8/F9/F10 inputs were recognized and each request was sent. The observing client reported `m0_item_instance_state_second_client_observes_shared_container_action` as PASSED.

This is developer-provided runtime evidence for the narrow development-only shared-chest flow. It is not a malicious-packet, creative-mode-injection, general anti-cheat, or arbitrary third-party container test.
