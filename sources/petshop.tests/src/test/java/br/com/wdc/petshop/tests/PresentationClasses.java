package br.com.wdc.petshop.tests;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import br.com.wdc.petshop.presentation.presenter.RootKeys;

/** The presentation's classes, read from where {@link RootKeys} was loaded (its classes folder or its jar). */
final class PresentationClasses {

    private static final String PACKAGE = "br.com.wdc.petshop.presentation";

    private PresentationClasses() {
    }

    /** Every class of the presentation's packages, nested ones included, not initialized. */
    static List<Class<?>> all() throws IOException, URISyntaxException, ClassNotFoundException {
        var location = Path.of(RootKeys.class.getProtectionDomain()
                .getCodeSource()
                .getLocation()
                .toURI());
        var found = new ArrayList<Class<?>>();
        if (Files.isDirectory(location)) {
            collect(location, found);
        } else {
            try (var jar = FileSystems.newFileSystem(location)) {
                collect(jar.getPath("/"), found);
            }
        }
        return found;
    }

    private static void collect(Path root, List<Class<?>> found) throws IOException, ClassNotFoundException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(root)) {
            files = walk.filter(file -> file.toString()
                    .endsWith(".class"))
                    .toList();
        }
        for (var file : files) {
            var name = root.relativize(file)
                    .toString()
                    .replace('/', '.')
                    .replaceAll("\\.class$", "");
            if (name.startsWith(PACKAGE + ".") && !name.endsWith("module-info")) {
                found.add(Class.forName(name, false, PresentationClasses.class.getClassLoader()));
            }
        }
    }
}
