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
 * A row's event, which names no row, may hand its row to that method: {@code onXxx.bind(() -> onXxx(row))}.
 */
public class EventBindingTest {

    private static final Path SOURCES = Path.of("../petshop.presentation/src/main/java");

    private static final Pattern BIND = Pattern.compile("\\.(on\\w+)(?:\\(\\))?\\s*\\.bind\\(");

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
