package br.com.wdc.petshop.api.impl.service;

import java.util.Arrays;
import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.service.ServiceCategoryQuery;
import br.com.wdc.petshop.api.service.ServiceStructs.CategoryRow;
import br.com.wdc.petshop.api.service.ServiceStructs;
import br.com.wdc.petshop.api.user.UserStructs;
import br.com.wdc.petshop.domain.service.ServiceCategory;

/** The categories of services, in their order (the view words their names). */
public final class ServiceCategoryQueryImpl implements ApiCall<ServiceCategoryQuery, List<CategoryRow>> {

    private final ApiContext context;

    ServiceCategoryQueryImpl(ApiContext context) {
        this.context = context;
    }

    @Override
    public List<CategoryRow> run(ServiceCategoryQuery action) {
        this.context.requireUser();
        return Arrays.stream(ServiceCategory.values())
                .map(category -> new CategoryRow(Codes.as(ServiceStructs.ServiceCategory.class, category), category
                        .color(), Codes.as(UserStructs.Profile.class, category.handledBy())))
                .toList();
    }
}
