package br.com.wdc.petshop.api.catalog;

import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductFields;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductRow;
import br.com.wdc.petshop.api.user.UserStructs.Profile;

/**
 * Changes a product's registration (profile MANAGER): every field, as a registration writes them; the name in the
 * request's language.
 */
public final class ProductUpdate implements ApiAction<ProductUpdate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(CatalogStructs.WRITERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long productId;

    private final ProductFields fields;

    public ProductUpdate() {
        this(null, null);
    }

    private ProductUpdate(Long productId, ProductFields fields) {
        this.productId = productId;
        this.fields = fields;
    }

    /** The product. */
    public ProductUpdate withProductId(Long productId) {
        return new ProductUpdate(productId, fields);
    }

    public Long productId() {
        return productId;
    }

    /** What the registration writes. */
    public ProductUpdate withFields(ProductFields fields) {
        return new ProductUpdate(productId, fields);
    }

    public ProductFields fields() {
        return fields;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param product the product as it now stands
     * @param timing  how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(ProductRow product, ApiTiming timing) {
    }

    /** {@code PUT /products/{productId}}. */
    public static final class Contract extends ActionContract<ProductUpdate, ProductRow, Outcome> {

        private final ActionParam<Long> productId = path("productId", ParamType.LONG, "The product");
        private final ActionBody<ProductFields> fields = body(ProductFields.CODEC, ProductFields.class,
                "What the registration writes");

        private Contract() {
            super(HttpMethod.PUT, "/products/{productId}", "catalog",
                    "Changes a product (profile MANAGER)",
                    ActionAnswer.of(ProductRow.CODEC, ProductRow.class),
                    Api.Error.FORBIDDEN,
                    CatalogStructs.Error.PRODUCT_NOT_FOUND,
                    CatalogStructs.Error.INVALID_NAME,
                    CatalogStructs.Error.INVALID_PRICE,
                    CatalogStructs.Error.CATEGORY_MISSING,
                    CatalogStructs.Error.CATEGORY_NOT_LEAF,
                    CatalogStructs.Error.EAN_INVALID,
                    CatalogStructs.Error.EAN_TAKEN,
                    CatalogStructs.Error.SUPPLIER_MISSING,
                    CatalogStructs.Error.TAG_INVALID);
        }

        @Override
        protected void write(ActionRequest request, ProductUpdate action) {
            request.set(this.productId, action.productId());
            request.setBody(this.fields, action.fields());
        }

        @Override
        protected ProductUpdate read(ActionRequest request) {
            return new ProductUpdate()
                    .withProductId(request.get(this.productId))
                    .withFields(request.body(this.fields));
        }

        @Override
        protected Outcome outcome(ApiReply<ProductRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
