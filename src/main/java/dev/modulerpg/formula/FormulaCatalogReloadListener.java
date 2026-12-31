package dev.modulerpg.formula;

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
import java.io.StringReader;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.resources.Identifier;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.resource.ListenerKey;

/**
 * Compiles ModuleRPG formula resources off-thread before one server reload is applied.
 *
 * <p>The listener is retained by the server resource generation. Its last successful result is
 * not replaced by a failed prepare; the active runtime snapshot is separately published only
 * after the server's resource reload has completed.</p>
 */
public final class FormulaCatalogReloadListener
        extends SimplePreparableReloadListener<FormulaCatalogLoadResult> {
    public static final String RESOURCE_DIRECTORY = "formulas";
    public static final ListenerKey<FormulaCatalogReloadListener> KEY = ListenerKey.create(
            Identifier.fromNamespaceAndPath("modulerpg", "formulas")
    );

    private static final int MAX_RESOURCE_COUNT = 512;
    private static final int MAX_RESOURCE_CHARACTERS = 256 * 1024;
    private static final int MAX_TOTAL_CHARACTERS = 8 * 1024 * 1024;

    private volatile FormulaCatalogLoadResult result = FormulaCatalogLoadResult.empty();

    private FormulaCatalogReloadListener() {}

    public static void register(AddServerReloadListenersEvent event) {
        event.addRetainedListener(KEY, new FormulaCatalogReloadListener());
    }

    /** Returns the candidate catalog owned by the active server-resource generation. */
    public static FormulaCatalogLoadResult getResult(ReloadableServerResources resources) {
        return resources.getListener(KEY).result;
    }

    @Override
    protected FormulaCatalogLoadResult prepare(
            ResourceManager resourceManager,
            ProfilerFiller profiler
    ) {
        Map<Identifier, Resource> resources = resourceManager.listResources(
                RESOURCE_DIRECTORY,
                id -> id.getPath().endsWith(".json")
        );
        if (resources.size() > MAX_RESOURCE_COUNT) {
            throw new IllegalStateException(
                    "Formula resource count " + resources.size()
                            + " exceeds the hard limit " + MAX_RESOURCE_COUNT
            );
        }

        Map<Identifier, JsonElement> parsedResources = new TreeMap<>(
                Comparator.comparing(Identifier::toString)
        );
        List<FormulaResourceDiagnostic> diagnostics = new ArrayList<>();
        ReadBudget budget = new ReadBudget();

        resources.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.comparing(Identifier::toString)))
                .forEach(entry -> {
                    try (Reader resourceReader = entry.getValue().openAsReader()) {
                        String contents = readLimited(resourceReader, budget);
                        Reader source = new StringReader(
                                contents.startsWith("\uFEFF") ? contents.substring(1) : contents
                        );
                        JsonReader reader = new JsonReader(new PushbackReader(source, 1));
                        reader.setLenient(false);
                        JsonElement parsed = readStrictValue(reader);
                        if (reader.peek() != JsonToken.END_DOCUMENT) {
                            throw new JsonParseException("Unexpected content after JSON resource");
                        }
                        parsedResources.put(entry.getKey(), parsed);
                    } catch (ResourceTooLargeException exception) {
                        diagnostics.add(new FormulaResourceDiagnostic(
                                FormulaResourceDiagnostic.Code.RESOURCE_SIZE_LIMIT_EXCEEDED,
                                entry.getKey(),
                                java.util.Optional.empty(),
                                "",
                                "Formula resource exceeds " + MAX_RESOURCE_CHARACTERS + " characters"
                        ));
                    } catch (TotalResourceBudgetExceededException exception) {
                        throw new IllegalStateException(
                                "Total formula resource input exceeds the hard limit of "
                                        + MAX_TOTAL_CHARACTERS + " characters",
                                exception
                        );
                    } catch (IOException | JsonParseException | IllegalStateException
                             | IllegalArgumentException exception) {
                        diagnostics.add(new FormulaResourceDiagnostic(
                                FormulaResourceDiagnostic.Code.INVALID_JSON,
                                entry.getKey(),
                                java.util.Optional.empty(),
                                "",
                                "Formula resource could not be read as strict JSON"
                        ));
                    }
                });

        return FormulaCatalogLoader.load(
                parsedResources,
                diagnostics,
                FormulaInputSchemaRegistry.snapshot()
        );
    }

    @Override
    protected void apply(
            FormulaCatalogLoadResult candidate,
            ResourceManager resourceManager,
            ProfilerFiller profiler
    ) {
        this.result = candidate;
        dev.modulerpg.ModuleRPG.LOGGER.info(
                "[ModuleRPG] Prepared formula catalog with {} compiled formulas and {} diagnostics",
                candidate.formulas().size(),
                candidate.diagnostics().size()
        );
        candidate.diagnostics().forEach(diagnostic -> dev.modulerpg.ModuleRPG.LOGGER.warn(
                "[ModuleRPG] Formula resource diagnostic {} for resource {} at '{}': {}",
                diagnostic.code(),
                diagnostic.resourceId(),
                diagnostic.path(),
                diagnostic.detail()
        ));
    }

    private static String readLimited(Reader source, ReadBudget budget) throws IOException {
        StringBuilder contents = new StringBuilder();
        char[] buffer = new char[8192];
        int resourceCharacters = 0;

        while (true) {
            int remainingResource = MAX_RESOURCE_CHARACTERS - resourceCharacters;
            int remainingTotal = MAX_TOTAL_CHARACTERS - budget.totalCharacters;

            // Check the aggregate budget first. In particular, do not allow an
            // exactly exhausted total budget to be misclassified as a per-file
            // overflow and let a later resource continue with a negative allowance.
            if (remainingTotal <= 0) {
                if (source.read() == -1) {
                    break;
                }
                throw new TotalResourceBudgetExceededException();
            }
            if (remainingResource <= 0) {
                if (source.read() == -1) {
                    break;
                }
                budget.totalCharacters++;
                throw new ResourceTooLargeException();
            }

            int allowance = Math.min(remainingResource, remainingTotal);
            int requested = Math.min(buffer.length, allowance + 1);
            int read = source.read(buffer, 0, requested);
            if (read == -1) {
                break;
            }
            if (read > allowance) {
                budget.totalCharacters += read;
                if (remainingTotal <= remainingResource) {
                    throw new TotalResourceBudgetExceededException();
                }
                throw new ResourceTooLargeException();
            }

            contents.append(buffer, 0, read);
            resourceCharacters += read;
            budget.totalCharacters += read;
        }

        return contents.toString();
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

    private static final class ReadBudget {
        private int totalCharacters;
    }

    private static final class ResourceTooLargeException extends IOException {
        private ResourceTooLargeException() {
            super("Formula resource exceeds per-resource character limit");
        }
    }

    private static final class TotalResourceBudgetExceededException extends IOException {
        private TotalResourceBudgetExceededException() {
            super("Total formula resource character budget exceeded");
        }
    }
}
