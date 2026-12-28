package br.com.wdc.petshop.api.service;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import io.swagger.v3.oas.annotations.media.Schema;

/** The services of the catalog, by category and name, with their prices for each size. */
public final class ServiceQuery implements ApiAction<ServiceQuery.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    /**
     * What it answers.
     *
     * @param services the services
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<ServiceRow> services, ApiTiming timing) {
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /** {@code GET /services}. */
    public static final class Contract extends ActionContract<ServiceQuery, List<ServiceRow>, Outcome> {


        private Contract() {
            super(HttpMethod.GET, "/services", "service",
                    "The services",
                    ActionAnswer.listOf(ServiceRow.CODEC, ServiceRow.class));
        }

        @Override
        protected void write(ActionRequest request, ServiceQuery action) {
        }

        @Override
        protected ServiceQuery read(ActionRequest request) {
            return new ServiceQuery();
        }

        @Override
        protected Outcome outcome(ApiReply<List<ServiceRow>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }

    /**
     * A service of the catalog
     *
     * @param id the service's key
     * @param category BATH, GROOMING, BATH_GROOMING, BEAUTY_CARE, CONSULTATION, VACCINATION or BOARDING
     * @param name its name, in the request's language
     * @param minutes how long it takes
     * @param prices its price for each size, from the smallest
     * @param color its color on the schedule, #rrggbb
     */
    @Schema(description = "A service of the catalog")
    public record ServiceRow(
            @Schema(description = "The service's key") Long id,
            @Schema(description = "BATH, GROOMING, BATH_GROOMING, BEAUTY_CARE, CONSULTATION, VACCINATION or BOARDING")
                    String category,
            @Schema(description = "Its name, in the request's language") String name,
            @Schema(description = "How long it takes") Integer minutes,
            @Schema(description = "Its price for each size, from the smallest") List<SizePrice> prices,
            @Schema(description = "Its color on the schedule, #rrggbb") String color) {

        public static final JsonCodec<ServiceRow> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, ServiceRow value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.name("category");
                Codecs.STRING.write(out, value.category);
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("minutes");
                Codecs.INT.write(out, value.minutes);
                out.name("prices");
                Codecs.listOf(SizePrice.CODEC).write(out, value.prices);
                out.name("color");
                Codecs.STRING.write(out, value.color);
                out.endObject();
            }

            @Override
            public ServiceRow read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                String category = null;
                String name = null;
                Integer minutes = null;
                List<SizePrice> prices = List.of();
                String color = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "category" -> category = Codecs.STRING.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    case "minutes" -> minutes = Codecs.INT.read(in);
                    case "prices" -> prices = Codecs.listOf(SizePrice.CODEC).read(in);
                    case "color" -> color = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new ServiceRow(id, category, name, minutes, prices, color);
            }
        };
    }
    /**
     * A service's price for a size
     *
     * @param size S, M, L or XL
     * @param cents the price, in cents
     */
    @Schema(description = "A service's price for a size")
    public record SizePrice(
            @Schema(description = "S, M, L or XL") String size,
            @Schema(description = "The price, in cents") Integer cents) {

        public static final JsonCodec<SizePrice> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, SizePrice value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("size");
                Codecs.STRING.write(out, value.size);
                out.name("cents");
                Codecs.INT.write(out, value.cents);
                out.endObject();
            }

            @Override
            public SizePrice read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String size = null;
                Integer cents = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "size" -> size = Codecs.STRING.read(in);
                    case "cents" -> cents = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new SizePrice(size, cents);
            }
        };
    }
}
