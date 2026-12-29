package br.com.wdc.petshop.api.impl.sale;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Currency;
import java.util.Locale;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.framework.commons.lang.Coded;
import br.com.wdc.petshop.api.impl.HtmlText;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.sale.SaleReceiptGet;
import br.com.wdc.petshop.domain.sale.Sale;
import br.com.wdc.petshop.domain.sale.SaleStatus;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.i18n.Message;

/** A sale's receipt: a whole HTML document, in the request's language (the data stay as they are). */
public final class SaleReceiptGetImpl implements ApiCall<SaleReceiptGet, byte[]> {

    private final ApiContext context;

    private final Repos repos;

    SaleReceiptGetImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public byte[] run(SaleReceiptGet action) {
        this.context.requireUser();
        var sales = this.repos.sales();
        var projection = AuxSaleRows.detailProjection(sales)
                .withUnit(new Unit()
                        .withId(PV.i64)
                        .withName(PV.str)
                        .withCity(PV.str)
                        .withState(PV.str));
        var sale = new AuxSaleLookup(this.context).find(action.saleId(), projection);
        return html(sale, this.context.language()).getBytes(StandardCharsets.UTF_8);
    }

    static String html(Sale sale, String language) {
        var locale = Locale.forLanguageTag(language);
        var money = NumberFormat.getCurrencyInstance(locale);
        money.setCurrency(Currency.getInstance("BRL"));
        var when = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)
                .withLocale(locale);
        var detail = AuxSaleRows.detailOf(sale);
        var summary = detail.sale();
        var unit = sale.unit();
        var lines = new StringBuilder();
        for (var item : detail.items()) {
            lines.append("<tr><td>")
                    .append(HtmlText.escaped(item.name()))
                    .append("</td>")
                    .append(number("td", String.valueOf(item.quantity())))
                    .append(number("td", money.format(item.price() / 100.0)))
                    .append(number("td", item.discount() > 0 ? "−" + money.format(item.discount() / 100.0) : ""))
                    .append(number("td", money.format(item.subtotal() / 100.0)))
                    .append("</tr>");
        }
        var payments = new StringBuilder();
        for (var payment : summary.payments()) {
            payments.append("<li>")
                    .append(text("receipt.methods." + Coded.lowerCamel(payment.method()
                            .name()), language))
                    .append(payment.installments() > 1 ? " (" + payment.installments() + "x)" : "")
                    .append(": ")
                    .append(money.format(payment.amount() / 100.0))
                    .append("</li>");
        }
        var customer = summary.customerName()
                .isEmpty() ? ""
                        : " · " + Message.of("receipt.customer", "name", HtmlText.escaped(summary.customerName()))
                                .in(language);
        return "<!doctype html><html lang=\"" + HtmlText.escaped(language) + "\"><head><meta charset=\"utf-8\"><title>"
                + Message.of(
                        "receipt.title", "id", String.valueOf(sale.id()))
                        .in(language)
                + "</title><style>"
                + "body{font-family:Arial,sans-serif;font-size:13px;margin:16px auto;max-width:460px;padding:0 12px;"
                + "color:#222}h1{font-size:16px;margin:0}table{width:100%;border-collapse:collapse;margin:12px 0}"
                + "td,th{padding:4px;border-bottom:1px solid #ddd;text-align:left}.n{text-align:right}"
                + ".total{font-size:15px;font-weight:bold;text-align:right}.muted{color:#666}"
                + "</style></head><body><h1>Patas &amp; Cia — " + HtmlText.escaped(unit.name())
                + "</h1><div class=\"muted\">"
                + HtmlText.escaped(unit.city()) + "/" + HtmlText.escaped(unit.state()) + " · "
                + Message.of("receipt.number", "id", String
                        .valueOf(sale.id()))
                        .in(language)
                + " · " + when.format(sale.at()) + "</div><div>"
                + Message.of("receipt.seller", "name", HtmlText.escaped(
                        summary.sellerName()))
                        .in(language)
                + customer + "</div><table><thead><tr><th>" + text("receipt.item", language) + "</th>"
                + number("th", text("receipt.quantity", language)) + number("th", text("receipt.price", language))
                + number("th", text("receipt.discount", language)) + number("th", text("receipt.subtotal", language))
                + "</tr></thead><tbody>" + lines + "</tbody></table><div class=\"total\">" + Message.of(
                        "receipt.total", "total", money.format(sale.total() / 100.0))
                        .in(language)
                + "</div><ul>" + payments + "</ul>" + (sale.status() == SaleStatus.CANCELLED ? "<p><strong>" + text(
                        "receipt.cancelled", language) + "</strong></p>" : "")
                + "<p class=\"muted\">" + text("receipt.noFiscal", language) + "</p></body></html>";
    }

    private static String text(String key, String language) {
        return Message.of(key)
                .in(language);
    }

    /** A cell of a number, aligned to the right: {@code cell} is td or th, {@code text} already escaped. */
    private static String number(String cell, String text) {
        return "<" + cell + " class=\"n\">" + text + "</" + cell + ">";
    }
}
