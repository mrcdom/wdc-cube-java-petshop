package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.net.URISyntaxException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import org.junit.Test;

import br.com.wdc.framework.cube.CubeKeys;
import br.com.wdc.petshop.presentation.presenter.RootKeys;

/**
 * The places' keys share one address and one intent: each {@code XxxKeys} has a {@code PREFIX} of its own, and every
 * parameter ({@code P}) and attribute ({@code A}) it names starts with it, so that no two places read or write the same
 * name.
 */
public class KeysPrefixTest {

    private static final String PACKAGE = "br.com.wdc.petshop.presentation";

    @Test
    public void everyKeysClass_hasAPrefixOfItsOwn() throws Exception {
        var owners = new TreeMap<String, List<String>>();
        for (var keys : keysClasses()) {
            owners.computeIfAbsent(prefixOf(keys), _ -> new ArrayList<>())
                    .add(keys.getSimpleName());
        }
        var repeated = new TreeMap<String, List<String>>();
        owners.forEach((prefix, classes) -> {
            if (classes.size() > 1) {
                repeated.put(prefix, classes);
            }
        });
        assertTrue("no keys class found", owners.size() > 40);
        assertEquals("a prefix taken by two keys classes", Map.of(), repeated);
    }

    @Test
    public void everyNameOfAKeysClass_startsWithItsPrefix() throws Exception {
        var wrong = new ArrayList<String>();
        for (var keys : keysClasses()) {
            var prefix = prefixOf(keys);
            for (var holder : keys.getDeclaredClasses()) {
                if (!holder.getSimpleName()
                        .equals("P")
                        && !holder.getSimpleName()
                                .equals("A")) {
                    continue;
                }
                for (Field field : holder.getDeclaredFields()) {
                    if (field.getType() != String.class || !Modifier.isStatic(field.getModifiers())) {
                        continue;
                    }
                    field.setAccessible(true);
                    var name = (String) field.get(null);
                    if (!name.startsWith(prefix + "-")) {
                        wrong.add(keys.getSimpleName() + "." + holder.getSimpleName() + "." + field.getName() + " = "
                                + name);
                    }
                }
            }
        }
        assertEquals("a name outside its class's prefix", List.of(), wrong);
    }

    private static String prefixOf(Class<?> keys) throws ReflectiveOperationException {
        var field = keys.getDeclaredField("PREFIX");
        field.setAccessible(true);
        return (String) field.get(null);
    }

    /** The presentation's subclasses of {@link CubeKeys}, read from the classes beside {@link RootKeys}. */
    private static List<Class<?>> keysClasses() throws IOException, URISyntaxException, ClassNotFoundException {
        var location = Path.of(RootKeys.class.getProtectionDomain()
                .getCodeSource()
                .getLocation()
                .toURI());
        var found = new ArrayList<Class<?>>();
        if (Files.isDirectory(location)) {
            collect(location, location, found);
        } else {
            try (var jar = FileSystems.newFileSystem(location)) {
                var root = jar.getPath("/");
                collect(root, root, found);
            }
        }
        return found;
    }

    private static void collect(Path root, Path from, List<Class<?>> found) throws IOException, ClassNotFoundException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(from)) {
            files = walk.filter(file -> file.toString()
                    .endsWith("Keys.class"))
                    .toList();
        }
        for (var file : files) {
            var name = root.relativize(file)
                    .toString()
                    .replace('/', '.')
                    .replaceAll("\\.class$", "");
            if (!name.startsWith(PACKAGE)) {
                continue;
            }
            var type = Class.forName(name, false, KeysPrefixTest.class.getClassLoader());
            if (CubeKeys.class.isAssignableFrom(type) && !type.isInterface()) {
                found.add(type);
            }
        }
    }
}
