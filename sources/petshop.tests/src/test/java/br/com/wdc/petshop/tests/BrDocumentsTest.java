package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import br.com.wdc.petshop.api.BrDocuments;

/** The Brazilian documents and contacts, as the screens, the actions and the seed take them. */
public class BrDocumentsTest {

    @Test
    public void aCpf_hasItsTwoCheckDigits() {
        assertTrue(BrDocuments.validCpf("52998224725"));
        assertEquals("52998224725", BrDocuments.cpfCheckDigits("529982247"));
        assertFalse(BrDocuments.validCpf("52998224724"));
        assertFalse("all the same", BrDocuments.validCpf("11111111111"));
        assertFalse(BrDocuments.validCpf("5299822472"));
        assertEquals("52998224725", BrDocuments.cpf("529.982.247-25 "));
    }

    @Test
    public void aCnpj_numericOrAlphanumeric_hasItsTwoCheckDigits() {
        assertTrue(BrDocuments.validCnpj("11222333000181"));
        assertFalse(BrDocuments.validCnpj("11222333000182"));
        assertFalse("all the same", BrDocuments.validCnpj("00000000000000"));
        // the Receita Federal's example of the alphanumeric CNPJ (IN RFB 2.229/2024)
        assertTrue(BrDocuments.validCnpj("12ABC34501DE35"));
        assertEquals("12ABC34501DE35", BrDocuments.cnpjCheckDigits("12ABC34501DE"));
        assertFalse(BrDocuments.validCnpj("12ABC34501DE36"));
        assertFalse("its check digits are digits", BrDocuments.validCnpj("12ABC34501DEAB"));
        assertEquals("a field keeps letters in capitals, digits, 14", "12ABC34501DE35", BrDocuments.cnpj(
                "12.abc.345/01de-35x"));
        assertEquals("12ABC34501DE35X", BrDocuments.cnpjOf("12.abc.345/01de-35x"));
    }

    @Test
    public void anEan13_hasItsCheckDigit() {
        assertTrue(BrDocuments.validEan13("7891000315507"));
        assertEquals("7891000315507", BrDocuments.ean13CheckDigit("789100031550"));
        assertFalse(BrDocuments.validEan13("7891000315508"));
        assertFalse(BrDocuments.validEan13("789100031550"));
    }

    @Test
    public void aPhone_withoutTheCountrysCode() {
        assertEquals("11987654321", BrDocuments.phoneOf("+55 (11) 98765-4321"));
        assertEquals("11987654321", BrDocuments.phone("+55 (11) 98765-4321"));
        assertTrue(BrDocuments.validPhone("1133334444"));
        assertTrue(BrDocuments.validPhone("11987654321"));
        assertFalse(BrDocuments.validPhone("119876543"));
        assertFalse(BrDocuments.validPhone("551198765432"));
    }

    @Test
    public void aCep_andAnEmail() {
        assertEquals("01310100", BrDocuments.cep("01310-100"));
        assertTrue(BrDocuments.validCep("01310100"));
        assertFalse(BrDocuments.validCep("0131010"));
        assertTrue(BrDocuments.validEmail("ana@patas.com.br"));
        assertFalse(BrDocuments.validEmail("ana@patas"));
        assertFalse(BrDocuments.validEmail("ana @patas.com"));
        assertTrue(BrDocuments.validEmail("a@b.c"));
        assertFalse(BrDocuments.validEmail("@patas.com"));
        assertFalse(BrDocuments.validEmail("ana@@patas.com"));
        assertFalse(BrDocuments.validEmail("ana@.com"));
        assertFalse(BrDocuments.validEmail("ana@patas."));
        assertFalse(BrDocuments.validEmail(null));
        // read once: a long domain with no dot, which made the pattern backtrack, answers at once
        assertFalse(BrDocuments.validEmail("a".repeat(50_000) + "@" + "b".repeat(50_000)));
    }
}
