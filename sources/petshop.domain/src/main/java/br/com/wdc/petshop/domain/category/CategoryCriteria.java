package br.com.wdc.petshop.domain.category;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import br.com.wdc.framework.domain.criteria.ComparableCriterion;
import br.com.wdc.framework.domain.criteria.Criteria;
import br.com.wdc.framework.domain.criteria.Criterion;

/** The categories' criteria. Without ordering, by key. */
public class CategoryCriteria implements Criteria {

    // :: Projection

    private Category projection;

    public Category projection() {
        return projection;
    }

    public CategoryCriteria withProjection(Category projection) {
        this.projection = projection;
        return this;
    }

    // :: Criteria

    private final ComparableCriterion<CategoryCriteria, Long> categoryId = new ComparableCriterion<>(this,
            "categoryId");

    public ComparableCriterion<CategoryCriteria, Long> categoryId() {
        return categoryId;
    }

    public boolean hasCategoryId() {
        return categoryId.isSet();
    }

    /** Shortcut for {@code categoryId().eq(value)}; {@code null} does not filter. */
    public CategoryCriteria withCategoryId(Long value) {
        return value == null ? this : categoryId().eq(value);
    }

    /**
     * A condition on {@code categoryId}, the fluent way: {@code withCategoryId(categoryId -> categoryId.eq(value))}.
     */
    public CategoryCriteria withCategoryId(Consumer<ComparableCriterion<CategoryCriteria, Long>> condition) {
        return Criteria.with(this, categoryId, condition);
    }

    private final ComparableCriterion<CategoryCriteria, Long> parentId = new ComparableCriterion<>(this, "parentId");

    public ComparableCriterion<CategoryCriteria, Long> parentId() {
        return parentId;
    }

    public boolean hasParentId() {
        return parentId.isSet();
    }

    /** Shortcut for {@code parentId().eq(value)}; {@code null} does not filter. */
    public CategoryCriteria withParentId(Long value) {
        return value == null ? this : parentId().eq(value);
    }

    /** A condition on {@code parentId}, the fluent way: {@code withParentId(parentId -> parentId.eq(value))}. */
    public CategoryCriteria withParentId(Consumer<ComparableCriterion<CategoryCriteria, Long>> condition) {
        return Criteria.with(this, parentId, condition);
    }

    @Override
    public List<Criterion<?, ?>> criterions() {
        return List.of(categoryId, parentId);
    }

    // :: Alternative groups

    private List<CategoryCriteria> anyOf = List.of();

    @Override
    public List<CategoryCriteria> anyOf() {
        return anyOf;
    }

    public boolean hasAnyOf() {
        return !anyOf.isEmpty();
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public CategoryCriteria withAnyOf(List<CategoryCriteria> groups) {
        this.anyOf = groups == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(groups));
        return this;
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public CategoryCriteria withAnyOf(CategoryCriteria... groups) {
        return withAnyOf(Arrays.asList(groups));
    }
}
