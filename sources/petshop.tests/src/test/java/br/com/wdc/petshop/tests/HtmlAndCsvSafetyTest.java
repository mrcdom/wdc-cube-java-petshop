package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.Test;

import br.com.wdc.petshop.api.impl.HtmlText;
import br.com.wdc.petshop.api.impl.pet.AuxNoteHtml;
import br.com.wdc.petshop.api.sale.SaleStructs.PaymentMethod;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleStatus;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleSummary;
import br.com.wdc.petshop.presentation.presenter.restricted.sales.SalesCsv;

/** What the server writes from what a user typed: a note's HTML, a text in its own HTML, a cell of a CSV. */
public class HtmlAndCsvSafetyTest {

    @Test
    public void aNote_keepsItsFormatting_andLosesWhatCouldRun() {
        assertEquals("<p>Otite <b>leve</b></p>", AuxNoteHtml.sanitized(
                "<p onclick=\"x()\">Otite <b>leve</b></p><script>alert(1)</script>"));
        assertEquals("<table><tbody><tr><td colspan=\"2\">x</td></tr></tbody></table>", AuxNoteHtml.sanitized(
                "<table><tbody><tr><td colspan=\"2\">x</td></tr></tbody></table>"));
        assertEquals("", AuxNoteHtml.sanitized(null));
    }

    @Test
    public void aStyle_keepsOnlyTheSchemasProperties() {
        assertEquals("<p style=\"color:red;text-align:center\">x</p>", AuxNoteHtml.sanitized(
                "<p style=\"color: red; text-align: center\">x</p>"));
        assertFalse(AuxNoteHtml.sanitized("<p style=\"background: url(https://evil/x.png)\">x</p>")
                .contains("url"));
        assertFalse(AuxNoteHtml.sanitized("<p style=\"width: expression(alert(1))\">x</p>")
                .contains("expression"));
        assertFalse(AuxNoteHtml.sanitized("<p style=\"position: fixed; top: 0\">x</p>")
                .contains("fixed"));
    }

    @Test
    public void aLink_goesOnlyToASafeAddress_andOpensElsewhereWithNoOpener() {
        assertFalse(AuxNoteHtml.sanitized("<a href=\"javascript:alert(1)\">x</a>")
                .contains("javascript"));
        assertFalse(AuxNoteHtml.sanitized("<a href=\"data:text/html,<script>alert(1)</script>\">x</a>")
                .contains("data:"));
        var opened = AuxNoteHtml.sanitized("<a href=\"https://example.com\" target=\"_blank\">x</a>");
        assertTrue(opened, opened.contains("rel=\"noopener noreferrer\""));
        assertTrue(AuxNoteHtml.sanitized("<a href=\"mailto:vet@example.com\">x</a>")
                .contains("href=\"mailto:vet&#64;example.com\""));
    }

    @Test
    public void anImage_inlinedOnlyAsABitmap() {
        assertTrue(AuxNoteHtml.sanitized("<img src=\"data:image/png;base64,iVBORw0KGgo=\" alt=\"x\">")
                .contains("data:image/png"));
        assertFalse(AuxNoteHtml.sanitized("<img src=\"data:image/svg+xml;base64,PHN2Zz4=\" alt=\"x\">")
                .contains("data:"));
        assertTrue(AuxNoteHtml.sanitized("<img src=\"https://example.com/x.png\" alt=\"x\">")
                .contains("https://example.com/x.png"));
    }

    @Test
    public void aText_inTheServersHtml_isEscaped_quotesIncluded() {
        assertEquals("Patas &amp; Cia &lt;b&gt; &#34;x&#34; &#39;y&#39;", HtmlText.escaped(
                "Patas & Cia <b> \"x\" 'y'"));
        assertEquals("", HtmlText.escaped(null));
    }

    @Test
    public void aSalesCsv_neverRunsAName_asAFormula() {
        var sale = new SaleSummary(7L, 1L, "+Unit", 2L, "@seller", 3L, "=HYPERLINK(\"https://evil\")",
                SaleStatus.PAID, -1250, "2026-12-01T10:30", 1, List.of(), List.of(PaymentMethod.PIX));
        var csv = new String(SalesCsv.of(List.of(sale), "en-US"), StandardCharsets.UTF_8);
        var line = csv.split("\r\n")[1];
        assertTrue(line, line.contains(";'+Unit;'@seller;\"'=HYPERLINK(\"\"https://evil\"\")\";"));
        assertTrue("a total stays a number", line.endsWith(";-12,50"));
    }
}
