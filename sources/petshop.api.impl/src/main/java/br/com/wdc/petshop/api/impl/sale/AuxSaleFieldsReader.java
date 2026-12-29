package br.com.wdc.petshop.api.impl.sale;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.api.sale.SaleStructs;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleItemInput;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductRepository;
import br.com.wdc.petshop.domain.sale.SaleItem;
import br.com.wdc.petshop.domain.sale.SaleItemKind;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.service.ServicePrice;
import br.com.wdc.petshop.domain.service.ServiceRepository;

/**
 * What a draft writes, as the TypeScript pet shop reads it: its customer, and its items at the catalog's price. A
 * service's price is its size's; with no size, the service at the same position keeps the price it had (the size is not
 * stored, and the point of sale sends the whole list at each change), otherwise M's.
 */
final class AuxSaleFieldsReader {

    /** The largest quantity of an item. */
    static final int MAX_QUANTITY = 999;

    private final CustomerRepository customers;

    private final ProductRepository products;

    private final ServiceRepository services;

    AuxSaleFieldsReader(PetshopAmbient ambient) {
        this.customers = CustomerRepository.BEAN.get()
                .with(ambient);
        this.products = ProductRepository.BEAN.get()
                .with(ambient);
        this.services = ServiceRepository.BEAN.get()
                .with(ambient);
    }

    /** The customer's key, when there is such a customer; {@code CUSTOMER_MISSING} otherwise; {@code null}: none. */
    Long customerOf(Long customerId) {
        if (customerId == null) {
            return null;
        }
        var customer = this.customers.fetchById(customerId, new Customer().withId(ProjectionValues.INSTANCE.i64));
        if (customer == null) {
            throw new ApiException(SaleStructs.Error.CUSTOMER_MISSING);
        }
        return customerId;
    }

    /** The items, at the catalog's price; {@code current}: the draft's, whose services keep their price. */
    List<SaleItem> itemsOf(List<SaleItemInput> items, List<SaleItem> current) {
        var out = new ArrayList<SaleItem>();
        for (var index = 0; index < items.size(); index++) {
            var before = current != null && index < current.size() ? current.get(index) : null;
            out.add(itemOf(items.get(index), before));
        }
        return List.copyOf(out);
    }

    /** An item, at the catalog's price; {@code before}: the draft's at its position, {@code null} for none. */
    private SaleItem itemOf(SaleItemInput item, SaleItem before) {
        if (item == null || item.refId() == null || item.kind() == null) {
            throw new InvalidRequestException("items: each with its kind and refId");
        }
        var quantity = item.quantity();
        if (quantity == null || quantity < 1 || quantity > MAX_QUANTITY) {
            throw new InvalidRequestException("items: a quantity is 1 to " + MAX_QUANTITY);
        }
        var kind = Codes.as(SaleItemKind.class, item.kind());
        var price = switch (kind) {
        case PRODUCT -> productPriceOf(item.refId());
        case SERVICE -> servicePriceOf(item, before);
        };
        var discount = item.discount() == null ? 0 : item.discount();
        if (discount < 0) {
            throw new InvalidRequestException("items: a discount is not negative");
        }
        if (discount > price * quantity) {
            throw new ApiException(SaleStructs.Error.DISCOUNT_TOO_HIGH);
        }
        return new SaleItem().withKind(kind)
                .withRefId(item.refId())
                .withQuantity(quantity)
                .withPrice(price)
                .withDiscount(discount);
    }

    /** An active product's price. */
    private int productPriceOf(long productId) {
        var pv = ProjectionValues.INSTANCE;
        var product = this.products.fetchById(productId, new Product().withId(pv.i64)
                .withPrice(pv.i32)
                .withActive(pv.bool));
        if (product == null || !Boolean.TRUE.equals(product.active())) {
            throw new ApiException(SaleStructs.Error.PRODUCT_MISSING);
        }
        return product.price() == null ? 0 : product.price();
    }

    /** A service's price for the size asked; no size asked, the same service at the same position: the price it had. */
    private int servicePriceOf(SaleItemInput item, SaleItem before) {
        var pv = ProjectionValues.INSTANCE;
        var service = this.services.fetchById(item.refId(), new Service().withId(pv.i64)
                .withPrices(pv.singletonList(new ServicePrice().withSize(AnimalSize.M)
                        .withCents(pv.i32), null)));
        if (service == null) {
            throw new ApiException(SaleStructs.Error.SERVICE_MISSING);
        }
        var same = item.size() == null && before != null && before.kind() == SaleItemKind.SERVICE && Objects.equals(
                before.refId(), item.refId());
        return same ? before.price() : priceOf(service, sizeOf(item.size()));
    }

    /** The items' total: price times quantity, less the discount. */
    static int totalOf(List<SaleItem> items) {
        return items.stream()
                .mapToInt(item -> item.price() * item.quantity() - item.discount())
                .sum();
    }

    private static AnimalSize sizeOf(PetStructs.AnimalSize size) {
        return size == null ? AnimalSize.M : Codes.as(AnimalSize.class, size);
    }

    private static int priceOf(Service service, AnimalSize size) {
        return service.prices() == null ? 0
                : service.prices()
                        .stream()
                        .filter(price -> price.size() == size)
                        .mapToInt(ServicePrice::cents)
                        .findFirst()
                        .orElse(0);
    }
}
