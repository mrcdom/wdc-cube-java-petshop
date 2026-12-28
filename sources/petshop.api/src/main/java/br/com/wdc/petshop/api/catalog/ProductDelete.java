package br.com.wdc.petshop.api.catalog;

import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/** Deletes a product with no sales, with its stock (profile MANAGER); one with sales is only deactivated. */
public final class ProductDelete implements ApiAction<ProductDelete.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(CatalogStructs.WRITERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long productId;

    public ProductDelete() {
        this(null);
    }

    private ProductDelete(Long productId) {
        this.productId = productId;
    }

    /** The product. */
    public ProductDelete withProductId(Long productId) {
        return new ProductDelete(productId);
    }

    public Long productId() {
        return productId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param result what it did
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(Deleted result, ApiTiming timing) {
    }

    /**
     * What a product's deletion did
     *
     * @param deactivated it had sales: it was only deactivated
     */
    @Schema(description = "What a product's deletion did")
    public record Deleted(
            @Schema(description = "It had sales: it was only deactivated") Boolean deactivated) {

        public static final JsonCodec<Deleted> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, Deleted value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("deactivated");
                Codecs.BOOLEAN.write(out, value.deactivated);
                out.endObject();
            }

            @Override
            public Deleted read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Boolean deactivated = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "deactivated" -> deactivated = Codecs.BOOLEAN.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new Deleted(deactivated);
            }
        };
    }

    /** {@code DELETE /products/{productId}}. */
    public static final class Contract extends ActionContract<ProductDelete, Deleted, Outcome> {

        private final ActionParam<Long> productId = path("productId", ParamType.LONG, "The product");

        private Contract() {
            super(HttpMethod.DELETE, "/products/{productId}", "catalog",
                    "Deletes a product (profile MANAGER)",
                    ActionAnswer.of(Deleted.CODEC, Deleted.class),
                    Api.Error.FORBIDDEN,
                    CatalogStructs.Error.PRODUCT_NOT_FOUND);
        }

        @Override
        protected void write(ActionRequest request, ProductDelete action) {
            request.set(this.productId, action.productId());
        }

        @Override
        protected ProductDelete read(ActionRequest request) {
            return new ProductDelete()
                    .withProductId(request.get(this.productId));
        }

        @Override
        protected Outcome outcome(ApiReply<Deleted> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
