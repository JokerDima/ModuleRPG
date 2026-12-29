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
