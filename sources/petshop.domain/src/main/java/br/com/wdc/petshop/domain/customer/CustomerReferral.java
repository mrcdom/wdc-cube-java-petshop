package br.com.wdc.petshop.domain.customer;

/**
 * A referral ({@link CustomerRepository#referrals}): who referred a customer, and the customer, by key. Two keys, so a
 * network of every customer reads light.
 */
public record CustomerReferral(long referrerId, long customerId) {
}
