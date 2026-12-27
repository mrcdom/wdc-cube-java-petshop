package br.com.wdc.petshop.scripts.database;

import java.util.List;

import org.jooq.DSLContext;

import br.com.wdc.framework.migration.Migration;

/**
 * The order of the texts in each language (pet shop D31): ICU collations with the numbers in their value
 * ({@code kn}), so "1 kg, 2,5 kg, 10,1 kg" come in that order, as the TypeScript pet shop's
 * {@code Intl.Collator(language, { numeric: true })} sorts them; accents and case only break ties.
 */
public final class Migration0010Collations implements Migration {

    private final DSLContext dsl;

    public Migration0010Collations(DSLContext dsl) {
        this.dsl = dsl;
    }

    @Override
    public List<Step> steps() {
        return List.of(Migration.step("step01_collations", this::collations));
    }

    private void collations() {
        this.dsl.execute("CREATE COLLATION IF NOT EXISTS PETSHOP_EN (provider = icu, locale = 'en-US-u-kn')");
        this.dsl.execute("CREATE COLLATION IF NOT EXISTS PETSHOP_PT (provider = icu, locale = 'pt-BR-u-kn')");
        this.dsl.execute("CREATE COLLATION IF NOT EXISTS PETSHOP_IT (provider = icu, locale = 'it-IT-u-kn')");
    }
}
