package br.com.wdc.petshop.scripts.codegen;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;

import br.com.wdc.framework.codegen.GenerateDesignTokens;
import br.com.wdc.framework.codegen.GenerateJooqSchema;
import br.com.wdc.framework.codegen.GenerateMessages;
import br.com.wdc.framework.codegen.GenerateOpenApi;
import br.com.wdc.framework.codegen.GenerateViewContract;
import br.com.wdc.petshop.api.PetshopApi;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.scripts.database.DBCreate;
import br.com.wdc.petshop.scripts.database.ScratchDatabase;

/**
 * The pet shop's configuration of the framework's generators ({@code framework-codegen}), every path from
 * {@code sources/}:
 *
 * <ul>
 * <li>{@link #messages()}: the UI texts of {@code petshop.i18n/src/main/catalog} (pt-BR, en-US, it-IT), for Java and
 * for the web client ({@code petshop.web/src/generated/messages.ts});</li>
 * <li>{@link #tokens()}: the design tokens of {@code petshop.design/src/main/tokens}, the dark theme and the compact
 * density as modes, for Java and the web client's CSS ({@code petshop.web/src/styles/generated/tokens.css});</li>
 * <li>{@link #openApi()}: {@code docs/openapi.json}, from the actions' contracts, as the server serves them at
 * {@code /api};</li>
 * <li>{@link #jooqSchema}: the jOOQ classes of {@code petshop.persistence}, from the schema {@link DBCreate} makes in a
 * database of its own ({@link ScratchDatabase}), dropped afterwards.</li>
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

    /** The framework's sources, in the read-only clone the web build takes the bridges from. */
    private static final String FRAMEWORK = "../.opencode/vendor/wdc-cube-java/fontes/br.com.wdc.framework/";

    private PetshopCodegen() {
    }

    // a command line's report is its standard output
    @SuppressWarnings("java:S106")
    public static void main(String[] args) throws Exception {
        var all = args.length == 0;
        var asked = List.of(args);
        if (all || asked.contains("contract")) {
            System.out.println("View contract: " + GenerateViewContract.render(viewContract())
                    .write());
        }
        if (all || asked.contains("messages")) {
            System.out.println("Messages: " + GenerateMessages.render(messages())
                    .write());
        }
        if (all || asked.contains("tokens")) {
            System.out.println("Design tokens: " + GenerateDesignTokens.render(tokens())
                    .write());
        }
        if (all || asked.contains("openapi")) {
            System.out.println("OpenAPI: " + GenerateOpenApi.render(openApi())
                    .write());
        }
        if (asked.contains("jooq")) {
            try (var scratch = new ScratchDatabase("petshop_codegen")) {
                GenerateJooqSchema.run(jooqSchema(scratch));
            }
            System.out.println("jOOQ: petshop.persistence/src/main/java/" + SCHEME.replace('.', '/'));
        }
    }

    /** {@code docs/openapi.json}: the actions as the server serves them, at {@code /api}. */
    public static GenerateOpenApi.Config openApi() {
        return openApi(sources()).withTarget(Path.of("../docs/openapi.json"));
    }

    /** The document the server serves at {@code /openapi.json}. */
    public static String openApiJson() {
        return GenerateOpenApi.toJson(openApi(Path.of("")));
    }

    private static GenerateOpenApi.Config openApi(Path base) {
        return new GenerateOpenApi.Config(base)
                .withContracts(PetshopApi.ALL)
                .withInfo(new Info()
                        .title("Patas & Cia API")
                        .version("1.0.0")
                        .license(new License().name("MIT")
                                .url("https://opensource.org/license/mit"))
                        .description("""
                                The pet shop's actions: each one a use case at a route of its own under `/api`, for \
                                the user the token names. Every client calls them: the remote views' presentation \
                                inside the server, and anyone else over HTTP.

                                **Errors.** Every failure answers its status with `{"code", "message", "params"}` \
                                (`ApiErrorBody`); `code` is `subject.NAME` or one of the common ones (`api.*`). Each \
                                operation lists the ones it may answer.

                                **Security.** Every action requires `Authorization: Bearer <accessToken>`, but the \
                                session's, which give it (`POST /api/auth/challenge`, then `POST /api/auth/login`).

                                **Language and time zone.** Send `Accept-Language` and `X-Time-Zone`: texts and days \
                                follow them (`en-US`, `pt-BR`, `it-IT`).
                                """))
                .withTag("account", "The account's door: a forgotten password.")
                .withTag("profile", "Who is signed in: the profile, the avatar, the units.")
                .withTag("unit", "The chain's stores: their details, hours and holidays.")
                .withTag("user", "The staff: the users, their profiles and stores.")
                .withTag("customer", "The customers, and the CEP directory their addresses come from.")
                .withTag("pet", "The pets: their records, vaccines, medical notes and photos; the species and breeds.")
                .withTag("visit", "The schedule: the visits, the professionals' free times, the stores' opening hours.")
                .withTag("service", "The services and their prices by size.")
                .withTag("catalog", "The products, their categories, tags and import.")
                .withTag("stock", "The stock: its levels by store, its movements and counts.")
                .withTag("supplier", "The suppliers and their purchase orders.")
                .withTag("sale", "The sales: the point of sale, the payments, the receipts.")
                .withTag("cash", "The cash registers: opening, withdrawals and closing.")
                .withTag("campaign", "The e-mail campaigns: their content, audience and scheduling.")
                .withTag("report", "The reports and the dashboard: the numbers of a period.")
                .withTag("file", "The stored files: uploads and downloads.")
                .withTag("task", "An action carried out in the background, asked with Prefer: respond-async.")
                .withTag("session", "Signing in (SCRAM-SHA-256), resuming, renewing and ending a session.");
    }

    /** The package of the jOOQ classes. */
    public static final String SCHEME = "br.com.wdc.petshop.persistence.scheme";

    /**
     * The jOOQ classes, from the schema {@link DBCreate} makes in {@code scratch}. The migration log and the sign-in's
     * tables are the framework's, reached by name: they get none.
     */
    public static GenerateJooqSchema.Config jooqSchema(ScratchDatabase scratch) {
        return jooqSchema(scratch.url(), scratch.user(), scratch.password());
    }

    /** {@link #jooqSchema(ScratchDatabase)}, in the empty database at {@code url}: a test's, to check them fresh. */
    public static GenerateJooqSchema.Config jooqSchema(String url, String user, String password) {
        return new GenerateJooqSchema.Config(sources())
                .withJdbc(url, user, password)
                .withInputSchema("public")
                .withExcludes("en_migration_log|sq_migration_log|en_user_session|en_auth_nonce|en_login_failure"
                        + "|en_persistent_login|sq_.*session.*|sq_auth.*|sq_login.*|sq_persistent.*")
                .withPrepare(connection -> new DBCreate()
                        .withConnection(connection)
                        .withoutSeed()
                        .run())
                .withTarget(Path.of("petshop.persistence/src/main/java"), SCHEME);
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

    /**
     * The remote views' contract of the presentation's scopes, in TypeScript for the web client: a state type and an
     * emitter per scope, importing the bridge as {@code @root/bridge}. The framework's scopes (the confirmation, the
     * alert) are read from the framework's sources in the vendor clone, which the web build also uses.
     */
    public static GenerateViewContract.Config viewContract() {
        return new GenerateViewContract.Config(sources())
                .withPresentation(PetshopApplication.class.getPackageName())
                .withClassLoader(PetshopApplication.class.getClassLoader())
                .withDialogMessage(Message.class)
                .withSources(Path.of("petshop.presentation/src/main/java"), Path.of("petshop.api/src/main/java"),
                        Path.of(
                                "petshop.i18n/src/main/java"),
                        Path.of(FRAMEWORK + "br.com.wdc.framework.cube/src/main/java"))
                .withTypeScript(Path.of(WEB + "src/generated/contract"))
                .withBridgeImport("@root/bridge");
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
                .withJava(Path.of("petshop.design/src/main/java/br/com/wdc/petshop/design"),
                        "br.com.wdc.petshop.design")
                .withCss(Path.of(WEB + "src/styles/generated/tokens.css"))
                .withMode("dark", "[data-theme=\"dark\"]")
                .withMode("compact", "[data-density=\"compact\"]");
    }
}
