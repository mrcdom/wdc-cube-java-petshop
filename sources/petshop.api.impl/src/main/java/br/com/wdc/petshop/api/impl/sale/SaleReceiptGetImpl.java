package br.com.wdc.petshop.api.impl.sale;

import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Currency;
import java.util.Locale;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.sale.SaleReceiptGet;
import br.com.wdc.petshop.api.sale.SaleStructs;
import br.com.wdc.petshop.domain.sale.Sale;
import br.com.wdc.petshop.domain.sale.SaleRepository;
import br.com.wdc.petshop.domain.sale.SaleStatus;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.i18n.Message;

/** A sale's receipt: a whole HTML document, in the request's language (the data stay as they are). */
public final class SaleReceiptGetImpl implements ApiImpl<SaleReceiptGet, byte[]> {

    @Override
    public byte[] run(SaleReceiptGet action, ApiContext context) {
        context.requireUser();
        var sales = SaleRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var pv = ProjectionValues.INSTANCE;
        var projection = AuxSaleRows.detailProjection(sales)
                .withUnit(new Unit().withId(pv.i64)
                        .withName(pv.str)
                        .withCity(pv.str)
                        .withState(pv.str));
        var sale = new AuxSaleLookup(context).find(action.saleId(), projection);
        return html(sale, context.language()).getBytes(StandardCharsets.UTF_8);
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
                    .append(escape(item.name()))
                    .append("</td><td class=\"n\">")
                    .append(item.quantity())
                    .append("</td><td class=\"n\">")
                    .append(money.format(item.price() / 100.0))
                    .append("</td><td class=\"n\">")
                    .append(item.discount() > 0 ? "−" + money.format(item.discount() / 100.0) : "")
                    .append("</td><td class=\"n\">")
                    .append(money.format(item.subtotal() / 100.0))
                    .append("</td></tr>");
        }
        var payments = new StringBuilder();
        for (var payment : summary.payments()) {
            payments.append("<li>")
                    .append(text("receipt.methods." + methodSegment(payment.method()), language))
                    .append(payment.installments() > 1 ? " (" + payment.installments() + "x)" : "")
                    .append(": ")
                    .append(money.format(payment.amount() / 100.0))
                    .append("</li>");
        }
        var customer = summary.customerName()
                .isEmpty() ? ""
                        : " · " + Message.of("receipt.customer", "name", escape(summary.customerName()))
                                .in(language);
        return "<!doctype html><html lang=\"" + language + "\"><head><meta charset=\"utf-8\"><title>" + Message.of(
                "receipt.title", "id", String.valueOf(sale.id()))
                .in(language)
                + "</title><style>"
                + "body{font-family:Arial,sans-serif;font-size:13px;margin:16px auto;max-width:460px;padding:0 12px;"
                + "color:#222}h1{font-size:16px;margin:0}table{width:100%;border-collapse:collapse;margin:12px 0}"
                + "td,th{padding:4px;border-bottom:1px solid #ddd;text-align:left}.n{text-align:right}"
                + ".total{font-size:15px;font-weight:bold;text-align:right}.muted{color:#666}"
                + "</style></head><body><h1>Patas &amp; Cia — " + escape(unit.name()) + "</h1><div class=\"muted\">"
                + escape(unit.city()) + "/" + escape(unit.state()) + " · " + Message.of("receipt.number", "id", String
                        .valueOf(sale.id()))
                        .in(language)
                + " · " + when.format(sale.at()) + "</div><div>" + Message.of("receipt.seller", "name", escape(
                        summary.sellerName()))
                        .in(language)
                + customer + "</div><table><thead><tr><th>" + text("receipt.item", language) + "</th><th class=\"n\">"
                + text("receipt.quantity", language) + "</th><th class=\"n\">" + text("receipt.price", language)
                + "</th><th class=\"n\">" + text("receipt.discount", language) + "</th><th class=\"n\">" + text(
                        "receipt.subtotal", language)
                + "</th></tr></thead><tbody>" + lines + "</tbody></table><div class=\"total\">" + Message.of(
                        "receipt.total", "total", money.format(sale.total() / 100.0))
                        .in(language)
                + "</div><ul>" + payments + "</ul>" + (sale.status() == SaleStatus.CANCELLED ? "<p><strong>" + text(
                        "receipt.cancelled", language) + "</strong></p>" : "")
                + "<p class=\"muted\">" + text("receipt.noFiscal", language) + "</p></body></html>";
    }

    /** A payment method's segment of a catalog key ({@code ON_ACCOUNT} → {@code onAccount}). */
    static String methodSegment(SaleStructs.PaymentMethod method) {
        var lower = method.name()
                .toLowerCase(Locale.ROOT);
        var out = new StringBuilder();
        var upper = false;
        for (var c : lower.toCharArray()) {
            if (c == '_') {
                upper = true;
            } else {
                out.append(upper ? Character.toUpperCase(c) : c);
                upper = false;
            }
        }
        return out.toString();
    }

    private static String text(String key, String language) {
        return Message.of(key)
                .in(language);
    }

    private static String escape(String text) {
        return text == null ? ""
                : text.replace("&", "&amp;")
                        .replace("<", "&lt;")
                        .replace(">", "&gt;")
                        .replace("\"", "&quot;");
    }
}
