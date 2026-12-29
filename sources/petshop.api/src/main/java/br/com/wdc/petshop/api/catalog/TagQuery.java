package br.com.wdc.petshop.api.catalog;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.petshop.api.catalog.ProductFacetsGet.TagCount;

/** The tags in use, each with its products, the most used first. */
public final class TagQuery implements ApiAction<TagQuery.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param tags   the tags
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<TagCount> tags, ApiTiming timing) {
    }

    /** {@code GET /tags}. */
    public static final class Contract extends ActionContract<TagQuery, List<TagCount>, Outcome> {

        private Contract() {
            super(HttpMethod.GET, "/tags", "catalog",
                    "The tags in use",
                    ActionAnswer.listOf(TagCount.CODEC, TagCount.class));
        }

        @Override
        protected void write(ActionRequest request, TagQuery action) {
            // the action has no parameters
        }

        @Override
        protected TagQuery read(ActionRequest request) {
            return new TagQuery();
        }

        @Override
        protected Outcome outcome(ApiReply<List<TagCount>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
