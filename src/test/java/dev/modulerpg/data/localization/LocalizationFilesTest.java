package dev.modulerpg.data.localization;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class LocalizationFilesTest {
    private static final Pattern FORMAT_PLACEHOLDER =
            Pattern.compile("%(?:\\d+\\$)?[-#+ 0,(]*\\d*(?:\\.\\d+)?[a-zA-Z]");

    @Test
    void languageFilesAreValidFlatJsonObjectsWithStringValuesAndNoDuplicateKeys() throws IOException {
        Map<String, String> russian = readLanguageFile("ru_ru.json");
        Map<String, String> english = readLanguageFile("en_us.json");

        assertFalse(russian.isEmpty(), "Russian language file must not be empty");
        assertFalse(english.isEmpty(), "English language file must not be empty");
    }

    @Test
    void russianAndEnglishFilesHaveExactlyTheSameKeys() throws IOException {
        Map<String, String> russian = readLanguageFile("ru_ru.json");
        Map<String, String> english = readLanguageFile("en_us.json");

        assertEquals(russian.keySet(), english.keySet(),
                "ru_ru.json and en_us.json must have identical translation key sets");
    }

    @Test
    void russianAndEnglishPlaceholdersMatchForEveryTranslationKey() throws IOException {
        Map<String, String> russian = readLanguageFile("ru_ru.json");
        Map<String, String> english = readLanguageFile("en_us.json");

        assertEquals(russian.keySet(), english.keySet(),
                "Key parity must be checked before placeholder parity");
        for (String key : russian.keySet()) {
            assertEquals(placeholders(russian.get(key)), placeholders(english.get(key)),
                    "Placeholder mismatch for translation key: " + key);
        }
    }

    private static Map<String, String> readLanguageFile(String fileName) throws IOException {
        String resource = "/assets/modulerpg/lang/" + fileName;
        InputStream stream = LocalizationFilesTest.class.getResourceAsStream(resource);
        assertNotNull(stream, "Missing translation resource: " + resource);

        Map<String, String> values = new HashMap<>();
        try (JsonReader reader = new JsonReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            reader.setLenient(false);
            assertEquals(JsonToken.BEGIN_OBJECT, reader.peek(),
                    fileName + " must contain a JSON object");
            reader.beginObject();
            while (reader.hasNext()) {
                String key = reader.nextName();
                assertFalse(values.containsKey(key),
                        fileName + " contains duplicate translation key: " + key);
                assertEquals(JsonToken.STRING, reader.peek(),
                        fileName + " translation values must be strings: " + key);
                values.put(key, reader.nextString());
            }
            reader.endObject();
            assertEquals(JsonToken.END_DOCUMENT, reader.peek(),
                    fileName + " must not contain trailing JSON content");
        }
        return Map.copyOf(values);
    }

    private static List<String> placeholders(String value) {
        List<String> result = new ArrayList<>();
        Matcher matcher = FORMAT_PLACEHOLDER.matcher(value);
        while (matcher.find()) {
            result.add(matcher.group());
        }
        result.sort(String::compareTo);
        return List.copyOf(result);
    }
}
