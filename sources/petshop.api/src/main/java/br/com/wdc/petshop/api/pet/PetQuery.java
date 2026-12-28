package br.com.wdc.petshop.api.pet;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * A page of pets: those every word of the search finds, of a species, of a size and of a customer, in the order asked
 * (by name when none is).
 */
public final class PetQuery implements ApiAction<PetQuery.Outcome> {

    /** How many pets a page has when the request does not say. */
    public static final int DEFAULT_SIZE = 25;

    /** The most pets a page has. */
    public static final int MAX_SIZE = 100;

    /** The fields the list sorts by. */
    public static final List<String> SORT_FIELDS = List.of("id", "name", "customerName", "speciesName", "breedName",
            "birth", "size");

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final String search;

    private final String speciesId;

    private final AnimalSize animalSize;

    private final Long customerId;

    private final List<String> sort;

    private final Integer page;

    private final Integer size;

    public PetQuery() {
        this(null, null, null, null, null, null, null);
    }

    private PetQuery(String search, String speciesId, AnimalSize animalSize, Long customerId, List<String> sort,
            Integer page, Integer size) {
        this.search = search;
        this.speciesId = speciesId;
        this.animalSize = animalSize;
        this.customerId = customerId;
        this.sort = sort;
        this.page = page;
        this.size = size;
    }

    /** The words to find, each in the pet's, its customer's, its breed's or its species' name,
            accents and case aside. */
    public PetQuery withSearch(String search) {
        return new PetQuery(search, speciesId, animalSize, customerId, sort, page, size);
    }

    public String search() {
        return search;
    }

    /** Only those of the species. */
    public PetQuery withSpeciesId(String speciesId) {
        return new PetQuery(search, speciesId, animalSize, customerId, sort, page, size);
    }

    public String speciesId() {
        return speciesId;
    }

    /** Only those of the size: S, M, L or XL. */
    public PetQuery withAnimalSize(AnimalSize animalSize) {
        return new PetQuery(search, speciesId, animalSize, customerId, sort, page, size);
    }

    public AnimalSize animalSize() {
        return animalSize;
    }

    /** Only the customer's. */
    public PetQuery withCustomerId(Long customerId) {
        return new PetQuery(search, speciesId, animalSize, customerId, sort, page, size);
    }

    public Long customerId() {
        return customerId;
    }

    /** The order, each term field:asc or field:desc, the fields of SORT_FIELDS; by name when none. */
    public PetQuery withSort(List<String> sort) {
        return new PetQuery(search, speciesId, animalSize, customerId, sort, page, size);
    }

    public List<String> sort() {
        return sort;
    }

    /** The page, from 0; past the last, the last; 0 when absent. */
    public PetQuery withPage(Integer page) {
        return new PetQuery(search, speciesId, animalSize, customerId, sort, page, size);
    }

    public Integer page() {
        return page;
    }

    /** How many pets a page has, 1 to 100; 25 when absent. */
    public PetQuery withSize(Integer size) {
        return new PetQuery(search, speciesId, animalSize, customerId, sort, page, size);
    }

    public Integer size() {
        return size;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param page the page of pets
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(PetPage page, ApiTiming timing) {
    }

    /**
     * A page of pets
     *
     * @param items the pets of the page
     * @param page the page, from 0
     * @param totalPages how many pages there are
     * @param totalItems how many pets there are
     */
    @Schema(description = "A page of pets")
    public record PetPage(
            @Schema(description = "The pets of the page") List<PetRow> items,
            @Schema(description = "The page, from 0") Integer page,
            @Schema(description = "How many pages there are") Integer totalPages,
            @Schema(description = "How many pets there are") Integer totalItems) {

        public static final JsonCodec<PetPage> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, PetPage value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("items");
                Codecs.listOf(PetRow.CODEC).write(out, value.items);
                out.name("page");
                Codecs.INT.write(out, value.page);
                out.name("totalPages");
                Codecs.INT.write(out, value.totalPages);
                out.name("totalItems");
                Codecs.INT.write(out, value.totalItems);
                out.endObject();
            }

            @Override
            public PetPage read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                List<PetRow> items = List.of();
                Integer page = null;
                Integer totalPages = null;
                Integer totalItems = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "items" -> items = Codecs.listOf(PetRow.CODEC).read(in);
                    case "page" -> page = Codecs.INT.read(in);
                    case "totalPages" -> totalPages = Codecs.INT.read(in);
                    case "totalItems" -> totalItems = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new PetPage(items, page, totalPages, totalItems);
            }
        };
    }

    /** {@code GET /pets}. */
    public static final class Contract extends ActionContract<PetQuery, PetPage, Outcome> {

        private final ActionParam<String> search = query("q", ParamType.STRING,
                "The words to find, each in the name, the customer's, the breed's or the species', accents aside");
        private final ActionParam<String> speciesId = query("species", ParamType.STRING, "Only those of the species");
        private final ActionParam<AnimalSize> animalSize = query("animalSize", AnimalSize.PARAM,
                "Only those of the size: S, M, L or XL");
        private final ActionParam<Long> customerId = query("customer", ParamType.LONG,
                "Only the customer's").atLeast(1);
        private final ActionParam<List<String>> sort = queryList("sort", ParamType.STRING,
                "The order, each term field:asc or field:desc, the fields of SORT_FIELDS; by name when none");
        private final ActionParam<Integer> page = query("page", ParamType.INT,
                "The page, from 0; past the last, the last; 0 when absent").atLeast(0);
        private final ActionParam<Integer> size = query("size", ParamType.INT,
                "How many pets a page has, 1 to 100; 25 when absent")
                .atLeast(1)
                .atMost(MAX_SIZE);

        private Contract() {
            super(HttpMethod.GET, "/pets", "pet",
                    "A page of pets, with the search, the species, the size and the customer",
                    ActionAnswer.of(PetPage.CODEC, PetPage.class));
        }

        @Override
        protected void write(ActionRequest request, PetQuery action) {
            request.set(this.search, action.search());
            request.set(this.speciesId, action.speciesId());
            request.set(this.animalSize, action.animalSize());
            request.set(this.customerId, action.customerId());
            request.set(this.sort, action.sort());
            request.set(this.page, action.page());
            request.set(this.size, action.size());
        }

        @Override
        protected PetQuery read(ActionRequest request) {
            return new PetQuery()
                    .withSearch(request.get(this.search))
                    .withSpeciesId(request.get(this.speciesId))
                    .withAnimalSize(request.get(this.animalSize))
                    .withCustomerId(request.get(this.customerId))
                    .withSort(request.get(this.sort))
                    .withPage(request.get(this.page))
                    .withSize(request.get(this.size));
        }

        @Override
        protected Outcome outcome(ApiReply<PetPage> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
