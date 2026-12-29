package br.com.wdc.petshop.api.customer;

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
import io.swagger.v3.oas.annotations.media.Schema;

/** The address of a CEP: its street, district, city and state, and the chain's unit in the city. */
public final class CepGet implements ApiAction<CepGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final String cep;

    public CepGet() {
        this(null);
    }

    private CepGet(String cep) {
        this.cep = cep;
    }

    /** The CEP, eight digits. */
    public CepGet withCep(String cep) {
        return new CepGet(cep);
    }

    public String cep() {
        return this.cep;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param address the CEP's address
     * @param timing  how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(CepAddress address, ApiTiming timing) {
    }

    /**
     * The address of a CEP, and the chain's unit in its city
     *
     * @param cep      the CEP, eight digits
     * @param street   the street
     * @param district the district
     * @param city     the city
     * @param state    the state, two letters
     * @param unitId   the chain's unit in the city
     */
    @Schema(description = "The address of a CEP, and the chain's unit in its city")
    @JsonRecord
    public record CepAddress(
            @Schema(description = "The CEP, eight digits") String cep,
            @Schema(description = "The street") String street,
            @Schema(description = "The district") String district,
            @Schema(description = "The city") String city,
            @Schema(description = "The state, two letters") String state,
            @Schema(description = "The chain's unit in the city") Long unitId) {

        public static final JsonCodec<CepAddress> CODEC = CepGetCepAddressCodec.INSTANCE;
    }

    /** {@code GET /cep/{cep}}. */
    public static final class Contract extends ActionContract<CepGet, CepAddress, Outcome> {

        private final ActionParam<String> cep = path("cep", ParamType.STRING, "The CEP, eight digits");

        private Contract() {
            super(HttpMethod.GET, "/cep/{cep}", "customer", "The address of a CEP and the chain's unit in its city",
                    ActionAnswer.of(CepAddress.CODEC, CepAddress.class), CustomerStructs.Error.CEP_NOT_FOUND);
            describe("A CEP outside the chain's ranges is not found.");
        }

        @Override
        protected void write(ActionRequest request, CepGet action) {
            request.set(cep, action.cep());
        }

        @Override
        protected CepGet read(ActionRequest request) {
            return new CepGet().withCep(request.get(cep));
        }

        @Override
        protected Outcome outcome(ApiReply<CepAddress> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
