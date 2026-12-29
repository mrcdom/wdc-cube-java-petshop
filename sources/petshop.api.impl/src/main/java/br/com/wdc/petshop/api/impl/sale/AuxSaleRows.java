package br.com.wdc.petshop.api.impl.sale;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.time.format.DateTimeFormatter;
import java.util.List;

import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.sale.SaleStructs.Payment;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleDetail;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleItemDetail;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleSummary;
import br.com.wdc.petshop.api.sale.SaleStructs;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.sale.Sale;
import br.com.wdc.petshop.domain.sale.SaleItem;
import br.com.wdc.petshop.domain.sale.SaleItemKind;
import br.com.wdc.petshop.domain.sale.SalePayment;
import br.com.wdc.petshop.domain.sale.SaleRepository;
import br.com.wdc.petshop.domain.service.Service;

/** A sale mapped: the detail's projection, its summary and detail, an item's name. */
final class AuxSaleRows {

    static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private AuxSaleRows() {
    }

    /** The detail's projection: the row's, and the items with their product's or service's name. */
    static Sale detailProjection(SaleRepository sales) {
        return sales.rowProjection()
                .withItems(PV.singletonList(new SaleItem()
                        .withKind(SaleItemKind.PRODUCT)
                        .withRefId(PV.i64)
                        .withProduct(new Product()
                                .withId(PV.i64)
                                .withName(PV.str))
                        .withService(new Service()
                                .withId(PV.i64)
                                .withName(PV.str))
                        .withQuantity(PV.i32)
                        .withPrice(PV.i32)
                        .withDiscount(PV.i32), null));
    }

    static SaleSummary summaryOf(Sale sale) {
        var payments = sale.payments() == null ? List.<SalePayment>of() : sale.payments();
        return new SaleSummary(sale.id(), sale.unit() == null ? null
                : sale.unit()
                        .id(),
                sale.unit() == null ? ""
                        : text(sale.unit()
                                .name()),
                sale.seller() == null ? null
                        : sale.seller()
                                .id(),
                sale.seller() == null ? ""
                        : text(sale.seller()
                                .name()),
                sale.customer() == null ? null
                        : sale.customer()
                                .id(),
                sale.customer() == null ? ""
                        : text(sale.customer()
                                .name()),
                Codes.as(SaleStructs.SaleStatus.class, sale.status()),
                sale.total(), sale.at() == null ? "" : MINUTE.format(sale.at()), sale.itemCount() == null ? 0
                        : sale.itemCount(),
                payments.stream()
                        .map(payment -> new Payment(Codes.as(SaleStructs.PaymentMethod.class, payment.method()),
                                payment.amount(), payment.installments()))
                        .toList(),
                payments.stream()
                        .map(payment -> Codes.as(SaleStructs.PaymentMethod.class, payment.method()))
                        .distinct()
                        .toList());
    }

    static SaleDetail detailOf(Sale sale) {
        var items = sale.items() == null ? List.<SaleItem>of() : sale.items();
        return new SaleDetail(summaryOf(sale), items.stream()
                .map(item -> new SaleItemDetail(Codes.as(SaleStructs.SaleItemKind.class, item.kind()), item
                        .refId(), nameOf(item), item.quantity(), item.price(), item.discount(),
                        item
                                .price() * item.quantity() - item.discount()))
                .toList());
    }

    /** The name of an item's product or service, in the request's language. */
    static String nameOf(SaleItem item) {
        if (item.kind() == SaleItemKind.SERVICE) {
            return item.service() == null ? ""
                    : text(item.service()
                            .name());
        }
        return item.product() == null ? ""
                : text(item.product()
                        .name());
    }

    static String text(String value) {
        return value == null ? "" : value;
    }
}
