package br.com.wdc.petshop.api.pet;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.JsonRecord;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;
import io.swagger.v3.oas.annotations.media.Schema;

/** The breeds, of a species or all, by name in the request's language, with their pet counts. */
public final class BreedQuery implements ApiAction<BreedQuery.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final String speciesId;

    public BreedQuery() {
        this(null);
    }

    private BreedQuery(String speciesId) {
        this.speciesId = speciesId;
    }

    /** Only those of the species. */
    public BreedQuery withSpeciesId(String speciesId) {
        return new BreedQuery(speciesId);
    }

    public String speciesId() {
        return speciesId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param breeds the breeds
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<BreedRow> breeds, ApiTiming timing) {
    }

    /**
     * A breed, with its pet count
     *
     * @param id        the breed's key
     * @param speciesId its species
     * @param group     its group, in the request's language
     * @param name      its name, in the request's language
     * @param size      its typical size
     * @param petCount  how many pets it has
     */
    @Schema(description = "A breed, with its pet count")
    @JsonRecord
    public record BreedRow(
            @Schema(description = "The breed's key") Long id,
            @Schema(description = "Its species") String speciesId,
            @Schema(description = "Its group, in the request's language") String group,
            @Schema(description = "Its name, in the request's language") String name,
            @Schema(description = "Its typical size") AnimalSize size,
            @Schema(description = "How many pets it has") Integer petCount) {

        public static final JsonCodec<BreedRow> CODEC = BreedQueryBreedRowCodec.INSTANCE;
    }

    /** {@code GET /breeds}. */
    public static final class Contract extends ActionContract<BreedQuery, List<BreedRow>, Outcome> {

        private final ActionParam<String> speciesId = query("species", ParamType.STRING, "Only those of the species");

        private Contract() {
            super(HttpMethod.GET, "/breeds", "pet",
                    "The breeds",
                    ActionAnswer.listOf(BreedRow.CODEC, BreedRow.class));
        }

        @Override
        protected void write(ActionRequest request, BreedQuery action) {
            request.set(this.speciesId, action.speciesId());
        }

        @Override
        protected BreedQuery read(ActionRequest request) {
            return new BreedQuery().withSpeciesId(request.get(this.speciesId));
        }

        @Override
        protected Outcome outcome(ApiReply<List<BreedRow>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
