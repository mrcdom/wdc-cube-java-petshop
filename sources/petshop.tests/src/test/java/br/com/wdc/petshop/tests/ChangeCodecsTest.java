package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.List;

import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.commons.serialization.JsonStreamReader;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleStatus;
import br.com.wdc.petshop.api.sale.SaleUpdate.SaleChanges;
import br.com.wdc.petshop.api.supplier.PurchaseOrderUpdate.OrderChanges;
import br.com.wdc.petshop.api.supplier.SupplierStructs.PurchaseOrderStatus;
import org.junit.Test;

/**
 * A change's items as a REST client sends them (framework ADR 0134, a list's {@code nullable}): left out or {@code null}
 * they stay as they are, {@code []} leaves none.
 */
public class ChangeCodecsTest {

    @Test
    public void aSaleChange_withoutItems_keepsThem() {
        assertNull("left out", read(SaleChanges.CODEC, "{\"status\":\"CANCELLED\"}").items());
        assertNull(read(SaleChanges.CODEC, "{\"items\":null}").items());
        assertEquals("none now", List.of(), read(SaleChanges.CODEC, "{\"items\":[]}").items());
        assertEquals(SaleStatus.CANCELLED, read(SaleChanges.CODEC, "{\"status\":\"CANCELLED\"}").status());
        assertEquals(1, read(SaleChanges.CODEC, "{\"items\":[{\"kind\":\"PRODUCT\",\"refId\":3,\"quantity\":1}]}")
                .items()
                .size());
    }

    @Test
    public void anOrderChange_withoutItems_keepsThem() {
        var sent = read(OrderChanges.CODEC, "{\"status\":\"SENT\"}");
        assertEquals(PurchaseOrderStatus.SENT, sent.status());
        assertNull("left out", sent.items());
        assertNull(read(OrderChanges.CODEC, "{\"status\":\"SENT\",\"items\":null}").items());
        assertEquals("none now", List.of(), read(OrderChanges.CODEC, "{\"items\":[]}").items());
    }

    private static <T> T read(JsonCodec<T> codec, String json) {
        return codec.read(new JsonStreamReader(json));
    }
}
