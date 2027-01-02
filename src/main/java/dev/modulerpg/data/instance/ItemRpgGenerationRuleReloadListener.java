package dev.modulerpg.data.instance;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.IOException;
import java.io.PushbackReader;
import java.io.Reader;
import java.math.BigDecimal;
import java.util.HashSet;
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
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.resource.ListenerKey;

/**
 * Loads source-specific non-craft generation rules for one server resource generation.
 * Missing rules are an intentional no-generation policy.
 */
public final class ItemRpgGenerationRuleReloadListener
        extends SimplePreparableReloadListener<ItemRpgGenerationRuleLoadResult> {
    public static final String RESOURCE_DIRECTORY = "item_generation_rules";
    public static final ListenerKey<ItemRpgGenerationRuleReloadListener> KEY = ListenerKey.create(
            Identifier.fromNamespaceAndPath("modulerpg", "item_generation_rules")
    );

    private volatile ItemRpgGenerationRuleLoadResult result = ItemRpgGenerationRuleLoadResult.empty();

    public static void register(AddServerReloadListenersEvent event) {
        event.addRetainedListener(KEY, new ItemRpgGenerationRuleReloadListener());
    }

    /** Returns the rule catalog owned by the active server-resource generation. */
    public static ItemRpgGenerationRuleLoadResult getResult(ReloadableServerResources resources) {
        return resources.getListener(KEY).result;
    }

    /**
     * Temporarily replaces this server-resource generation's source-rule snapshot for a
     * same-package GameTest. The caller must restore the returned snapshot in a finally block.
     * This hook is package-private and is not part of the production configuration API.
     */
    static ItemRpgGenerationRuleLoadResult swapResultForGameTest(
            ReloadableServerResources resources,
            ItemRpgGenerationRuleLoadResult replacement
    ) {
        ItemRpgGenerationRuleReloadListener listener = resources.getListener(KEY);
        ItemRpgGenerationRuleLoadResult previous = listener.result;
        listener.result = java.util.Objects.requireNonNull(replacement, "replacement");
        return previous;
    }

    @Override
    protected ItemRpgGenerationRuleLoadResult prepare(
            ResourceManager resourceManager,
            ProfilerFiller profiler
    ) {
        Map<Identifier, JsonElement> parsedResources = new TreeMap<>(
                java.util.Comparator.comparing(Identifier::toString)
        );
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
                        parsedResources.put(entry.getKey(), JsonNull.INSTANCE);
                    }
                });

        Set<Identifier> itemIds = new HashSet<>();
        for (var item : BuiltInRegistries.ITEM) {
            Identifier itemId = BuiltInRegistries.ITEM.getKey(item);
            if (itemId != null) {
                itemIds.add(itemId);
            }
        }
        return ItemRpgGenerationRuleCatalogLoader.load(parsedResources, itemIds);
    }

    /** Strict JSON reader: duplicate keys are invalid at every nesting level. */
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
            ItemRpgGenerationRuleLoadResult candidate,
            ResourceManager resourceManager,
            ProfilerFiller profiler
    ) {
        this.result = candidate;
        dev.modulerpg.ModuleRPG.LOGGER.info(
                "[ModuleRPG] Published {} source-specific item generation rules with {} diagnostics",
                candidate.catalog().rules().size(),
                candidate.diagnostics().size()
        );
        candidate.diagnostics().forEach(diagnostic -> dev.modulerpg.ModuleRPG.LOGGER.warn(
                "[ModuleRPG] Item generation rule diagnostic {} for resource {} at '{}'",
                diagnostic.code(),
                diagnostic.resourceId(),
                diagnostic.detail()
        ));
    }
}
