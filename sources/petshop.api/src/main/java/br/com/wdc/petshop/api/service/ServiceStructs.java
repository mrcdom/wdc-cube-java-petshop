package br.com.wdc.petshop.api.service;

import java.util.List;
import java.util.Set;

import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What more than one action of the subject {@code service} uses: who changes the catalog, its errors, a service's row,
 * prices and registration.
 */
public final class ServiceStructs {

    /** Who registers services and changes their prices. */
    public static final Set<Profile> WRITERS = Set.of(Profile.MANAGER);

    /** The sizes a service is priced for, from the smallest. */
    public static final List<String> SIZES = List.of("S", "M", "L", "XL");

    private ServiceStructs() {
    }

    /** What a service is, which the schedule shows it by. */
    @Schema(description = "What a service is, which the schedule shows it by")
    public enum ServiceCategory {

        /** A bath. */
        BATH,

        /** Grooming. */
        GROOMING,

        /** A bath and grooming. */
        BATH_GROOMING,

        /** Beauty care. */
        BEAUTY_CARE,

        /** A veterinarian's consultation. */
        CONSULTATION,

        /** A vaccination. */
        VACCINATION,

        /** A stay at the hotel. */
        BOARDING;

        public static final JsonCodec<ServiceCategory> CODEC = Codecs.enumOf(ServiceCategory::valueOf);

        public static final ParamType<ServiceCategory> PARAM = ParamType.enumOf(values(), ServiceCategory::valueOf);
    }

    /** The failures of the subject {@code service}. */
    public enum Error implements ApiError {

        /** No such service. */
        SERVICE_NOT_FOUND(404, "No such service."),

        /** A category the catalog does not have. */
        INVALID_CATEGORY(400, "No such category."),

        /** A name missing or longer than 60. */
        INVALID_NAME(400, "The name has 1 to 60 letters."),

        /** A duration out of range. */
        INVALID_MINUTES(400, "A service takes 5 to 720 minutes."),

        /** A size's price missing or out of range. */
        INVALID_PRICES(400, "A price for each size, 0 to R$ 100,000.00."),

        /** A color not #rrggbb. */
        INVALID_COLOR(400, "A color is #rrggbb.");

        private final int status;

        private final String message;

        Error(int status, String message) {
            this.status = status;
            this.message = message;
        }

        @Override
        public String subject() {
            return "service";
        }

        @Override
        public int status() {
            return this.status;
        }

        @Override
        public String message() {
            return this.message;
        }
    }


    /**
     * A service of the catalog
     *
     * @param id the service's key
     * @param category its category
     * @param name its name, in the request's language
     * @param minutes how long it takes
     * @param prices its price for each size, from the smallest
     * @param color its color on the schedule, #rrggbb
     */
    @Schema(description = "A service of the catalog")
    public record ServiceRow(
            @Schema(description = "The service's key") Long id,
            @Schema(description = "Its category")
                    ServiceCategory category,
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
                ServiceCategory.CODEC.write(out, value.category);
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
                ServiceCategory category = null;
                String name = null;
                Integer minutes = null;
                List<SizePrice> prices = List.of();
                String color = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "category" -> category = ServiceCategory.CODEC.read(in);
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
     * @param size the size
     * @param cents the price, in cents
     */
    @Schema(description = "A service's price for a size")
    public record SizePrice(
            @Schema(description = "The size") AnimalSize size,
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
                AnimalSize.CODEC.write(out, value.size);
                out.name("cents");
                Codecs.INT.write(out, value.cents);
                out.endObject();
            }

            @Override
            public SizePrice read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                AnimalSize size = null;
                Integer cents = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "size" -> size = AnimalSize.CODEC.read(in);
                    case "cents" -> cents = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new SizePrice(size, cents);
            }
        };
    }

    /**
     * What a service's registration writes: every field
     *
     * @param category its category
     * @param name its name, 1 to 60 letters, in the request's language
     * @param minutes how long it takes, 5 to 720 minutes
     * @param prices its price for each of the four sizes, 0 to R$ 100,000.00
     * @param color its color on the schedule, #rrggbb; null: its category's
     */
    @Schema(description = "What a service's registration writes: every field")
    public record ServiceFields(
            @Schema(description = "Its category") ServiceCategory category,
            @Schema(description = "Its name, 1 to 60 letters, in the request's language") String name,
            @Schema(description = "How long it takes, 5 to 720 minutes") Integer minutes,
            @Schema(description = "Its price for each of the four sizes, 0 to R$ 100,000.00") List<SizePrice> prices,
            @Schema(description = "Its color on the schedule, #rrggbb; null: its category's") String color) {

        public static final JsonCodec<ServiceFields> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, ServiceFields value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("category");
                ServiceCategory.CODEC.write(out, value.category);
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
            public ServiceFields read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                ServiceCategory category = null;
                String name = null;
                Integer minutes = null;
                List<SizePrice> prices = List.of();
                String color = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "category" -> category = ServiceCategory.CODEC.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    case "minutes" -> minutes = Codecs.INT.read(in);
                    case "prices" -> prices = Codecs.listOf(SizePrice.CODEC).read(in);
                    case "color" -> color = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new ServiceFields(category, name, minutes, prices, color);
            }
        };
    }

    /**
     * A service's prices, as the price table saves them
     *
     * @param id the service
     * @param prices its price for each of the four sizes
     */
    @Schema(description = "A service's prices, as the price table saves them")
    public record ServicePrices(
            @Schema(description = "The service") Long id,
            @Schema(description = "Its price for each of the four sizes") List<SizePrice> prices) {

        public static final JsonCodec<ServicePrices> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, ServicePrices value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.name("prices");
                Codecs.listOf(SizePrice.CODEC).write(out, value.prices);
                out.endObject();
            }

            @Override
            public ServicePrices read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                List<SizePrice> prices = List.of();
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "prices" -> prices = Codecs.listOf(SizePrice.CODEC).read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new ServicePrices(id, prices);
            }
        };
    }

    /**
     * A category of services
     *
     * @param id the category
     * @param color its color on the schedule, #rrggbb
     * @param handledBy the profile that handles it
     */
    @Schema(description = "A category of services")
    public record CategoryRow(
            @Schema(description = "The category") ServiceCategory id,
            @Schema(description = "Its color on the schedule, #rrggbb") String color,
            @Schema(description = "The profile that handles it") Profile handledBy) {

        public static final JsonCodec<CategoryRow> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, CategoryRow value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                ServiceCategory.CODEC.write(out, value.id);
                out.name("color");
                Codecs.STRING.write(out, value.color);
                out.name("handledBy");
                Profile.CODEC.write(out, value.handledBy);
                out.endObject();
            }

            @Override
            public CategoryRow read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                ServiceCategory id = null;
                String color = null;
                Profile handledBy = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = ServiceCategory.CODEC.read(in);
                    case "color" -> color = Codecs.STRING.read(in);
                    case "handledBy" -> handledBy = Profile.CODEC.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new CategoryRow(id, color, handledBy);
            }
        };
    }
}
