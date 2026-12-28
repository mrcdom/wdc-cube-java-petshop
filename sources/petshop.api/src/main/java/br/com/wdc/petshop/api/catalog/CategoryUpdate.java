package br.com.wdc.petshop.api.catalog;

import java.util.List;
import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.catalog.CatalogStructs.CategoryFields;
import br.com.wdc.petshop.api.catalog.CatalogStructs.CategoryRow;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Saves the whole category model (profile MANAGER): the list replaces the one before; no cycle, and no category
 * with products left out.
 */
public final class CategoryUpdate implements ApiAction<CategoryUpdate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(CatalogStructs.WRITERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final CategoryModel model;

    public CategoryUpdate() {
        this(null);
    }

    private CategoryUpdate(CategoryModel model) {
        this.model = model;
    }

    /** The model. */
    public CategoryUpdate withModel(CategoryModel model) {
        return new CategoryUpdate(model);
    }

    public CategoryModel model() {
        return model;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param categories the categories as they now stand
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<CategoryRow> categories, ApiTiming timing) {
    }

    /**
     * The whole category model
     *
     * @param categories every category; one left out is removed
     */
    @Schema(description = "The whole category model")
    public record CategoryModel(
            @Schema(description = "Every category; one left out is removed") List<CategoryFields> categories) {

        public static final JsonCodec<CategoryModel> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, CategoryModel value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("categories");
                Codecs.listOf(CategoryFields.CODEC).write(out, value.categories);
                out.endObject();
            }

            @Override
            public CategoryModel read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                List<CategoryFields> categories = List.of();
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "categories" -> categories = Codecs.listOf(CategoryFields.CODEC).read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new CategoryModel(categories);
            }
        };
    }

    /** {@code PUT /categories}. */
    public static final class Contract extends ActionContract<CategoryUpdate, List<CategoryRow>, Outcome> {

        private final ActionBody<CategoryModel> model = body(CategoryModel.CODEC, CategoryModel.class, "The model");

        private Contract() {
            super(HttpMethod.PUT, "/categories", "catalog",
                    "Saves the category model (profile MANAGER)",
                    ActionAnswer.listOf(CategoryRow.CODEC, CategoryRow.class),
                    Api.Error.FORBIDDEN,
                    CatalogStructs.Error.INVALID_CATEGORY,
                    CatalogStructs.Error.CATEGORY_IDS_REPEATED,
                    CatalogStructs.Error.PARENT_MISSING,
                    CatalogStructs.Error.RELATION_MISSING,
                    CatalogStructs.Error.CYCLE,
                    CatalogStructs.Error.CATEGORY_IN_USE);
        }

        @Override
        protected void write(ActionRequest request, CategoryUpdate action) {
            request.setBody(this.model, action.model());
        }

        @Override
        protected CategoryUpdate read(ActionRequest request) {
            return new CategoryUpdate()
                    .withModel(request.body(this.model));
        }

        @Override
        protected Outcome outcome(ApiReply<List<CategoryRow>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
