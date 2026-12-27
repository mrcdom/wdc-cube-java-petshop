package br.com.wdc.petshop.api.customer;

import br.com.wdc.framework.api.ApiError;

/** What more than one action of the subject {@code customer} uses: its errors. */
public final class CustomerStructs {

    private CustomerStructs() {
    }

    /** The failures of the subject {@code customer}. */
    public enum Error implements ApiError {

        /** A CEP outside the chain's ranges. */
        CEP_NOT_FOUND(404, "The CEP is not in the chain's ranges.");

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
}
