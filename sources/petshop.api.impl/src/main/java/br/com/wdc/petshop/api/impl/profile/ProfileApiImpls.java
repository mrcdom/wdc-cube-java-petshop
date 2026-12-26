package br.com.wdc.petshop.api.impl.profile;

import br.com.wdc.framework.api.server.ApiRegistry;
import br.com.wdc.petshop.api.profile.ProfileQuery;

/** The implementations of the subject {@code profile}. */
public final class ProfileApiImpls {

    private ProfileApiImpls() {
    }

    public static ApiRegistry register(ApiRegistry registry) {
        return registry.register(ProfileQuery.CONTRACT, new ProfileQueryImpl());
    }
}
