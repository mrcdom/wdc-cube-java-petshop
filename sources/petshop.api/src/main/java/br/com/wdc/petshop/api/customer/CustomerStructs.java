package br.com.wdc.petshop.api.customer;

import java.util.List;
import java.util.Set;

import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.JsonRecord;
import br.com.wdc.framework.api.ParamType;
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
     * @param id         the customer's key
     * @param name       the name
     * @param cpf        the CPF, digits only
     * @param phones     the phones, digits only, the first the main one
     * @param email      the e-mail; empty when none
     * @param cep        the CEP, digits only; empty when none
     * @param address    the address line
     * @param referredBy who referred them; null when no one
     * @param marketing  whether they accept offers
     * @param balance    the balance, in cents: negative is a debt
     * @param createdAt  when they registered, YYYY-MM-DDTHH:MM
     * @param unitId     the unit they are registered at
     * @param unitName   the unit's name
     * @param petCount   how many pets they have
     * @param situation  where they stand today
     */
    @Schema(description = "A customer, with their unit's name, their pet count and their situation today")
    @JsonRecord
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

        public static final JsonCodec<CustomerRow> CODEC = CustomerStructsCustomerRowCodec.INSTANCE;
    }

    /**
     * What a registration writes: every field, on a creation and on a change
     *
     * @param name       the name, 3 to 80 letters
     * @param cpf        the CPF, with or without its punctuation
     * @param phones     the phones, at least one, with the area code
     * @param email      the e-mail; empty when none
     * @param cep        the CEP; empty when none
     * @param address    the address line; empty when none
     * @param referredBy who referred them; null when no one
     * @param marketing  whether they accept offers
     * @param unitId     the unit they register at; null: the caller's first
     */
    @Schema(description = "What a registration writes: every field, on a creation and on a change")
    @JsonRecord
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

        public static final JsonCodec<CustomerFields> CODEC = CustomerStructsCustomerFieldsCodec.INSTANCE;
    }
}
