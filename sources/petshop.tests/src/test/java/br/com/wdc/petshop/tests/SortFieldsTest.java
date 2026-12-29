package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.List;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductSort;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerSort;
import br.com.wdc.petshop.api.pet.PetStructs.PetSort;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleSort;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierSort;
import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.pet.PetCriteria;
import br.com.wdc.petshop.domain.product.ProductCriteria;
import br.com.wdc.petshop.domain.sale.SaleCriteria;
import br.com.wdc.petshop.domain.supplier.SupplierCriteria;
import org.junit.Test;

/**
 * A list's fields are an enum of the contract and one of the criteria, of the same names (framework ADR 0125): the
 * implementation maps one to the other by name ({@code SortTerm.as}), so a name the criteria lack would be an internal
 * error at run time. Each constant of each list maps, and to the field of its name.
 */
public class SortFieldsTest {

    @Test
    public void eachListsFields_areTheCriteriasOfTheSameNames() {
        mapsWhole(CustomerSort.values(), CustomerCriteria.Field.class);
        mapsWhole(PetSort.values(), PetCriteria.Field.class);
        mapsWhole(ProductSort.values(), ProductCriteria.Field.class);
        mapsWhole(SupplierSort.values(), SupplierCriteria.Field.class);
        mapsWhole(SaleSort.values(), SaleCriteria.Field.class);
    }

    private static <S extends Enum<S>, F extends Enum<F>> void mapsWhole(S[] fields, Class<F> criteria) {
        List<SortTerm<S>> terms = Arrays.stream(fields)
                .map(SortTerm::desc)
                .toList();
        var mapped = SortTerm.as(terms, criteria);
        assertEquals(Arrays.stream(fields)
                .map(Enum::name)
                .toList(),
                mapped.stream()
                        .map(term -> term.field()
                                .name())
                        .toList());
        assertEquals("the direction kept", fields.length, mapped.stream()
                .filter(SortTerm::descending)
                .count());
    }
}
