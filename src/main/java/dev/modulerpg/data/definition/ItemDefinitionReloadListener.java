package dev.modulerpg.data.definition;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.io.Reader;
import java.io.PushbackReader;
import java.math.BigDecimal;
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
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.resource.ListenerKey;

/**
 * Loads ModuleRPG-owned item definitions for one server resource generation.
 *
 * <p>The listener instance is retained by that generation's ReloadableServerResources.
 * The candidate is assigned only in apply; no process-global catalog or cross-server
 * last-known-good store is introduced.</p>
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
                    try (Reader resourceReader = entry.getValue().openAsReader()) {
                        PushbackReader source = new PushbackReader(resourceReader, 1);
                        int firstCharacter = source.read();
                        if (firstCharacter != '\uFEFF' && firstCharacter != -1) {
                            source.unread(firstCharacter);
                        }
                        JsonReader reader = new JsonReader(source);
                        reader.setLenient(false);
                        JsonElement parsed = readStrictValue(reader);
                        if (reader.peek() != JsonToken.END_DOCUMENT) {
                            throw new JsonParseException("Unexpected content after JSON resource");
                        }
                        parsedResources.put(entry.getKey(), parsed);
                    } catch (IOException | JsonParseException | IllegalStateException | IllegalArgumentException exception) {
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

    /** Recursive JSON reader rejects duplicate object keys at every nesting level. */
    private static JsonElement readStrictValue(JsonReader reader) throws IOException {
        return switch (reader.peek()) {
            case BEGIN_OBJECT -> {
                com.google.gson.JsonObject object = new com.google.gson.JsonObject();
                Set<String> names = new HashSet<>();
                reader.beginObject();
                while (reader.hasNext()) {
                    String name = reader.nextName();
                    if (!names.add(name)) {
                        throw new JsonParseException("Duplicate JSON object field '" + name + "'");
                    }
                    object.add(name, readStrictValue(reader));
                }
                reader.endObject();
                yield object;
            }
            case BEGIN_ARRAY -> {
                JsonArray array = new JsonArray();
                reader.beginArray();
                while (reader.hasNext()) {
                    array.add(readStrictValue(reader));
                }
                reader.endArray();
                yield array;
            }
            case STRING -> new JsonPrimitive(reader.nextString());
            case NUMBER -> new JsonPrimitive(new BigDecimal(reader.nextString()));
            case BOOLEAN -> new JsonPrimitive(reader.nextBoolean());
            case NULL -> {
                reader.nextNull();
                yield JsonNull.INSTANCE;
            }
            default -> throw new JsonParseException("Unexpected JSON token " + reader.peek());
        };
    }

    @Override
    protected void apply(
            ItemDefinitionLoadResult candidate,
            ResourceManager resourceManager,
            ProfilerFiller profiler
    ) {
        this.result = candidate;
        dev.modulerpg.ModuleRPG.LOGGER.info(
                "[ModuleRPG] Published Item Definition catalog with {} definitions and {} diagnostics",
                candidate.catalog().definitions().size(),
                candidate.diagnostics().size()
        );
        candidate.catalog().definitions().forEach((id, definition) -> dev.modulerpg.ModuleRPG.LOGGER.info(
                "[ModuleRPG] Item Definition {} -> item={}, base_damage={}, attack_speed={}",
                id,
                definition.item(),
                definition.profile().baseDamage(),
                definition.profile().attackSpeed()
        ));
        candidate.diagnostics().forEach(diagnostic -> dev.modulerpg.ModuleRPG.LOGGER.warn(
                "[ModuleRPG] Item Definition diagnostic {} for resource {} at '{}'",
                diagnostic.code().id(),
                diagnostic.resourceId(),
                diagnostic.fieldPath()
        ));
    }
}
