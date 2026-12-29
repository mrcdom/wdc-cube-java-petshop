package br.com.wdc.petshop.presentation.presenter.restricted.stock;

import java.util.List;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.petshop.api.stock.StockStructs.StockGrouping;
import br.com.wdc.petshop.api.stock.StockStructs.StockSort;

/**
 * What the stock's list shows, as the address carries it: the grouping, the alerts alone, the search, the page and the
 * order (empty: the default).
 */
public record StockWhere(StockGrouping group, boolean alerts, String search, int page, List<SortTerm<StockSort>> sort) {

    public StockWhere onPage(int to) {
        return new StockWhere(this.group, this.alerts, this.search, to, this.sort);
    }
}
