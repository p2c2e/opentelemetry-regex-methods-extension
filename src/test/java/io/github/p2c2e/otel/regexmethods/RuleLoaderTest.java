package io.github.p2c2e.otel.regexmethods;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RuleLoaderTest {

    @TempDir
    Path tmp;

    @BeforeEach
    void clearProperty() {
        System.clearProperty(RuleLoader.CONFIG_PROPERTY);
    }

    @AfterEach
    void restoreProperty() {
        System.clearProperty(RuleLoader.CONFIG_PROPERTY);
    }

    @Test
    void noConfigSet_returnsEmpty() {
        List<RuleLoader.Rule> rules = RuleLoader.load();
        assertTrue(rules.isEmpty());
    }

    @Test
    void missingFile_returnsEmpty() {
        System.setProperty(RuleLoader.CONFIG_PROPERTY, tmp.resolve("does-not-exist.rules").toString());
        List<RuleLoader.Rule> rules = RuleLoader.load();
        assertTrue(rules.isEmpty());
    }

    @Test
    void parsesValidRules() throws IOException {
        Path file = writeRules(
                "com\\.myco\\.service\\..*              = .*",
                "com\\.myco\\.repo\\..*Repository       = (find|save|delete).*",
                "com\\.myco\\.controller\\..*Controller = handle.*");

        System.setProperty(RuleLoader.CONFIG_PROPERTY, file.toString());
        List<RuleLoader.Rule> rules = RuleLoader.load();

        assertEquals(3, rules.size());

        RuleLoader.Rule svc = rules.get(0);
        assertTrue(svc.classPattern.matcher("com.myco.service.OrderService").matches());
        assertTrue(svc.methodPattern.matcher("anything").matches());

        RuleLoader.Rule repo = rules.get(1);
        assertTrue(repo.classPattern.matcher("com.myco.repo.OrderRepository").matches());
        assertTrue(repo.methodPattern.matcher("findById").matches());
        assertTrue(repo.methodPattern.matcher("saveAll").matches());
        assertFalse(repo.methodPattern.matcher("handle").matches());
    }

    @Test
    void ignoresBlankAndCommentLines() throws IOException {
        Path file = writeRules(
                "# a comment",
                "",
                "   ",
                "com\\.a\\..* = run.*",
                "# trailing comment");

        System.setProperty(RuleLoader.CONFIG_PROPERTY, file.toString());
        List<RuleLoader.Rule> rules = RuleLoader.load();

        assertEquals(1, rules.size());
        assertTrue(rules.get(0).classPattern.matcher("com.a.Foo").matches());
    }

    @Test
    void skipsLinesMissingEquals() throws IOException {
        Path file = writeRules(
                "this has no equals sign",
                "com\\.b\\..* = do.*");

        System.setProperty(RuleLoader.CONFIG_PROPERTY, file.toString());
        List<RuleLoader.Rule> rules = RuleLoader.load();

        assertEquals(1, rules.size());
        assertTrue(rules.get(0).methodPattern.matcher("doThing").matches());
    }

    @Test
    void skipsLinesWithInvalidRegex() throws IOException {
        Path file = writeRules(
                "com\\.c\\.[ = whatever",      // unclosed character class on left
                "com\\.d\\..* = [",             // unclosed character class on right
                "com\\.e\\..* = ok.*");         // valid

        System.setProperty(RuleLoader.CONFIG_PROPERTY, file.toString());
        List<RuleLoader.Rule> rules = RuleLoader.load();

        assertEquals(1, rules.size());
        assertTrue(rules.get(0).classPattern.matcher("com.e.Thing").matches());
    }

    @Test
    void matchesRequireFullString() throws IOException {
        // Pattern.matches semantics - anchor is implicit.
        Path file = writeRules("com\\.myco\\..*Service = run");
        System.setProperty(RuleLoader.CONFIG_PROPERTY, file.toString());
        List<RuleLoader.Rule> rules = RuleLoader.load();

        assertEquals(1, rules.size());
        RuleLoader.Rule r = rules.get(0);
        assertTrue(r.methodPattern.matcher("run").matches());
        assertFalse(r.methodPattern.matcher("runFast").matches(), "partial match should not count");
        assertTrue(r.classPattern.matcher("com.myco.OrderService").matches());
        assertFalse(r.classPattern.matcher("org.myco.OrderService").matches());
    }

    @Test
    void emptyPropertyFallsBackToEnv() {
        // Empty property value should be treated as unset.
        System.setProperty(RuleLoader.CONFIG_PROPERTY, "");
        List<RuleLoader.Rule> rules = RuleLoader.load();
        assertTrue(rules.isEmpty());
    }

    @Test
    void preservesRawPatternStrings() throws IOException {
        Path file = writeRules("com\\.x\\..* = foo.*");
        System.setProperty(RuleLoader.CONFIG_PROPERTY, file.toString());
        List<RuleLoader.Rule> rules = RuleLoader.load();

        assertEquals(1, rules.size());
        assertEquals("com\\.x\\..*", rules.get(0).rawClass);
        assertEquals("foo.*", rules.get(0).rawMethod);
    }

    private Path writeRules(String... lines) throws IOException {
        Path file = tmp.resolve("methods.rules");
        Files.write(file, List.of(lines));
        return file;
    }
}
