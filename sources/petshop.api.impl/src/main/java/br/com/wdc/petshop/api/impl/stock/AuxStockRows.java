package br.com.wdc.petshop.api.impl.stock;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import br.com.wdc.petshop.api.catalog.CatalogStructs;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.stock.StockStructs.LevelRow;
import br.com.wdc.petshop.api.stock.StockStructs.MovementRow;
import br.com.wdc.petshop.api.stock.StockStructs.StockRow;
import br.com.wdc.petshop.api.stock.StockStructs;
import br.com.wdc.petshop.domain.category.Category;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.stocklevel.StockLevel;
import br.com.wdc.petshop.domain.stocklevel.StockStatus;
import br.com.wdc.petshop.domain.stockmovement.StockMovement;
import br.com.wdc.petshop.domain.supplier.Supplier;
import br.com.wdc.petshop.domain.unit.Unit;

/** A level and a movement as the actions of the subject {@code stock} answer them, and the unit they are asked for. */
final class AuxStockRows {

    static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private AuxStockRows() {
    }

    /** A row's projection: the level and its product's data, its category's and supplier's names. */
    static StockLevel rowProjection() {
        return new StockLevel()
                .withProduct(new Product()
                        .withId(PV.i64)
                        .withSku(PV.str)
                        .withName(PV.str)
                        .withCost(PV.i32)
                        .withPrice(PV.i32)
                        .withCategory(new Category()
                                .withId(PV.i64)
                                .withName(PV.str))
                        .withSupplier(new Supplier()
                                .withId(PV.i64)
                                .withName(PV.str)))
                .withUnit(new Unit().withId(PV.i64))
                .withQuantity(PV.i32)
                .withMinimum(PV.i32)
                .withBatch(PV.str)
                .withExpires(LocalDate.MIN);
    }

    static StockRow rowOf(StockLevel level) {
        var product = level.product();
        var cost = product.cost() == null ? 0 : product.cost();
        return new StockRow(product.id(), level.unit()
                .id(), level.quantity(), level.minimum(), text(level.batch()), dayOf(level.expires()),
                text(product
                        .sku()),
                text(product.name()), product.category() == null ? null
                        : product.category()
                                .id(),
                product.category() == null ? ""
                        : text(product.category()
                                .name()),
                product.supplier() == null ? null
                        : product.supplier()
                                .id(),
                product.supplier() == null ? ""
                        : text(product.supplier()
                                .name()),
                cost, product.price() == null ? 0 : product.price(), Math.max(0, level.quantity()) * cost, Codes.as(
                        CatalogStructs.StockStatus.class, StockStatus.of(level.quantity(), level.minimum())));
    }

    static LevelRow levelOf(StockLevel level, long productId, long unitId) {
        return new LevelRow(productId, unitId, level.quantity(), level.minimum(), text(level.batch()), dayOf(level
                .expires()));
    }

    static MovementRow movementOf(StockMovement movement) {
        return new MovementRow(movement.id(), movement.product()
                .id(),
                movement.unit()
                        .id(),
                Codes.as(StockStructs.StockMovementKind.class, movement.kind()),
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
