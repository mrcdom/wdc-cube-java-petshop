package br.com.wdc.petshop.api.customer;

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
import io.swagger.v3.oas.annotations.media.Schema;

/** The customer's pets, by name in the request's language (pet shop D32: the cards' own records). */
public final class CustomerPetQuery implements ApiAction<CustomerPetQuery.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    /**
     * What it answers.
     *
     * @param pets the pets
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<CustomerPet> pets, ApiTiming timing) {
    }

    private final Long customerId;

    public CustomerPetQuery() {
        this(null);
    }

    private CustomerPetQuery(Long customerId) {
        this.customerId = customerId;
    }

    /** The customer. */
    public CustomerPetQuery withCustomerId(Long customerId) {
        return new CustomerPetQuery(customerId);
    }

    public Long customerId() {
        return customerId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /** {@code GET /customers/{customerId}/pets}. */
    public static final class Contract extends ActionContract<CustomerPetQuery, List<CustomerPet>, Outcome> {

        private final ActionParam<Long> customerId = path("customerId", ParamType.LONG, "The customer");

        private Contract() {
            super(HttpMethod.GET, "/customers/{customerId}/pets", "customer",
                    "A customer's pets",
                    ActionAnswer.listOf(CustomerPet.CODEC, CustomerPet.class),
                    CustomerStructs.Error.CUSTOMER_NOT_FOUND);
        }

        @Override
        protected void write(ActionRequest request, CustomerPetQuery action) {
            request.set(this.customerId, action.customerId());
        }

        @Override
        protected CustomerPetQuery read(ActionRequest request) {
            return new CustomerPetQuery()
                    .withCustomerId(request.get(this.customerId));
        }

        @Override
        protected Outcome outcome(ApiReply<List<CustomerPet>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }

    /**
     * A pet of the customer, as its card shows it
     *
     * @param id the pet's key
     * @param name the name
     * @param speciesId the species' id (dog, cat...)
     * @param speciesName the species' name, in the request's language
     * @param breedName the breed's name, in the request's language; empty when none
     * @param sex m or F
     * @param size s, M, L or XL
     * @param birth the birth day, YYYY-MM-DD; null when unknown
     * @param neutered whether it is neutered
     */
    @Schema(description = "A pet of the customer, as its card shows it")
    public record CustomerPet(
            @Schema(description = "The pet's key") Long id,
            @Schema(description = "The name") String name,
            @Schema(description = "The species' id (dog, cat...)") String speciesId,
            @Schema(description = "The species' name, in the request's language") String speciesName,
            @Schema(description = "The breed's name, in the request's language; empty when none") String breedName,
            @Schema(description = "M or F") String sex,
            @Schema(description = "S, M, L or XL") String size,
            @Schema(description = "The birth day, YYYY-MM-DD; null when unknown") String birth,
            @Schema(description = "Whether it is neutered") Boolean neutered) {

        public static final JsonCodec<CustomerPet> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, CustomerPet value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("speciesId");
                Codecs.STRING.write(out, value.speciesId);
                out.name("speciesName");
                Codecs.STRING.write(out, value.speciesName);
                out.name("breedName");
                Codecs.STRING.write(out, value.breedName);
                out.name("sex");
                Codecs.STRING.write(out, value.sex);
                out.name("size");
                Codecs.STRING.write(out, value.size);
                out.name("birth");
                Codecs.STRING.write(out, value.birth);
                out.name("neutered");
                Codecs.BOOLEAN.write(out, value.neutered);
                out.endObject();
            }

            @Override
            public CustomerPet read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                String name = null;
                String speciesId = null;
                String speciesName = null;
                String breedName = null;
                String sex = null;
                String size = null;
                String birth = null;
                Boolean neutered = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    case "speciesId" -> speciesId = Codecs.STRING.read(in);
                    case "speciesName" -> speciesName = Codecs.STRING.read(in);
                    case "breedName" -> breedName = Codecs.STRING.read(in);
                    case "sex" -> sex = Codecs.STRING.read(in);
                    case "size" -> size = Codecs.STRING.read(in);
                    case "birth" -> birth = Codecs.STRING.read(in);
                    case "neutered" -> neutered = Codecs.BOOLEAN.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new CustomerPet(id, name, speciesId, speciesName, breedName, sex, size, birth, neutered);
            }
        };
    }
}
