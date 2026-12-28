package br.com.wdc.petshop.api.impl;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.i18n.PetshopMessages.Language;

/** The ambient of an action's request (pet shop D25): the client's language, and its today. */
public final class PetshopAmbients {

    private PetshopAmbients() {
    }

    /** In the request's language, on its day, over every unit's stock. */
    public static PetshopAmbient of(ApiContext context) {
        return PetshopAmbient.of(Language.match(context.language()), context.today());
    }
}
