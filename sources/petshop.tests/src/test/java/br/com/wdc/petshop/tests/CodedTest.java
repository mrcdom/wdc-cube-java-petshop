package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

import br.com.wdc.framework.commons.lang.Coded;
import br.com.wdc.petshop.api.report.ReportStructs.ReportPeriod;
import br.com.wdc.petshop.api.sale.SaleStructs.SalePeriod;
import br.com.wdc.petshop.presentation.component.periodpicker.Period;
import org.junit.Test;

/**
 * The codes the address and the browser's store write (framework ADR 0125, pet shop ADR 0009): each enum of the
 * presentation's has one per constant, its own ({@link Coded}) or its name in lower camel case, none blank and none
 * twice, so that reading one back finds the constant that wrote it; and the period's constants are the actions'.
 */
public class CodedTest {

    @Test
    public void everyEnum_hasACodeOfItsOwnPerConstant() throws Exception {
        var enums = PresentationClasses.all()
                .stream()
                .filter(Class::isEnum)
                .toList();
        assertTrue("no enum found", enums.size() > 15);
        assertTrue("no enum with codes of its own", enums.stream()
                .anyMatch(Coded.class::isAssignableFrom));
        var wrong = new ArrayList<String>();
        for (var type : enums) {
            var seen = new HashSet<String>();
            for (var constant : type.getEnumConstants()) {
                var code = Coded.codeOf((Enum<?>) constant);
                if (code == null || code.isBlank() || !code.equals(code.strip()) || !seen.add(code)) {
                    wrong.add(type.getSimpleName() + "." + constant + " = '" + code + "'");
                }
            }
        }
        assertEquals("a code blank or taken twice", List.of(), wrong);
    }

    @Test
    public void thePeriods_areTheActions() {
        var names = Arrays.stream(Period.values())
                .map(Enum::name)
                .toList();
        assertEquals(names, Arrays.stream(ReportPeriod.values())
                .map(Enum::name)
                .toList());
        assertEquals(names, Arrays.stream(SalePeriod.values())
                .map(Enum::name)
                .toList());
    }
}
