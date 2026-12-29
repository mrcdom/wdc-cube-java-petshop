package br.com.wdc.petshop.domain.category;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.util.concurrent.atomic.AtomicReference;

import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.petshop.domain.AmbientRepository;

/**
 * The categories. The name and each attribute's name are translated. The attributes and the relations are owned: an
 * insert writes them, an update rewrites them when projected and changed (an attribute's name in the ambient's
 * language, pet shop D29), a delete takes them along. The product count is derived (read-only). Without ordering, by
 * key. A delete needs a criterion, and keeps a category that still has products or children.
 */
public interface CategoryRepository
        extends Repository<Category, CategoryCriteria, Long>, AmbientRepository<CategoryRepository> {

    AtomicReference<CategoryRepository> BEAN = new AtomicReference<>();

    @Override
    default Category newProjection() {
        return new Category()
                .withId(PV.i64)
                .withParent(new Category().withId(PV.i64))
                .withName(PV.str);
    }

    @Override
    default Category fetchById(Long categoryId, Category projection) {
        if (categoryId == null) {
            return null;
        }
        var found = fetch(new CategoryCriteria()
                .withCategoryId(categoryId)
                .withProjection(projection != null ? projection : newProjection()), 0, 1);
        return found.isEmpty() ? null : found.get(0);
    }
}
