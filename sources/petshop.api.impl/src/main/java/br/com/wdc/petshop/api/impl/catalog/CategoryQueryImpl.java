package br.com.wdc.petshop.api.impl.catalog;

import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.catalog.CatalogStructs;
import br.com.wdc.petshop.api.catalog.CatalogStructs.CategoryRow;
import br.com.wdc.petshop.api.catalog.CatalogStructs.Relation;
import br.com.wdc.petshop.api.catalog.CategoryQuery;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.domain.category.Category;
import br.com.wdc.petshop.domain.category.CategoryAttribute;

/** The categories of products, for any member of the staff, each with its products and its descendants'. */
public final class CategoryQueryImpl implements ApiCall<CategoryQuery, List<CategoryRow>> {

    private final ApiContext context;

    private final Repos repos;

    CategoryQueryImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public List<CategoryRow> run(CategoryQuery action) {
        this.context.requireUser();
        var categories = AuxCategoryTree.read(this.repos);
        var counts = categories.productCounts();
        return categories.all()
                .stream()
                .map(category -> new CategoryRow(category.id(), categories.parentOf(category), category
                        .name() == null ? "" : category.name(),
                        category.attributes() == null ? List.of()
                                : category.attributes()
                                        .stream()
                                        .map(CategoryAttribute::name)
                                        .toList(),
                        category.relations() == null ? List.of()
                                : category.relations()
                                        .stream()
                                        .map(relation -> new Relation(Codes.as(
                                                CatalogStructs.CategoryRelationKind.class, relation.kind()),
                                                idOf(relation.target())))
                                        .toList(),
                        counts.getOrDefault(category.id(), 0)))
                .toList();
    }

    private static Long idOf(Category category) {
        return category == null ? null : category.id();
    }
}
