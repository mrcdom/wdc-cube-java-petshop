package br.com.wdc.petshop.api.impl.stock;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.stock.StockStructs;
import br.com.wdc.petshop.api.stock.StockStructs.LevelRow;
import br.com.wdc.petshop.api.stock.StockStructs.MovementRow;
import br.com.wdc.petshop.api.stock.StockStructs.StockRow;
import br.com.wdc.petshop.domain.category.Category;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.stocklevel.StockLevel;
import br.com.wdc.petshop.domain.stocklevel.StockStatus;
import br.com.wdc.petshop.domain.stockmovement.StockMovement;
import br.com.wdc.petshop.domain.supplier.Supplier;
import br.com.wdc.petshop.domain.unit.Unit;

/** A level and a movement as the actions of the subject {@code stock} answer them, and the unit they are asked for. */
final class StockRows {

    static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private StockRows() {
    }

    /** The unit asked for, one of the caller's; their first when none is; {@code UNIT_NOT_YOURS} otherwise. */
    static long unitOf(Long asked, ApiContext context) {
        var units = UserUnits.of(context);
        var unitId = asked != null ? asked : units.isEmpty() ? null : units.get(0);
        if (unitId == null || !units.contains(unitId)) {
            throw new ApiException(StockStructs.Error.UNIT_NOT_YOURS);
        }
        return unitId;
    }

    /** A row's projection: the level and its product's data, its category's and supplier's names. */
    static StockLevel rowProjection() {
        var pv = ProjectionValues.INSTANCE;
        return new StockLevel().withProduct(new Product().withId(pv.i64)
                .withSku(pv.str)
                .withName(pv.str)
                .withCost(pv.i32)
                .withPrice(pv.i32)
                .withCategory(new Category().withId(pv.i64)
                        .withName(pv.str))
                .withSupplier(new Supplier().withId(pv.i64)
                        .withName(pv.str)))
                .withUnit(new Unit().withId(pv.i64))
                .withQuantity(pv.i32)
                .withMinimum(pv.i32)
                .withBatch(pv.str)
                .withExpires(LocalDate.MIN);
    }

    static StockRow rowOf(StockLevel level) {
        var product = level.product();
        var cost = product.cost() == null ? 0 : product.cost();
        return new StockRow(product.id(), level.unit()
                .id(), level.quantity(), level.minimum(), text(level.batch()), dayOf(level.expires()), text(product
                        .sku()),
                text(product.name()), product.category() == null ? null
                        : product.category()
                                .id(),
                product.category() == null ? "" : text(product.category()
                        .name()),
                product.supplier() == null ? null
                        : product.supplier()
                                .id(),
                product.supplier() == null ? "" : text(product.supplier()
                        .name()),
                cost, product.price() == null ? 0 : product.price(), Math.max(0, level.quantity()) * cost, StockStatus
                        .of(level.quantity(), level.minimum())
                        .name());
    }

    static LevelRow levelOf(StockLevel level, long productId, long unitId) {
        return new LevelRow(productId, unitId, level.quantity(), level.minimum(), text(level.batch()), dayOf(level
                .expires()));
    }

    static MovementRow movementOf(StockMovement movement) {
        return new MovementRow(movement.id(), movement.product()
                .id(), movement.unit()
                        .id(),
                movement.kind()
                        .name(),
                movement.quantity(), movement.at() == null ? "" : MINUTE.format(movement.at()), movement
                        .user() == null ? null
                                : movement.user()
                                        .id());
    }

    static String dayOf(LocalDate day) {
        return day == null ? null : day.toString();
    }

    static String text(String value) {
        return value == null ? "" : value;
    }
}
