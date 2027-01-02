package br.com.wdc.petshop.backend.web;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import br.com.wdc.framework.commons.log.Log;
import io.javalin.config.JavalinConfig;
import io.javalin.http.staticfiles.Location;

/**
 * The web builds under the work directory's {@code deployment/}: each folder at its own path ({@code /<folder>/}). The
 * page's addresses live in the fragment ({@code #pets?lj-unit=2}), so a build needs no fallback of its own. The root
 * goes to {@link #DEFAULT}, when it is there. A hidden file ({@code .env}, {@code .git/config}) is in a folder by
 * accident, and is not served.
 */
public final class Frontends {

    /** The web client's build: the Solid views of the remote presentation. */
    public static final String DEFAULT = "remote.web";

    private static final Log LOG = Log.getLogger(Frontends.class);

    private final Path dir;

    public Frontends(Path dir) {
        this.dir = dir;
    }

    /** The folders found, in name order; none when {@code deployment/} is missing. */
    public List<String> names() {
        if (this.dir == null || !Files.isDirectory(this.dir)) {
            return List.of();
        }
        try (var folders = Files.list(this.dir)) {
            return folders.filter(Files::isDirectory)
                    .map(folder -> folder.getFileName()
                            .toString())
                    .sorted()
                    .toList();
        } catch (IOException failed) {
            LOG.warn("The deployment folder could not be read: {}", this.dir, failed);
            return List.of();
        }
    }

    public void configure(JavalinConfig config) {
        var names = names();
        for (var name : names) {
            var folder = this.dir.resolve(name)
                    .toAbsolutePath()
                    .toString();
            config.staticFiles.add(files -> {
                // a URL path, whose separator is the slash whatever the system
                files.hostedPath = "/" + name; // NOSONAR java:S1075
                files.directory = folder;
                files.location = Location.EXTERNAL;
                files.skipFileFunction = request -> isHidden(request.getRequestURI());
            });
            LOG.info("Serving the web build /{}/ from {}", name, folder);
        }
        if (names.contains(DEFAULT)) {
            config.routes.get("/", ctx -> ctx.redirect("/" + DEFAULT + "/"));
        }
    }

    /**
     * Whether a name in {@code path}, as the request wrote it (still encoded), starts with a dot; a path that cannot be
     * decoded is taken for one.
     */
    private static boolean isHidden(String path) {
        try {
            // a '+' is itself in a path; an encoded slash or backslash separates names too
            var decoded = URLDecoder.decode(path.replace("+", "%2B"), StandardCharsets.UTF_8);
            return Stream.of(decoded.split("[/\\\\]"))
                    .anyMatch(name -> name.startsWith("."));
        } catch (IllegalArgumentException _) {
            return true;
        }
    }
}
