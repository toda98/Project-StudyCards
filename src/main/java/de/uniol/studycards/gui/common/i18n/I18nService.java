package de.uniol.studycards.gui.common.i18n;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.StringBinding;
import javafx.beans.property.*;

import java.util.*;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Internationalization service that resolves localized strings from JSON resources
 * and a database source. It supports alias keys (using "@:ref.key"),
 * simple template parameters (e.g., "{amount}"), and exposes reactive StringBindings
 * that automatically update when the current Locale changes. Resources are cached
 * per language to avoid race conditions during locale switching and to minimize I/O.
 */
public final class I18nService {
    public interface DbLookup { Optional<String> find(String key, Locale locale); }

    private final ObjectProperty<Locale> locale = new SimpleObjectProperty<>(Locale.GERMAN);
    private final Function<Locale, Map<String, String>> jsonLoader;
    private final DbLookup dbLookup;

    private final Map<String, Map<String, String>> cacheByLang = new HashMap<>();

    private static final Locale FALLBACK = Locale.GERMAN;
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\s*([\\w.]+)\\s*\\}");

    public I18nService(Function<Locale, Map<String, String>> jsonLoader, DbLookup dbLookup) {
        this.jsonLoader = Objects.requireNonNull(jsonLoader);
        this.dbLookup = Objects.requireNonNull(dbLookup);
        cacheByLang.put(FALLBACK.getLanguage().toLowerCase(), jsonLoader.apply(FALLBACK));
    }

    public ReadOnlyObjectProperty<Locale> localeProperty() { return locale; }

    /**
     * Resolves a localized string for the given key using the current Locale.
     */
    public String tr(String key) { return tr(key, Map.of()); }

    /**
     * Resolves a localized string for the given key with template parameters using the current Locale.
     */
    public String tr(String key, Map<String, ?> params) {
        String raw = Optional.ofNullable(resolve(key, locale.get()))
                .or(() -> Optional.ofNullable(resolve(key, FALLBACK)))
                .orElse(key);
        return applyParams(raw, params);
    }

    /**
     * Resolves the first key that exists among the provided keys using the current Locale.
     */
    public String trFirst(String... keys) {
        for (String k : keys) {
            String v = resolve(k, locale.get());
            if (v != null) return v;
            v = resolve(k, FALLBACK);
            if (v != null) return v;
        }
        return keys.length > 0 ? keys[0] : "";
    }

    /**
     * Creates a StringBinding that resolves the given key and updates when the Locale changes.
     */
    public StringBinding bind(String key) {
        return Bindings.createStringBinding(() -> tr(key), locale);
    }

    /**
     * Creates a StringBinding that resolves the given key with parameters and updates on Locale changes.
     */
    public StringBinding bind(String key, Map<String, ?> params) {
        return Bindings.createStringBinding(() -> tr(key, params), locale);
    }

    /**
     * Creates a StringBinding for the first resolvable key from the list and updates on Locale changes.
     */
    public StringBinding bindFirst(String... keys) {
        return Bindings.createStringBinding(() -> trFirst(keys), locale);
    }


    // ---------- Getter & Setter ----------
    public void setLocale(Locale l) {
        if (l == null || l.equals(locale.get())) return;
        cacheByLang.computeIfAbsent(l.getLanguage().toLowerCase(), lang -> jsonLoader.apply(l));
        locale.set(l);
    }

    public Locale getLocale() { return locale.get(); }


    // ---------- Private Methods ----------
    /**
     * Returns the flattened JSON map for the given locale, loading it if necessary.
     */
    private Map<String, String> jsonFor(Locale loc) {
        String lang = (loc == null ? FALLBACK : loc).getLanguage().toLowerCase();
        return cacheByLang.computeIfAbsent(lang, lg -> jsonLoader.apply(loc));
    }

    /**
     * Resolves a key against JSON and DB sources for the given locale, including alias expansion.
     */
    private String resolve(String key, Locale loc) {
        String val = jsonFor(loc).get(key);
        if (val == null) {
            val = dbLookup.find(key, loc).orElse(null);
        }
        if (val != null && val.startsWith("@:")) {
            String ref = val.substring(2).trim();
            return resolve(ref, loc);
        }
        return val;
    }

    /**
     * Applies simple "{name}" template substitutions using the provided parameter map.
     */
    private static String applyParams(String raw, Map<String, ?> params) {
        if (params == null || params.isEmpty()) return raw;
        Matcher m = PLACEHOLDER.matcher(raw);
        StringBuffer sb = new StringBuffer();

        while (m.find()) {
            String name = m.group(1);
            final Object value;

            if (params.containsKey(name)) {
                value = params.get(name);
            } else {
                value = "{" + name + "}";
            }

            m.appendReplacement(sb, Matcher.quoteReplacement(String.valueOf(value)));
        }
        m.appendTail(sb);
        return sb.toString();
    }
}
