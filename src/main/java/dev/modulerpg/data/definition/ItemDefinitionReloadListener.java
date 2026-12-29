package dev.modulerpg.data.definition;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonIOException;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.resource.ListenerKey;

/**
 * Loads ModuleRPG-owned item definitions for one server resource generation.
 *
 * <p>The listener instance is retained by that generation's ReloadableServerResources.
 * A failed vanilla resource reload therefore leaves the previously active generation
 * (and its catalog) in place; no process-global last-known-good state is needed.</p>
 */
public final class ItemDefinitionReloadListener
        extends SimplePreparableReloadListener<ItemDefinitionLoadResult> {
    public static final String RESOURCE_DIRECTORY = "modulerpg/item_definitions";
    public static final ListenerKey<ItemDefinitionReloadListener> KEY = ListenerKey.create(
            Identifier.fromNamespaceAndPath("modulerpg", "item_definitions")
    );

    private volatile ItemDefinitionLoadResult result = ItemDefinitionLoadResult.empty();

    public static void register(AddServerReloadListenersEvent event) {
        event.addRetainedListener(KEY, new ItemDefinitionReloadListener());
    }

    /** Returns the catalog owned by the supplied active server-resource generation. */
    public static ItemDefinitionLoadResult getResult(ReloadableServerResources resources) {
        return resources.getListener(KEY).result;
    }

    @Override
    protected ItemDefinitionLoadResult prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<Identifier, JsonElement> parsedResources = new TreeMap<>(
                java.util.Comparator.comparing(Identifier::toString)
        );
        List<ItemDefinitionResourceDiagnostic> diagnostics = new ArrayList<>();

        Map<Identifier, Resource> resources = resourceManager.listResources(
                RESOURCE_DIRECTORY,
                id -> id.getPath().endsWith(".json")
        );
        resources.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(java.util.Comparator.comparing(Identifier::toString)))
                .forEach(entry -> {
                    try (Reader reader = entry.getValue().openAsReader()) {
                        parsedResources.put(entry.getKey(), JsonParser.parseReader(reader));
                    } catch (IOException | JsonParseException | JsonIOException | IllegalStateException exception) {
                        diagnostics.add(new ItemDefinitionResourceDiagnostic(
                                ItemDefinitionResourceDiagnostic.Code.INVALID_JSON,
                                entry.getKey(),
                                null,
                                ""
                        ));
                    }
                });

        Set<Identifier> itemIds = new HashSet<>();
        for (Item item : BuiltInRegistries.ITEM) {
            Identifier itemId = BuiltInRegistries.ITEM.getKey(item);
            if (itemId != null) {
                itemIds.add(itemId);
            }
        }

        return ItemDefinitionCatalogLoader.load(parsedResources, diagnostics, itemIds);
    }

    @Override
    protected void apply(
            ItemDefinitionLoadResult candidate,
            ResourceManager resourceManager,
            ProfilerFiller profiler
    ) {
        this.result = candidate;
    }
}
