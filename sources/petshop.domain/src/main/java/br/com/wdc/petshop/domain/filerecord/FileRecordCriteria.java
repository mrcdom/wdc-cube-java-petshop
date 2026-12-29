package br.com.wdc.petshop.domain.filerecord;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import br.com.wdc.framework.domain.criteria.ComparableCriterion;
import br.com.wdc.framework.domain.criteria.Criteria;
import br.com.wdc.framework.domain.criteria.Criterion;

/** The file records' criteria. Without ordering, by key. */
public class FileRecordCriteria implements Criteria {

    // :: Projection

    private FileRecord projection;

    public FileRecord projection() {
        return projection;
    }

    public FileRecordCriteria withProjection(FileRecord projection) {
        this.projection = projection;
        return this;
    }

    // :: Criteria

    private final ComparableCriterion<FileRecordCriteria, Long> fileId = new ComparableCriterion<>(this, "fileId");

    public ComparableCriterion<FileRecordCriteria, Long> fileId() {
        return fileId;
    }

    public boolean hasFileId() {
        return fileId.isSet();
    }

    /** Shortcut for {@code fileId().eq(value)}; {@code null} does not filter. */
    public FileRecordCriteria withFileId(Long value) {
        return value == null ? this : fileId().eq(value);
    }

    /** A condition on {@code fileId}, the fluent way: {@code withFileId(fileId -> fileId.eq(value))}. */
    public FileRecordCriteria withFileId(Consumer<ComparableCriterion<FileRecordCriteria, Long>> condition) {
        return Criteria.with(this, fileId, condition);
    }

    private final ComparableCriterion<FileRecordCriteria, Long> userId = new ComparableCriterion<>(this, "userId");

    public ComparableCriterion<FileRecordCriteria, Long> userId() {
        return userId;
    }

    public boolean hasUserId() {
        return userId.isSet();
    }

    /** Shortcut for {@code userId().eq(value)}; {@code null} does not filter. */
    public FileRecordCriteria withUserId(Long value) {
        return value == null ? this : userId().eq(value);
    }

    /** A condition on {@code userId}, the fluent way: {@code withUserId(userId -> userId.eq(value))}. */
    public FileRecordCriteria withUserId(Consumer<ComparableCriterion<FileRecordCriteria, Long>> condition) {
        return Criteria.with(this, userId, condition);
    }

    @Override
    public List<Criterion<?, ?>> criterions() {
        return List.of(fileId, userId);
    }

    // :: Alternative groups

    private List<FileRecordCriteria> anyOf = List.of();

    @Override
    public List<FileRecordCriteria> anyOf() {
        return anyOf;
    }

    public boolean hasAnyOf() {
        return !anyOf.isEmpty();
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public FileRecordCriteria withAnyOf(List<FileRecordCriteria> groups) {
        this.anyOf = groups == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(groups));
        return this;
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public FileRecordCriteria withAnyOf(FileRecordCriteria... groups) {
        return withAnyOf(Arrays.asList(groups));
    }
}
