package br.com.wdc.petshop.api.customer;

import java.util.List;
import java.util.Set;

import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What more than one action of the subject {@code customer} uses: its errors, the customer's row and what a
 * registration writes.
 */
public final class CustomerStructs {

    /** Who registers and changes customers. */
    public static final Set<Profile> WRITERS = Set.of(Profile.MANAGER, Profile.RECEPTIONIST, Profile.CASHIER);

    /** Who deletes customers. */
    public static final Set<Profile> DELETERS = Set.of(Profile.MANAGER, Profile.RECEPTIONIST);

    private CustomerStructs() {
    }

    /** The fields a list of customers orders by: the criteria's fields of the same names. */
    public enum CustomerSort {

        /** Their id. */
        ID,

        /** Their name. */
        NAME,

        /** Their CPF. */
        CPF,

        /** When they were registered. */
        CREATED_AT,

        /** Their balance. */
        BALANCE,

        /** How many pets they have. */
        PET_COUNT,

        /** Their unit's name. */
        UNIT_NAME,

        /** Where they stand. */
        SITUATION;
    }

    /** Where a customer stands on a day. */
    @Schema(description = "Where a customer stands on a day")
    public enum CustomerSituation {

        /** A visit, a sale or the registration in the last days. */
        ACTIVE,

        /** None of them in the last days. */
        INACTIVE,

        /** A negative balance. */
        DEBTOR;

        public static final JsonCodec<CustomerSituation> CODEC = Codecs.enumOf(CustomerSituation::valueOf);

        public static final ParamType<CustomerSituation> PARAM = ParamType.enumOf(values(), CustomerSituation::valueOf);
    }

    /** The failures of the subject {@code customer}. */
    public enum Error implements ApiError {

        /** No such customer. */
        CUSTOMER_NOT_FOUND(404, "No such customer."),

        /** Another customer has the CPF. */
        CPF_TAKEN(409, "A customer with this CPF already exists."),

        /** The customer has visits or purchases on record. */
        CUSTOMER_IN_USE(409, "The customer has visits or purchases on record and cannot be deleted."),

        /** A CEP outside the chain's ranges. */
        CEP_NOT_FOUND(404, "The CEP is not in the chain's ranges."),

        /** A name missing, shorter than 3 letters or longer than 80. */
        INVALID_NAME(400, "The name has 3 to 80 letters."),

        /** A CPF whose check digits are wrong. */
        INVALID_CPF(400, "Invalid CPF."),

        /** No phone. */
        PHONE_REQUIRED(400, "At least one phone is required."),

        /** A phone without 10 or 11 digits (its param {@code phone}). */
        INVALID_PHONE(400, "A phone has 10 or 11 digits, with the area code."),

        /** An e-mail not in the form name@domain.tld, or longer than 120. */
        INVALID_EMAIL(400, "Invalid e-mail."),

        /** A CEP without 8 digits. */
        INVALID_CEP(400, "The CEP has 8 digits."),

        /** A referrer that does not exist, or the customer themselves. */
        REFERRER_MISSING(400, "The referrer does not exist."),

        /** A unit that does not exist. */
        UNIT_MISSING(400, "The unit does not exist.");

        private final int status;

        private final String message;

        Error(int status, String message) {
            this.status = status;
            this.message = message;
        }

