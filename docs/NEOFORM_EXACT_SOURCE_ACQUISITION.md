# Acquiring exact Minecraft 26.4.1 sources for save-lifecycle audit

**Date:** 2026-12-30  
**ModuleRPG target:** Minecraft 26.4.1 / NeoForge 26.4.1.5-beta / Java 25  
**Status:** official source-generation route verified; generated local source archive not yet inspected.

## 1. Exact upstream versions identified

- NeoForge source baseline: \`827c61cfc12318b2618280233699b9c28a8983be\`.
- NeoForge \`gradle.properties\` at that commit pins \`minecraft_version=26.4.1\`, \`neoform_version=1\`, \`java_version=25\`.
- Official NeoForm tag: \`v26.4.1-1\`, tag object \`8bb03ef4d6d2d792948877a91284fe37eaf207ec\`, target commit \`fd68c702096a2a8bfc168a23b73ed31e5a038070\` (commit message: \`Update to 26.4.1\`).
- ModuleRPG uses ModDevGradle \`2.0.151\` and target NeoForge \`26.4.1.5-beta\`.

Official references:
- [NeoForge exact source commit](https://github.com/neoforged/NeoForge/tree/827c61cfc12318b2618280233699b9c28a8983be)
- [NeoForm exact tag](https://github.com/neoforged/NeoForm/tree/v26.4.1-1)
- [ModDevGradle](https://github.com/neoforged/ModDevGradle)

NeoForm README documents \`:createPatchWorkspace\` as the workflow that decompiles Minecraft and applies the versioned patches. ModDevGradle uses NeoFormRuntime to generate the actual compile artifacts.

## 2. Important ModDevGradle findings

At the inspected ModDevGradle source baseline:

- The task is named \`createMinecraftArtifacts\`.
- It requests \`gameSourcesWithNeoForge\` when building a NeoForge source artifact.
- The output is configured under \`build/moddev/artifacts\`.
- The filename strategy uses the \`-sources.jar\` suffix. For this project the expected artifact name is \`neoforge-26.4.1.5-beta-sources.jar\`; verify the actual filename locally rather than assuming it.
- NeoFormRuntime cache defaults to \`%USERPROFILE%\\.gradle\\caches\\neoformruntime\`.
- Its temporary working directory defaults to \`build/tmp/neoformruntime\`.

This is better than using arbitrary internet decompilations: the generated sources come from the same NeoForm/NeoForge dependency versions used by ModuleRPG.

## 3. Minimal local extraction request

First check whether the source archive already exists:

\`\`\`powershell
Get-ChildItem ".\\build\\moddev\\artifacts\\*-sources.jar" -ErrorAction SilentlyContinue |
    Select-Object FullName, Length
\`\`\`

If it does not exist, generate it with the project's pinned dependencies:

\`\`\`powershell
.\\gradlew.bat createMinecraftArtifacts
\`\`\`

Then extract only the save-related classes (adjust the archive path if the actual filename differs):

\`\`\`powershell
$sourceJar = Get-ChildItem ".\\build\\moddev\\artifacts\\*-sources.jar" | Select-Object -First 1
$extractDir = Join-Path $env:TEMP "ModuleRPG-MC2641-save-sources"
New-Item -ItemType Directory -Force -Path $extractDir | Out-Null
Push-Location $extractDir
& jar xf $sourceJar.FullName \`
    net/minecraft/server/MinecraftServer.java \`
    net/minecraft/server/level/ChunkMap.java \`
    net/minecraft/server/level/ServerLevel.java \`
    net/minecraft/server/players/PlayerList.java \`
    net/minecraft/world/level/storage/SavedDataStorage.java \`
    net/minecraft/world/level/storage/PlayerDataStorage.java \`
    net/minecraft/world/level/chunk/storage/EntityStorage.java
Pop-Location
Compress-Archive -Path (Join-Path $extractDir "net") \`
    -DestinationPath (Join-Path $env:TEMP "ModuleRPG-MC2641-save-sources.zip") -Force
\`\`\`

Upload \`%TEMP%\\ModuleRPG-MC2641-save-sources.zip\` to this conversation. It should contain only seven Java files, not the entire Gradle cache or project.

If \`jar\` is not on PATH, use the JDK 25 \`bin\\jar.exe\` path or send the archive path and we can choose another extraction route.

## 4. What will be audited from these exact files

1. Full \`MinecraftServer.saveEverything/saveAllChunks\` call graph and shutdown sequence.
2. \`SavedDataStorage.scheduleSave/saveAndJoin/close\`, especially pending-future handling and exact join semantics.
3. Player save completion and file replacement behavior.
4. Chunk and entity asynchronous write scheduling and completion.
5. Whether a public or internal completion signal can serve as a durable barrier for each ItemStack owner.
6. Whether MC-314624's reported schedule is present in the exact source and how it affects \`save-all flush\`.

Source inspection can identify ordering and future joins, but it cannot by itself prove real power-loss durability across filesystem/device caches. The delayed-write and abrupt-process-termination experiment remains required.

## 5. Current decision boundary

- No persistence backend selected.
- Option A remains unproven.
- SQLite is permitted as a fallback canonical store only if A fails the reliability gate; it is not selected in advance.
- No runtime pipeline implementation or crash test has been run.
