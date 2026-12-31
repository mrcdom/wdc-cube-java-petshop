package br.com.wdc.petshop.tests;

import org.junit.Test;

import br.com.wdc.framework.codegen.GenerateDesignTokens;
import br.com.wdc.framework.codegen.GenerateJooqSchema;
import br.com.wdc.framework.codegen.GenerateMessages;
import br.com.wdc.framework.codegen.GenerateOpenApi;
import br.com.wdc.framework.codegen.GenerateViewContract;
import br.com.wdc.petshop.scripts.codegen.PetshopCodegen;

/**
 * The generated files are committed: each test fails while one is stale, missing or left over, and names the generator
 * that writes it again ({@link PetshopCodegen}).
 */
public class GeneratedFilesTest {

    /**
     * The UI texts: also checks the catalog itself (every language with every key, the same placeholders and types,
     * {@code other} in each plural and select).
     */
    @Test
    public void theTextsAreFresh() {
        GenerateMessages.render(PetshopCodegen.messages())
                .assertFresh();
    }

    /** The remote views' contract: a state type and an emitter per scope of the presentation, for the web client. */
    @Test
    public void theViewContractIsFresh() {
        GenerateViewContract.render(PetshopCodegen.viewContract())
                .assertFresh();
    }

    /** {@code docs/openapi.json}: the actions as the server serves them. */
    @Test
    public void theApiDocumentIsFresh() {
        GenerateOpenApi.render(PetshopCodegen.openApi())
                .assertFresh();
    }

    /**
     * The jOOQ classes: generated again from the schema {@code DBCreate} makes in an empty database of the run's
     * PostgreSQL, and compared with the committed ones (framework ADR 0157).
     */
    @Test
    public void theJooqClassesAreFresh() throws Exception {
        try (var database = TestDatabase.empty()) {
            GenerateJooqSchema.assertFresh(PetshopCodegen.jooqSchema(database.url(), database.user,
                    database.password));
        }
    }

    /** The design tokens, the dark theme and the compact density included. */
    @Test
    public void theDesignTokensAreFresh() {
        GenerateDesignTokens.render(PetshopCodegen.tokens())
                .assertFresh();
    }
}
