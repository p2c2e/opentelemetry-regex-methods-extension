package io.github.p2c2e.otel.regexmethods;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Loads regex-based method selection rules from a config file.
 *
 * File format — one rule per line, blank and '#' lines ignored:
 *   classRegex = methodRegex
 *
 * Both sides are full Java regexes (NOT globs). The matcher uses Pattern.matches,
 * so patterns must match the entire FQCN / method name. Use .* for "any".
 *
 * Examples:
 *   com\.myco\.service\..*      = .*
 *   com\.myco\.repo\..*Repo     = (find|save|delete).*
 *   com\.myco\.controller\..*   = handle.*
 *
 * Config path is read from the system property / env var:
 *   otel.instrumentation.regex-methods.config
 *   OTEL_INSTRUMENTATION_REGEX_METHODS_CONFIG
 */
final class RuleLoader {

    private static final Logger log = Logger.getLogger(RuleLoader.class.getName());

    static final String CONFIG_PROPERTY = "otel.instrumentation.regex-methods.config";
    static final String CONFIG_ENV = "OTEL_INSTRUMENTATION_REGEX_METHODS_CONFIG";

    static final class Rule {
        final Pattern classPattern;
        final Pattern methodPattern;
        final String rawClass;
        final String rawMethod;

        Rule(Pattern classPattern, Pattern methodPattern, String rawClass, String rawMethod) {
            this.classPattern = classPattern;
            this.methodPattern = methodPattern;
            this.rawClass = rawClass;
            this.rawMethod = rawMethod;
        }
    }

    private RuleLoader() {}

    static List<Rule> load() {
        String path = System.getProperty(CONFIG_PROPERTY);
        if (path == null || path.isEmpty()) {
            path = System.getenv(CONFIG_ENV);
        }
        if (path == null || path.isEmpty()) {
            log.info("regex-methods: no config file set; extension inactive");
            return Collections.emptyList();
        }

        Path file = Paths.get(path);
        if (!Files.isReadable(file)) {
            log.warning("regex-methods: config file not readable: " + file);
            return Collections.emptyList();
        }

        List<Rule> rules = new ArrayList<>();
        try (BufferedReader r = Files.newBufferedReader(file)) {
            String line;
            int lineNo = 0;
            while ((line = r.readLine()) != null) {
                lineNo++;
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;

                int eq = trimmed.indexOf('=');
                if (eq < 0) {
                    log.warning("regex-methods: line " + lineNo + " missing '=': " + trimmed);
                    continue;
                }
                String classRegex = trimmed.substring(0, eq).trim();
                String methodRegex = trimmed.substring(eq + 1).trim();

                try {
                    Pattern cp = Pattern.compile(classRegex);
                    Pattern mp = Pattern.compile(methodRegex);
                    rules.add(new Rule(cp, mp, classRegex, methodRegex));
                } catch (PatternSyntaxException e) {
                    log.log(Level.WARNING,
                            "regex-methods: invalid regex on line " + lineNo + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            log.log(Level.WARNING, "regex-methods: failed to read " + file, e);
            return Collections.emptyList();
        }

        log.info("regex-methods: loaded " + rules.size() + " rules from " + file);
        return Collections.unmodifiableList(rules);
    }
}
