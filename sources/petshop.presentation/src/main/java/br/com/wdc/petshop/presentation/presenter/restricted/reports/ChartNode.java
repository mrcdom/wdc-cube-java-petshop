package br.com.wdc.petshop.presentation.presenter.restricted.reports;

import java.util.List;
import java.util.Objects;

import br.com.wdc.petshop.api.report.ReportStructs.ReportNodeKind;

/** A node of a report's tree */
public final class ChartNode {

    public String id;

    /** What it stands for */
    public ReportNodeKind kind;

    /** Its name; the code for a service category and a size; empty for the root, which the view words */
    public String name;

    /** In cents, or a count of pets */
    public Long value;

    /** A top category's customers; null otherwise */
    public Long customers;

    public List<ChartNode> children;

    public ChartNode() {
    }

    public ChartNode(String id, ReportNodeKind kind, String name, Long value, Long customers,
            List<ChartNode> children) {
        this.id = id;
        this.kind = kind;
        this.name = name;
        this.value = value;
        this.customers = customers;
        this.children = children;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ChartNode that && Objects.equals(this.id, that.id)
                && Objects.equals(this.kind, that.kind)
                && Objects.equals(this.name, that.name)
                && Objects.equals(this.value, that.value)
                && Objects.equals(this.customers, that.customers)
                && Objects.equals(this.children, that.children);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id, this.kind, this.name, this.value, this.customers, this.children);
    }
}
