package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.Test;

/**
 * A scope's event is bound to the presenter's method of its name (framework ADR 0045): {@code onXxx.bind(this::onXxx)}.
 * A row's event, which names no row, may hand its row to that method: {@code onXxx.bind(() -> onXxx(row))}. A form
 * field's reaction is the method named like the field (framework ADR 0126): {@code xxx.onInput(this::onXxx)}.
 */
public class EventBindingTest {

    private static final Path SOURCES = Path.of("../petshop.presentation/src/main/java");

    private static final Pattern BIND = Pattern.compile("\\.(on\\w+)(?:\\(\\))?\\s*\\.bind\\(");

    private static final Pattern ON_INPUT = Pattern.compile("\\.(\\w+)\\s*\\.onInput\\(");

    @Test
    public void everyEvent_isBoundToTheMethodOfItsName() throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(SOURCES)) {
            files = walk.filter(file -> file.toString()
                    .endsWith(".java"))
                    .toList();
        }
        var bindings = 0;
        var wrong = new ArrayList<String>();
        for (var file : files) {
            var text = Files.readString(file);
            var found = BIND.matcher(text);
            while (found.find()) {
                bindings++;
                var event = found.group(1);
                var argument = argumentAt(text, found.end()).replaceAll("\\s+", " ")
                        .strip();
                var named = argument.equals("this::" + event);
                var row = argument.matches("\\(\\) -> " + event + "\\(\\w+\\)");
                if (!named && !row) {
                    wrong.add(SOURCES.relativize(file) + ": " + event + " <- " + argument);
                }
            }
        }
        assertTrue("no binding found under " + SOURCES.toAbsolutePath(), bindings > 300);
        assertEquals("an event bound to other than the method of its name", List.of(), wrong);
    }

    @Test
    public void everyFieldsReaction_isTheMethodNamedLikeTheField() throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(SOURCES)) {
            files = walk.filter(file -> file.toString()
                    .endsWith(".java"))
                    .toList();
        }
        var reactions = 0;
        var wrong = new ArrayList<String>();
        for (var file : files) {
            var text = Files.readString(file);
            var found = ON_INPUT.matcher(text);
            while (found.find()) {
                reactions++;
                var field = found.group(1);
                var argument = argumentAt(text, found.end()).replaceAll("\\s+", " ")
                        .strip();
                var expected = "this::on" + Character.toUpperCase(field.charAt(0)) + field.substring(1);
                if (!argument.equals(expected)) {
                    wrong.add(SOURCES.relativize(file) + ": " + field + " <- " + argument);
                }
            }
        }
        assertTrue("no reaction found under " + SOURCES.toAbsolutePath(), reactions > 30);
        assertEquals("a field's reaction other than the method named like it", List.of(), wrong);
    }

    /** The text up to the parenthesis that closes the one before {@code from}. */
    private static String argumentAt(String text, int from) {
        var depth = 1;
        var at = from;
        while (depth > 0) {
            var c = text.charAt(at++);
            depth += c == '(' ? 1 : c == ')' ? -1 : 0;
        }
        return text.substring(from, at - 1);
    }
}
