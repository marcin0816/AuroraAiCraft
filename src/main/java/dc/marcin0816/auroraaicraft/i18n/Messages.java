package dc.marcin0816.auroraaicraft.i18n;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;

/** One studio has one designer. The mailbox can also read the current language off-thread. */
public final class Messages {
    private static final Map<String, Properties> CATALOGS = Map.of("pl", load("pl"), "en", load("en"));
    private volatile String language;
    private String mode;

    public Messages(String mode) {
        select(mode, Locale.getDefault());
    }

    private static Properties load(String language) {
        var properties = new Properties();
        try (var stream = Messages.class.getResourceAsStream("/lang/" + language + ".properties")) {
            properties.load(new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8));
            return properties;
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    public void select(String setting, Locale locale) {
        mode = setting.strip().toLowerCase(Locale.ROOT);
        if (!CATALOGS.containsKey(mode)) mode = "auto";
        updateLocale(locale);
    }

    public void updateLocale(Locale locale) {
        language = mode.equals("auto") ? ("pl".equals(locale.getLanguage()) ? "pl" : "en") : mode;
    }

    public String language() {
        return language;
    }

    public String text(String key, Object... args) {
        String pattern = CATALOGS.get(language).getProperty(key);
        return Objects.requireNonNull(pattern, "Missing translation: " + key).formatted(args);
    }

    public String error(Exception e) {
        if (e instanceof Problem problem) return text(problem.getMessage(), problem.args);
        return text("error.request", e.getClass().getSimpleName());
    }

    /** Keep validation independent of the language in which its result will be displayed. */
    public static final class Problem extends IllegalArgumentException {
        private final Object[] args;

        public Problem(String key, Object... args) {
            super(key);
            this.args = args;
        }
    }
}
