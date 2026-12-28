package br.com.wdc.petshop.api.catalog;

import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductFields;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductRow;
import br.com.wdc.petshop.api.user.UserStructs.Profile;

/** Registers a product (profile MANAGER): a new SKU, and no stock at every unit. */
public final class ProductCreate implements ApiAction<ProductCreate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(CatalogStructs.WRITERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final ProductFields fields;

    public ProductCreate() {
        this(null);
    }

    private ProductCreate(ProductFields fields) {
        this.fields = fields;
    }

    /** What the registration writes. */
    public ProductCreate withFields(ProductFields fields) {
        return new ProductCreate(fields);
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
     * @param product the product registered
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(ProductRow product, ApiTiming timing) {
    }

    /** {@code POST /products}. */
    public static final class Contract extends ActionContract<ProductCreate, ProductRow, Outcome> {

        private final ActionBody<ProductFields> fields = body(ProductFields.CODEC, ProductFields.class,
                "What the registration writes");

        private Contract() {
            super(HttpMethod.POST, "/products", "catalog",
                    "Registers a product (profile MANAGER)",
                    ActionAnswer.of(ProductRow.CODEC, ProductRow.class),
                    Api.Error.FORBIDDEN,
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
        protected void write(ActionRequest request, ProductCreate action) {
            request.setBody(this.fields, action.fields());
        }

        @Override
        protected ProductCreate read(ActionRequest request) {
            return new ProductCreate()
                    .withFields(request.body(this.fields));
        }

        @Override
        protected Outcome outcome(ApiReply<ProductRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
