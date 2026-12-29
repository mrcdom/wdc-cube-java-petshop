package br.com.wdc.petshop.presentation.presenter.restricted.sales;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import de.siegmar.fastcsv.writer.CsvWriter;
import de.siegmar.fastcsv.writer.LineDelimiter;

import br.com.wdc.petshop.api.sale.SaleStructs.PaymentMethod;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleStatus;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleSummary;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;

/**
 * The sales' CSV, as a spreadsheet in Portuguese reads it: a semicolon between the fields, the header in the user's
 * language, one line per sale with its raw values (the moment as {@code YYYY-MM-DD HH:MM}, the total in reais with a
 * decimal comma), a BOM for the UTF-8 and {@code \r\n} between the lines; written by FastCSV, which quotes a field that
 * needs it.
 */
public final class SalesCsv {

    private static final char SEPARATOR = ';';

    /** The byte order mark, for a spreadsheet to read the file as UTF-8. */
    private static final byte[] BOM = "\uFEFF".getBytes(StandardCharsets.UTF_8);

    private SalesCsv() {
    }

    /** The file, in {@code language}. */
    public static byte[] of(List<SaleSummary> sales, String language) {
        var lines = new ArrayList<List<String>>();
        lines.add(List.of(Messages.salesCsvNumber(), Messages.salesCsvDate(), Messages.salesCsvUnit(), Messages
                .salesCsvSeller(), Messages.salesCsvCustomer(), Messages.salesCsvItems(), Messages.salesCsvMethods(),
                Messages.salesCsvStatus(), Messages.salesCsvTotal())
                .stream()
                .map(message -> message.in(language))
                .toList());
        for (var sale : sales) {
            var installments = sale.payments()
                    .stream()
                    .mapToInt(payment -> payment.installments() == null ? 1 : payment.installments())
                    .max()
                    .orElse(1);
            lines.add(List.of(String.valueOf(sale.id()), sale.at()
                    .replace('T', ' '), inert(sale.unitName()), inert(sale.sellerName()),
                    inert(sale
                            .customerName()),
                    String.valueOf(sale
                            .itemCount()),
                    methodsOf(sale.methods(), installments, language), statusOf(sale.status()).in(language), money(sale
                            .total())));
        }
        var out = new ByteArrayOutputStream();
        out.writeBytes(BOM);
        try (var csv = CsvWriter.builder()
                .fieldSeparator(SEPARATOR)
                .lineDelimiter(LineDelimiter.CRLF)
                .build(out, StandardCharsets.UTF_8)) {
            lines.forEach(csv::writeRecord);
        } catch (IOException e) {
            throw new UncheckedIOException(e); // a byte array does not throw
        }
        return out.toByteArray();
    }

    /** The methods of a sale, as the list words them ("Pix + Cash", "Credit 3x"). */
    static String methodsOf(List<PaymentMethod> methods, int installments, String language) {
        var text = methods.stream()
                .map(method -> methodOf(method).in(language))
                .collect(Collectors.joining(" + "));
        return installments > 1 ? text + " " + installments + "x" : text;
    }

    static Message methodOf(PaymentMethod method) {
        return switch (method) {
        case CASH -> Messages.salesMethodCash();
        case PIX -> Messages.salesMethodPix();
        case DEBIT -> Messages.salesMethodDebit();
        case CREDIT -> Messages.salesMethodCredit();
        case ON_ACCOUNT -> Messages.salesMethodOnAccount();
        };
    }

    static Message statusOf(SaleStatus status) {
        return switch (status) {
        case PAID -> Messages.salesStatusPaid();
        case CANCELLED -> Messages.salesStatusCancelled();
        case DRAFT -> Messages.salesStatusDraft();
        };
    }

    /** Reais with a decimal comma and no thousands' separator ({@code 1234,50}). */
    static String money(int cents) {
        var sign = cents < 0 ? "-" : "";
        var abs = Math.abs(cents);
        return String.format(Locale.ROOT, "%s%d,%02d", sign, abs / 100, abs % 100);
    }

    /**
     * A free text as a spreadsheet takes it as text: one that begins as a formula would ({@code = + - @}, a tab or a
     * carriage return) gets a leading apostrophe, so a customer's name never runs as a formula (CSV injection).
     */
    static String inert(String text) {
        return text != null && !text.isEmpty() && "=+-@\t\r".indexOf(text.charAt(0)) >= 0 ? "'" + text : text;
    }

}
