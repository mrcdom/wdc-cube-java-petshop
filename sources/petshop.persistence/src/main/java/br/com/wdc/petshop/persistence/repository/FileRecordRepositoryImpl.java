package br.com.wdc.petshop.persistence.repository;

import static br.com.wdc.framework.jooq.Columns.keyOf;
import static br.com.wdc.petshop.persistence.scheme.Sequences.SQ_FILE;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_FILE;

import java.util.Arrays;
import java.util.List;

import org.jooq.Condition;
import org.jooq.SortField;
import org.jooq.impl.DSL;

import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.repository.RowCap;
import br.com.wdc.framework.jooq.ChangedColumns;
import br.com.wdc.framework.jooq.CriterionTranslator;
import br.com.wdc.framework.jooq.JsonChildQueryBuilder;
import br.com.wdc.framework.jooq.JsonQuery;
import br.com.wdc.framework.jooq.JsonQueryBuilder;
import br.com.wdc.framework.jooq.NewColumns;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.filerecord.FileRecordCriteria;
import br.com.wdc.petshop.domain.filerecord.FileRecordRepository;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.persistence.scheme.tables.EnFile;

/** The records of the stored files over jOOQ, by key. */
public class FileRecordRepositoryImpl extends BaseRepositoryImpl implements FileRecordRepository {

    // @formatter:off
    public static final JsonQuery<FileRecord, EnFile> QUERY = new JsonQueryBuilder<FileRecord, EnFile>()
            .setAlias("fi")
            .setBeanFactory(FileRecord::new)
            .setTableFactory(EN_FILE::as)
            .setDSLContextSupplier(FileRecordRepositoryImpl::dsl)
            .setOrdering(FileRecordRepositoryImpl::orderingOf)
            .addI64("id",        f -> f.id(),        (f, v) -> f.withId(v),        t -> t.ID)
            .addStr("name",      f -> f.name(),      (f, v) -> f.withName(v),      t -> t.NAME)
            .addStr("type",      f -> f.type(),      (f, v) -> f.withType(v),      t -> t.TYPE)
            .addI32("size",      f -> f.size(),      (f, v) -> f.withSize(v),      t -> t.SIZE)
            .addLdt("createdAt", f -> f.createdAt(), (f, v) -> f.withCreatedAt(v), t -> t.CREATED_AT)
            .lazy(qb -> qb
                    .addBeanField("user", f -> f.user(), (f, v) -> f.withUser(v), UserRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().USER_ID))
                                    .and(UserRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.USER_ID)))
            .build();
    // @formatter:on

    public static List<SortField<?>> orderingOf(EnFile t, Object criteria) {
        return List.of(t.ID.asc());
    }

    public static Condition applyConditions(JsonChildQueryBuilder<?, EnFile> cq) {
        if (cq.getCriteria() instanceof FileRecordCriteria criteria) {
            return new ApplyConditions(cq.getChildTable()).apply(criteria);
        }
        return DSL.noCondition();
    }

    @Override
    public int count(FileRecordCriteria criteria) {
        return dsl().selectCount()
                .from(EN_FILE)
                .where(new ApplyConditions(EN_FILE).apply(criteria))
                .fetchOne()
                .value1();
    }

    @Override
    public List<FileRecord> fetch(FileRecordCriteria criteria, int offset, int limit) {
        var queryLimit = RowCap.queryLimit(offset, limit);
        var projection = criteria != null && criteria.projection() != null ? criteria.projection() : newProjection();
        return RowCap.fetched(limit, QUERY.fetchToList(projection, (t, q, _) -> {
            var step = q.where(new ApplyConditions(t).apply(criteria));
            step.orderBy(orderingOf(t, criteria));
            step.limit(queryLimit);
            if (offset > 0) {
                step.offset(offset);
            }
        }));
    }

    @Override
    public boolean insert(FileRecord file, FileRecord projection) {
        var dsl = dsl();
        if (file.id() == null) {
            file.withId(dsl.nextval(SQ_FILE));
        }
        return NewColumns.of(dsl, EN_FILE, file, projection)
                .put(EN_FILE.ID, file.id())
                .set(FileRecord::name, EN_FILE.NAME)
                .set(FileRecord::type, EN_FILE.TYPE)
                .set(FileRecord::size, EN_FILE.SIZE)
                .set(FileRecord::createdAt, EN_FILE.CREATED_AT)
                .set(keyOf(FileRecord::user, User::id), EN_FILE.USER_ID)
                .execute() > 0;
    }

    @Override
    public boolean update(FileRecord newBean, FileRecord oldBean, FileRecord projection) {
        if (newBean == null) {
            throw new InvalidRequestException("update of FileRecord without the new state");
        }
        var id = requireKey(newBean.id(), "update of FileRecord");
        if (projection == null) {
            projection = newProjection();
            if (oldBean == null) {
                oldBean = new FileRecord();
            }
        }
        var columns = ChangedColumns.of(dsl(), EN_FILE, newBean, oldBean, projection);
        columns.set(FileRecord::name, EN_FILE.NAME);
        columns.set(FileRecord::type, EN_FILE.TYPE);
        columns.set(FileRecord::size, EN_FILE.SIZE);
        columns.set(FileRecord::createdAt, EN_FILE.CREATED_AT);
        columns.set(keyOf(FileRecord::user, User::id), EN_FILE.USER_ID);
        return columns.execute(EN_FILE.ID.eq(id));
    }

    /** Needs a criterion. */
    @Override
    public int delete(FileRecordCriteria criteria) {
        requireFilter("FileRecord", criteria);
        return dsl().deleteFrom(EN_FILE)
                .where(new ApplyConditions(EN_FILE).apply(criteria))
                .execute();
    }

    static final class ApplyConditions {

        private final EnFile t;

        ApplyConditions(EnFile t) {
            this.t = t;
        }

        Condition apply(FileRecordCriteria criteria) {
            if (criteria == null) {
                return DSL.noCondition();
            }
            return CriterionTranslator.and(Arrays.asList(
                    CriterionTranslator.translate(this.t.ID, criteria.fileId()),
                    CriterionTranslator.translate(this.t.USER_ID, criteria.userId()),
                    CriterionTranslator.anyOf(criteria.anyOf(), this::apply)));
        }
    }
}
