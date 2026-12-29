package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.math.BigDecimal;

import org.junit.Test;

import br.com.wdc.petshop.i18n.TypedNumbers;

/** Numbers as a person types them, in each language's way, and as a screen writes them back. */
public class TypedNumbersTest {

    @Test
    public void inPortugueseAndItalian_theCommaIsTheDecimal_andTheDotGroups() {
        for (var language : new String[] { "pt-BR", "it-IT" }) {
            assertEquals(new BigDecimal("1234.56"), TypedNumbers.of("1.234,56", language));
            assertEquals(new BigDecimal("12.5"), TypedNumbers.of("12,5", language));
            assertEquals("a well grouped number is whole", new BigDecimal("1234"), TypedNumbers.of("1.234", language));
            assertEquals(new BigDecimal("1234567"), TypedNumbers.of("1.234.567", language));
            assertEquals("a dot that groups nothing is the decimal", new BigDecimal("12.5"), TypedNumbers.of("12.5",
                    language));
            assertEquals(new BigDecimal("0.5"), TypedNumbers.of(",5", language));
        }
    }

    @Test
    public void inEnglish_theDotIsTheDecimal_andTheCommaGroups() {
        assertEquals(new BigDecimal("1234.56"), TypedNumbers.of("1,234.56", "en-US"));
        assertEquals(new BigDecimal("1.234"), TypedNumbers.of("1.234", "en-US"));
        assertEquals(new BigDecimal("1234"), TypedNumbers.of("1,234", "en-US"));
        assertEquals("a comma that groups nothing is the decimal", new BigDecimal("12.50"), TypedNumbers.of("12,50",
                "en-US"));
    }

    @Test
    public void takesASignTheCurrencyAndSpaces_andNothingElse() {
        assertEquals(new BigDecimal("-5"), TypedNumbers.of("-5", "pt-BR"));
        assertEquals(new BigDecimal("12.5"), TypedNumbers.of(" R$ 12,5 ", "pt-BR"));
        assertEquals(new BigDecimal("1234.5"), TypedNumbers.of("R$ 1.234,5", "pt-BR"));
        for (var wrong : new String[] { "", " ", "-", ",", "1e3", "0x1p3", "12f", "NaN", "Infinity", "1,2,3", "1.23.4",
                "12.34,5,6", "1.2345,6", "abc", "--1", "9999999999999999" }) {
            assertNull(wrong, TypedNumbers.of(wrong, "pt-BR"));
        }
        assertNull(TypedNumbers.of(null, "pt-BR"));
    }

    @Test
    public void anAmount_isInCents_neverNegative_neverRounded() {
        assertEquals(Integer.valueOf(123456), TypedNumbers.cents("1.234,56", "pt-BR"));
        assertEquals("the bug of R$ 1,23 for 1.234", Integer.valueOf(123400), TypedNumbers.cents("1.234", "pt-BR"));
        assertEquals(Integer.valueOf(1250), TypedNumbers.cents("R$ 12,5", "pt-BR"));
        assertEquals(Integer.valueOf(123450), TypedNumbers.cents("1,234.50", "en-US"));
        assertEquals(Integer.valueOf(1250), TypedNumbers.cents("12.500", "en-US"));
        assertNull("a negative is refused, not taken as positive", TypedNumbers.cents("R$ -5", "pt-BR"));
        assertNull("three decimals are refused, not rounded", TypedNumbers.cents("12,555", "pt-BR"));
        assertNull("beyond an int", TypedNumbers.cents("99.999.999,99", "pt-BR"));
    }

    @Test
    public void aProgramsNumber_isPlain() {
        assertEquals(new BigDecimal("-12.5"), TypedNumbers.plain("-12.5"));
        assertEquals(Integer.valueOf(1250), TypedNumbers.plainCents("12.50"));
        assertNull(TypedNumbers.plain("12,5"));
        assertNull(TypedNumbers.plain("1e3"));
        assertNull(TypedNumbers.plainCents("12.555"));
    }

    @Test
    public void aWholeNumber_isWithinItsBounds() {
        assertEquals(Integer.valueOf(12), TypedNumbers.whole(" 12 ", 1, 100));
        assertEquals(Integer.valueOf(-3), TypedNumbers.whole("-3", -10, 10));
        assertNull(TypedNumbers.whole("0", 1, 100));
        assertNull(TypedNumbers.whole("101", 1, 100));
        assertNull(TypedNumbers.whole("1.5", 1, 100));
        assertNull(TypedNumbers.whole("99999999999", 1, 100));
    }

    @Test
    public void anAmount_isWrittenForAField_inTheLanguagesWay() {
        assertEquals("12,50", TypedNumbers.reais(1250, "pt-BR"));
        assertEquals("1234,56", TypedNumbers.reais(123456, "it-IT"));
        assertEquals("12.50", TypedNumbers.reais(1250, "en-US"));
        assertEquals("0,05", TypedNumbers.reais(5, "pt-BR"));
    }
}
