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
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The counts of the pet list's panel under the list's filters: the total, each species' and each size's, every
 * facet counted without its own filter.
 */
public final class PetFacetsGet implements ApiAction<PetFacetsGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final String search;

    private final String speciesId;

    private final AnimalSize animalSize;

    private final Long customerId;

    public PetFacetsGet() {
        this(null, null, null, null);
    }

    private PetFacetsGet(String search, String speciesId, AnimalSize animalSize, Long customerId) {
        this.search = search;
        this.speciesId = speciesId;
        this.animalSize = animalSize;
        this.customerId = customerId;
    }

    /** The words to find, each in the pet's, its customer's, its breed's or its species' name,
            accents and case aside. */
    public PetFacetsGet withSearch(String search) {
        return new PetFacetsGet(search, speciesId, animalSize, customerId);
    }

    public String search() {
        return search;
    }

    /** Only those of the species. */
    public PetFacetsGet withSpeciesId(String speciesId) {
        return new PetFacetsGet(search, speciesId, animalSize, customerId);
    }

    public String speciesId() {
        return speciesId;
    }

    /** Only those of the size: S, M, L or XL. */
    public PetFacetsGet withAnimalSize(AnimalSize animalSize) {
        return new PetFacetsGet(search, speciesId, animalSize, customerId);
    }

    public AnimalSize animalSize() {
        return animalSize;
    }

    /** Only the customer's. */
    public PetFacetsGet withCustomerId(Long customerId) {
        return new PetFacetsGet(search, speciesId, animalSize, customerId);
    }

    public Long customerId() {
        return customerId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param facets the counts
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(PetFacets facets, ApiTiming timing) {
    }

    /**
     * The counts of the pet list's panel, each facet without its own filter
     *
     * @param total the pets every filter selects
     * @param species each species', by name in the request's language
     * @param sizes each size's, from the smallest
     */
    @Schema(description = "The counts of the pet list's panel, each facet without its own filter")
    public record PetFacets(
            @Schema(description = "The pets every filter selects") Integer total,
            @Schema(description = "Each species', by name in the request's language") List<SpeciesCount> species,
            @Schema(description = "Each size's, from the smallest") List<SizeCount> sizes) {

        public static final JsonCodec<PetFacets> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, PetFacets value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("total");
                Codecs.INT.write(out, value.total);
                out.name("species");
                Codecs.listOf(SpeciesCount.CODEC).write(out, value.species);
                out.name("sizes");
                Codecs.listOf(SizeCount.CODEC).write(out, value.sizes);
                out.endObject();
            }

            @Override
            public PetFacets read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Integer total = null;
                List<SpeciesCount> species = List.of();
                List<SizeCount> sizes = List.of();
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "total" -> total = Codecs.INT.read(in);
                    case "species" -> species = Codecs.listOf(SpeciesCount.CODEC).read(in);
                    case "sizes" -> sizes = Codecs.listOf(SizeCount.CODEC).read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new PetFacets(total, species, sizes);
            }
        };
    }

    /**
     * How many pets a species has
     *
     * @param id the species
     * @param name its name, in the request's language
     * @param count how many pets
     */
    @Schema(description = "How many pets a species has")
    public record SpeciesCount(
            @Schema(description = "The species") String id,
            @Schema(description = "Its name, in the request's language") String name,
            @Schema(description = "How many pets") Integer count) {

        public static final JsonCodec<SpeciesCount> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, SpeciesCount value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.STRING.write(out, value.id);
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("count");
                Codecs.INT.write(out, value.count);
                out.endObject();
            }

            @Override
            public SpeciesCount read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String id = null;
                String name = null;
                Integer count = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.STRING.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    case "count" -> count = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new SpeciesCount(id, name, count);
            }
        };
    }

    /**
     * How many pets a size has
     *
     * @param size the size
     * @param count how many pets
     */
    @Schema(description = "How many pets a size has")
    public record SizeCount(
            @Schema(description = "The size") AnimalSize size,
            @Schema(description = "How many pets") Integer count) {

        public static final JsonCodec<SizeCount> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, SizeCount value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("size");
                AnimalSize.CODEC.write(out, value.size);
                out.name("count");
                Codecs.INT.write(out, value.count);
                out.endObject();
            }

            @Override
            public SizeCount read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                AnimalSize size = null;
                Integer count = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "size" -> size = AnimalSize.CODEC.read(in);
                    case "count" -> count = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new SizeCount(size, count);
            }
        };
    }

    /** {@code GET /pets/facets}. */
    public static final class Contract extends ActionContract<PetFacetsGet, PetFacets, Outcome> {

        private final ActionParam<String> search = query("q", ParamType.STRING,
                "The words to find, each in the name, the customer's, the breed's or the species', accents aside");
        private final ActionParam<String> speciesId = query("species", ParamType.STRING, "Only those of the species");
        private final ActionParam<AnimalSize> animalSize = query("animalSize", AnimalSize.PARAM,
                "Only those of the size: S, M, L or XL");
        private final ActionParam<Long> customerId = query("customer", ParamType.LONG,
                "Only the customer's").atLeast(1);

        private Contract() {
            super(HttpMethod.GET, "/pets/facets", "pet",
                    "The counts of the pet list's panel",
                    ActionAnswer.of(PetFacets.CODEC, PetFacets.class));
        }

        @Override
        protected void write(ActionRequest request, PetFacetsGet action) {
            request.set(this.search, action.search());
            request.set(this.speciesId, action.speciesId());
            request.set(this.animalSize, action.animalSize());
            request.set(this.customerId, action.customerId());
        }

        @Override
        protected PetFacetsGet read(ActionRequest request) {
            return new PetFacetsGet()
                    .withSearch(request.get(this.search))
                    .withSpeciesId(request.get(this.speciesId))
                    .withAnimalSize(request.get(this.animalSize))
                    .withCustomerId(request.get(this.customerId));
        }

        @Override
        protected Outcome outcome(ApiReply<PetFacets> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