        @Override
        public String subject() {
            return "customer";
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
     * A customer, with their unit's name, their pet count and their situation today
     *
     * @param id the customer's key
     * @param name the name
     * @param cpf the CPF, digits only
     * @param phones the phones, digits only, the first the main one
     * @param email the e-mail; empty when none
     * @param cep the CEP, digits only; empty when none
     * @param address the address line
     * @param referredBy who referred them; null when no one
     * @param marketing whether they accept offers
     * @param balance the balance, in cents: negative is a debt
     * @param createdAt when they registered, YYYY-MM-DDTHH:MM
     * @param unitId the unit they are registered at
     * @param unitName the unit's name
     * @param petCount how many pets they have
     * @param situation where they stand today
     */
    @Schema(description = "A customer, with their unit's name, their pet count and their situation today")
    public record CustomerRow(
            @Schema(description = "The customer's key") Long id,
            @Schema(description = "The name") String name,
            @Schema(description = "The CPF, digits only") String cpf,
            @Schema(description = "The phones, digits only, the first the main one") List<String> phones,
            @Schema(description = "The e-mail; empty when none") String email,
            @Schema(description = "The CEP, digits only; empty when none") String cep,
            @Schema(description = "The address line") String address,
            @Schema(description = "Who referred them; null when no one") Long referredBy,
            @Schema(description = "Whether they accept offers") Boolean marketing,
            @Schema(description = "The balance, in cents: negative is a debt") Integer balance,
            @Schema(description = "When they registered, YYYY-MM-DDTHH:MM") String createdAt,
            @Schema(description = "The unit they are registered at") Long unitId,
            @Schema(description = "The unit's name") String unitName,
            @Schema(description = "How many pets they have") Integer petCount,
            @Schema(description = "Where they stand today") CustomerSituation situation) {

        public static final JsonCodec<CustomerRow> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, CustomerRow value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("cpf");
                Codecs.STRING.write(out, value.cpf);
                out.name("phones");
                Codecs.listOf(Codecs.STRING).write(out, value.phones);
                out.name("email");
                Codecs.STRING.write(out, value.email);
                out.name("cep");
                Codecs.STRING.write(out, value.cep);
                out.name("address");
                Codecs.STRING.write(out, value.address);
                out.name("referredBy");
                Codecs.LONG.write(out, value.referredBy);
                out.name("marketing");
                Codecs.BOOLEAN.write(out, value.marketing);
                out.name("balance");
                Codecs.INT.write(out, value.balance);
                out.name("createdAt");
                Codecs.STRING.write(out, value.createdAt);
                out.name("unitId");
                Codecs.LONG.write(out, value.unitId);
                out.name("unitName");
                Codecs.STRING.write(out, value.unitName);
                out.name("petCount");
                Codecs.INT.write(out, value.petCount);
                out.name("situation");
                CustomerSituation.CODEC.write(out, value.situation);
                out.endObject();
            }

            @Override
            public CustomerRow read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                String name = null;
                String cpf = null;
                List<String> phones = List.of();
                String email = null;
                String cep = null;
                String address = null;
                Long referredBy = null;
                Boolean marketing = null;
                Integer balance = null;
                String createdAt = null;
                Long unitId = null;
                String unitName = null;
                Integer petCount = null;
                CustomerSituation situation = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    case "cpf" -> cpf = Codecs.STRING.read(in);
                    case "phones" -> phones = Codecs.listOf(Codecs.STRING).read(in);
                    case "email" -> email = Codecs.STRING.read(in);
                    case "cep" -> cep = Codecs.STRING.read(in);
                    case "address" -> address = Codecs.STRING.read(in);
                    case "referredBy" -> referredBy = Codecs.LONG.read(in);
                    case "marketing" -> marketing = Codecs.BOOLEAN.read(in);
                    case "balance" -> balance = Codecs.INT.read(in);
                    case "createdAt" -> createdAt = Codecs.STRING.read(in);
                    case "unitId" -> unitId = Codecs.LONG.read(in);
                    case "unitName" -> unitName = Codecs.STRING.read(in);
                    case "petCount" -> petCount = Codecs.INT.read(in);
                    case "situation" -> situation = CustomerSituation.CODEC.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new CustomerRow(id, name, cpf, phones, email, cep, address, referredBy, marketing, balance,
                        createdAt, unitId, unitName, petCount, situation);
            }
        };
    }

    /**
     * What a registration writes: every field, on a creation and on a change
     *
     * @param name the name, 3 to 80 letters
     * @param cpf the CPF, with or without its punctuation
     * @param phones the phones, at least one, with the area code
     * @param email the e-mail; empty when none
     * @param cep the CEP; empty when none
     * @param address the address line; empty when none
     * @param referredBy who referred them; null when no one
     * @param marketing whether they accept offers
     * @param unitId the unit they register at; null: the caller's first
     */
    @Schema(description = "What a registration writes: every field, on a creation and on a change")
    public record CustomerFields(
            @Schema(description = "The name, 3 to 80 letters") String name,
            @Schema(description = "The CPF, with or without its punctuation") String cpf,
            @Schema(description = "The phones, at least one, with the area code") List<String> phones,
            @Schema(description = "The e-mail; empty when none") String email,
            @Schema(description = "The CEP; empty when none") String cep,
            @Schema(description = "The address line; empty when none") String address,
            @Schema(description = "Who referred them; null when no one") Long referredBy,
            @Schema(description = "Whether they accept offers") Boolean marketing,
            @Schema(description = "The unit they register at; null: the caller's first") Long unitId) {

        public static final JsonCodec<CustomerFields> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, CustomerFields value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("cpf");
                Codecs.STRING.write(out, value.cpf);
                out.name("phones");
                Codecs.listOf(Codecs.STRING).write(out, value.phones);
                out.name("email");
                Codecs.STRING.write(out, value.email);
                out.name("cep");
                Codecs.STRING.write(out, value.cep);
                out.name("address");
                Codecs.STRING.write(out, value.address);
                out.name("referredBy");
                Codecs.LONG.write(out, value.referredBy);
                out.name("marketing");
                Codecs.BOOLEAN.write(out, value.marketing);
                out.name("unitId");
                Codecs.LONG.write(out, value.unitId);
                out.endObject();
            }

            @Override
            public CustomerFields read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String name = null;
                String cpf = null;
                List<String> phones = List.of();
                String email = null;
                String cep = null;
                String address = null;
                Long referredBy = null;
                Boolean marketing = null;
                Long unitId = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "name" -> name = Codecs.STRING.read(in);
                    case "cpf" -> cpf = Codecs.STRING.read(in);
                    case "phones" -> phones = Codecs.listOf(Codecs.STRING).read(in);
                    case "email" -> email = Codecs.STRING.read(in);
                    case "cep" -> cep = Codecs.STRING.read(in);
                    case "address" -> address = Codecs.STRING.read(in);
                    case "referredBy" -> referredBy = Codecs.LONG.read(in);
                    case "marketing" -> marketing = Codecs.BOOLEAN.read(in);
                    case "unitId" -> unitId = Codecs.LONG.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new CustomerFields(name, cpf, phones, email, cep, address, referredBy, marketing, unitId);
            }
        };
    }
}
