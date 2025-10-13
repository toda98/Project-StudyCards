package de.uniol.studycards.gui.common.i18n;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.InputStream;
import java.util.*;

/**
 * Loader that reads locale-specific JSON resources from the classpath and flattens
 * nested objects into a dot-notation map. It expects files under /i18n/{lang}.json,
 * where each JSON document may contain arbitrarily nested structures. The flattener
 * converts nested maps into "a.b.c" keys so lookups remain simple and consistent
 * across the application. Missing resources yield an empty map.
 */
public final class I18nJsonLoader {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * Loads the locale-specific JSON file and returns a flattened key-value map.
     */
    public Map<String, String> load(Locale locale) {
        String path = "/i18n/" + locale.getLanguage().toLowerCase() + ".json";
        try (InputStream in = getClass().getResourceAsStream(path)) {
            if (in == null) return Map.of();
            Map<String, Object> nested = MAPPER.readValue(in, new TypeReference<>() {});
            Map<String, String> flat = new LinkedHashMap<>();
            flatten("", nested, flat);
            return flat;
        } catch (Exception e) {
            return Map.of();
        }
    }


    // ---------- Private Methods ----------
    /**
     * Recursively flattens a nested map structure into dot-notation keys.
     */
    private static void flatten(String prefix, Map<String, Object> src, Map<String, String> out) {
        String base = prefix.isEmpty() ? "" : prefix + ".";
        for (Map.Entry<String, Object> e : src.entrySet()) {
            String key = base + e.getKey();
            Object val = e.getValue();
            if (val instanceof Map<?,?> m) {
                flatten(key, (Map<String,Object>) m, out);
            } else {
                out.put(key, String.valueOf(val));
            }
        }
    }
}
