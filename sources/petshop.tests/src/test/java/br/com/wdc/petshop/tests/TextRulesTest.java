package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import br.com.wdc.petshop.i18n.Collation;
import br.com.wdc.petshop.presentation.TypedText;

/** A text a field keeps, a search, and the order of texts in a language, as the database sorts them. */
public class TextRulesTest {

    @Test
    public void aCut_countsCharactersAsAPersonDoes() {
        assertEquals("Rex", TypedText.cut("Rex 🐶", 3));
        assertEquals("an emoji is never split in half", "Rex 🐶", TypedText.cut("Rex 🐶🐱", 5));
        assertEquals("", TypedText.cut(null, 3));
        assertEquals("Ana", TypedText.cut("Ana", 80));
    }

    @Test
    public void aSearch_isTrimmed_andNoneWhenBlank() {
        assertEquals("ração", TypedText.search("  ração "));
        assertNull(TypedText.search("   "));
        assertNull(TypedText.search(null));
        assertEquals(TypedText.MAX_SEARCH, TypedText.search("x".repeat(200))
                .length());
    }

    @Test
    public void theOrder_numbersByValue_accentsAndCaseOnlyBreakingTies() {
        var names = new ArrayList<>(List.of("Ração 10 kg", "ração 2 kg", "Ração 2 kg", "Racao 3 kg", "Bola"));
        names.sort(Collation.of("pt-BR"));
        assertEquals(List.of("Bola", "ração 2 kg", "Ração 2 kg", "Racao 3 kg", "Ração 10 kg"), names);
        var order = Collation.of("en-US");
        assertTrue(order.compare("Item 9", "Item 10") < 0);
        assertTrue("leading zeros by value", order.compare("Lote 007", "Lote 8") < 0);
        assertTrue("none after any text", order.compare(null, "a") > 0);
    }
}
