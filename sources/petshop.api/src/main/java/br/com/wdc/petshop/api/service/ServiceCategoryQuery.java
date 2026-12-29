package br.com.wdc.petshop.api.service;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.petshop.api.service.ServiceStructs.CategoryRow;

/** The categories of services, in their order, with their colors and who handles them. */
public final class ServiceCategoryQuery implements ApiAction<ServiceCategoryQuery.Outcome> {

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

    /** {@code GET /services/categories}. */
    public static final class Contract extends ActionContract<ServiceCategoryQuery, List<CategoryRow>, Outcome> {

        private Contract() {
            super(HttpMethod.GET, "/services/categories", "service",
                    "The categories of services",
                    ActionAnswer.listOf(CategoryRow.CODEC, CategoryRow.class));
        }

        @Override
        protected void write(ActionRequest request, ServiceCategoryQuery action) {
            // the action has no parameters
        }

        @Override
        protected ServiceCategoryQuery read(ActionRequest request) {
            return new ServiceCategoryQuery();
        }

        @Override
        protected Outcome outcome(ApiReply<List<CategoryRow>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
