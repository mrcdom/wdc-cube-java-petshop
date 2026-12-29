package br.com.wdc.petshop.api.catalog;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.petshop.api.catalog.CatalogStructs.CategoryRow;

/** The categories of products, each with its products and its descendants'. */
public final class CategoryQuery implements ApiAction<CategoryQuery.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param categories the categories
     * @param timing     how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<CategoryRow> categories, ApiTiming timing) {
    }

    /** {@code GET /categories}. */
    public static final class Contract extends ActionContract<CategoryQuery, List<CategoryRow>, Outcome> {

        private Contract() {
            super(HttpMethod.GET, "/categories", "catalog",
                    "The categories",
                    ActionAnswer.listOf(CategoryRow.CODEC, CategoryRow.class));
        }

        @Override
        protected void write(ActionRequest request, CategoryQuery action) {
            // the action has no parameters
        }

        @Override
        protected CategoryQuery read(ActionRequest request) {
            return new CategoryQuery();
        }

        @Override
        protected Outcome outcome(ApiReply<List<CategoryRow>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
