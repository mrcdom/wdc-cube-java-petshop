package br.com.wdc.petshop.scripts.codegen;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import br.com.wdc.framework.codegen.GenerateDesignTokens;
import br.com.wdc.framework.codegen.GenerateMessages;

/**
 * The pet shop's configuration of the framework's generators ({@code framework-codegen}), every path from
 * {@code sources/}:
 *
 * <ul>
 * <li>{@link #messages()}: the UI texts of {@code petshop.i18n/src/main/catalog} (pt-BR, en-US, it-IT), for Java and
 * for the web client ({@code petshop.web/src/generated/messages.ts});</li>
 * <li>{@link #tokens()}: the design tokens of {@code petshop.design/src/main/tokens}, the dark theme and the compact
 * density as modes, for Java and the web client's CSS ({@code petshop.web/src/styles/generated/tokens.css}).</li>
 * </ul>
 * <p>
 * The generated files are committed; the guard tests of {@code petshop.tests} fail while one is stale. Run from
 * {@code sources/}, every generator or the ones named ({@code messages}, {@code tokens}):
 * </p>
 *
 * <pre>
 * mvn -q install -DskipTests &amp;&amp; mvn -q -pl petshop.scripts exec:java -Dexec.args="messages"
 * </pre>
 */
public final class PetshopCodegen {

    /** The web client: its generated files live under {@code src/}. */
    private static final String WEB = "petshop.web/";

    private PetshopCodegen() {
    }

    public static void main(String[] args) {
        var all = args.length == 0;
        var asked = List.of(args);
        if (all || asked.contains("messages")) {
            System.out.println("Messages: " + GenerateMessages.render(messages())
                    .write());
        }
        if (all || asked.contains("tokens")) {
            System.out.println("Design tokens: " + GenerateDesignTokens.render(tokens())
                    .write());
        }
    }

    /** {@code sources/}, found from the working directory: the build's, or a module's under it. */
    public static Path sources() {
        var here = Path.of("")
                .toAbsolutePath()
                .normalize();
        for (var dir = here; dir != null; dir = dir.getParent()) {
            if (Files.isDirectory(dir.resolve("petshop.i18n")) && Files.isDirectory(dir.resolve("petshop.scripts"))) {
                return dir;
            }
        }
        throw new IllegalStateException("sources/ is not above " + here);
    }

    /** The UI texts. */
    public static GenerateMessages.Config messages() {
        var i18n = Path.of("petshop.i18n/src/main/java/br/com/wdc/petshop/i18n");
        return new GenerateMessages.Config(sources())
                .withCatalog(Path.of("petshop.i18n/src/main/catalog"))
                .withCatalogLabel("petshop.i18n/src/main/catalog")
                .withName("the pet shop")
                .withTextsClass("PetshopMessages")
                .withFactoriesClass("Messages")
                .withJavaTexts(i18n, "br.com.wdc.petshop.i18n")
                .withJavaFactories(i18n, "br.com.wdc.petshop.i18n")
                .withTypeScript(Path.of(WEB + "src/generated/messages.ts"));
    }

    /** The design tokens, with the dark theme and the compact density. */
    public static GenerateDesignTokens.Config tokens() {
        return new GenerateDesignTokens.Config(sources())
                .withSource(Path.of("petshop.design/src/main/tokens/tokens.json"))
                .withSourceLabel("petshop.design/src/main/tokens/tokens.json")
                .withPrefix("petshop")
                .withClassName("PetshopTokens")
                .withTitle("The pet shop's design tokens")
                .withJava(Path.of("petshop.design/src/main/java/br/com/wdc/petshop/design"), "br.com.wdc.petshop.design")
                .withCss(Path.of(WEB + "src/styles/generated/tokens.css"))
                .withMode("dark", "[data-theme=\"dark\"]")
                .withMode("compact", "[data-density=\"compact\"]");
    }
}
