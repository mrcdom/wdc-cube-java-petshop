package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import br.com.wdc.framework.cube.CubeKeys;
import org.junit.Test;

/**
 * The places' keys share one address and one intent: each {@code XxxKeys} has a {@code PREFIX} of its own, and every
 * parameter ({@code P}) and attribute ({@code A}) it names starts with it, so that no two places read or write the same
 * name.
 */
public class KeysPrefixTest {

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
    // the names' holders are the nested classes each keys names P and A: known only by their names
    @SuppressWarnings("java:S1872")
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

    /** The presentation's subclasses of {@link CubeKeys}. */
    private static List<Class<?>> keysClasses() throws IOException, URISyntaxException, ClassNotFoundException {
        return PresentationClasses.all()
                .stream()
                .filter(type -> CubeKeys.class.isAssignableFrom(type) && !type.isInterface())
                .toList();
    }
}
