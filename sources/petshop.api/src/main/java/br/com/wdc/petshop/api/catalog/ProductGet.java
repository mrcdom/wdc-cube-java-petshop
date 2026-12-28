package br.com.wdc.petshop.api.catalog;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductDetail;

/** A product, with its category, supplier and stock at each unit. */
public final class ProductGet implements ApiAction<ProductGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    /**
     * What it answers.
     *
     * @param product the product
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(ProductDetail product, ApiTiming timing) {
    }

    private final Long productId;

    public ProductGet() {
        this(null);
    }

    private ProductGet(Long productId) {
        this.productId = productId;
    }

    /** The product. */
    public ProductGet withProductId(Long productId) {
        return new ProductGet(productId);
    }

    public Long productId() {
        return productId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /** {@code GET /products/{productId}}. */
    public static final class Contract extends ActionContract<ProductGet, ProductDetail, Outcome> {

        private final ActionParam<Long> productId = path("productId", ParamType.LONG, "The product");

        private Contract() {
            super(HttpMethod.GET, "/products/{productId}", "catalog",
                    "A product",
                    ActionAnswer.of(ProductDetail.CODEC, ProductDetail.class),
                    CatalogStructs.Error.PRODUCT_NOT_FOUND);
        }

        @Override
        protected void write(ActionRequest request, ProductGet action) {
            request.set(this.productId, action.productId());
        }

        @Override
        protected ProductGet read(ActionRequest request) {
            return new ProductGet()
                    .withProductId(request.get(this.productId));
        }

        @Override
        protected Outcome outcome(ApiReply<ProductDetail> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
