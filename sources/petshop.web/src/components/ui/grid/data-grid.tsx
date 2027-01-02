/*
 * Copyright (c) WeDoCode. MIT License (see LICENSE).
 *
 * Data grid in controlled mode, on top of TanStack Table (`@tanstack/table-core`, MIT): the rows, the sorting and the
 * page come from the scope; the grid only draws and asks (`onSort`, `onPage`). It serves the server-paginated lists.
 *
 * The TanStack table is a value derived from the scope, rebuilt when the rows or the sorting change: it takes care of the
 * column definitions, the headers and the row model, and keeps no state at all (`manualSorting`; the sorting
 * is navigation, from the address). The identity of each row on screen comes from `rowKey`, not from the table object.
 */
import type { JSX } from '@solidjs/web';
import { constructTable, rowSortingFeature, tableFeatures, type ColumnDef, type RowData, type SortingState } from '@tanstack/table-core';
import { flexRender } from '@tanstack/table-core/flex-render';
import { storeReactivityBindings } from '@tanstack/table-core/store-reactivity-bindings';
import { createMemo, For, onSettled, Show, type Element } from 'solid-js';
import { t } from '@root/i18n';
import { Button } from '../form/button';
import { focusableWhileScrolling } from './scroll-focus';
import Sel from '@root/global-sel';

/**
 * A term of the order: the view contract's `SortTerm` (framework ADR 0125), over the list's enum of fields `F`, which
 * the grid hands back as it got it.
 */
export type GridSort<F extends string = string> = { field: F; descending: boolean };

export type GridColumn<T, F extends string = string> = {
  /** Column identity. */
  id: string;
  header: string;
  cell: (row: T) => Element;
  /** The field the column orders by; none: it does not. */
  sortBy?: F;
  /** The title of the cells' second line (`GridLines`), and the field it orders by. */
  second?: { header: string; sortBy?: F };
  align?: 'left' | 'right' | 'center';
  /** CSS width (`120px`, `2fr`, `minmax(160px, 1fr)`). Default: `1fr`. */
  width?: string;
};

export type DataGridProps<T, F extends string = string> = {
  columns: readonly GridColumn<T, F>[];
  rows: readonly T[];
  sort?: readonly GridSort<F>[];
  onSort?: (sort: GridSort<F>[]) => void;
  onRowClick?: (row: T) => void;
  loading?: boolean;
  error?: string;
  onRetry?: () => void;
  empty?: string;
  /** Footer (pagination, totals). */
  footer?: Element;
  class?: JSX.ClassValue;
  ariaLabel?: string;
  /**
   * Row identity (the record id). With it, a load that brings new objects for the same records
   * updates the rows in place, instead of deleting and redrawing them all.
   */
  rowKey?: (row: T) => string | number;
  /** A row's own class (a group's heading, among the rows it groups). */
  rowClass?: (row: T) => string | undefined;
};

/** Next sort state when clicking a header: ascending → descending → unsorted. */
function nextSort<F extends string>(current: readonly GridSort<F>[], field: F): GridSort<F>[] {
  const term = current.find((t) => t.field === field);
  if (!term) return [{ field, descending: false }];
  if (!term.descending) return [{ field, descending: true }];
  return [];
}

const features = tableFeatures({ coreReactivityFeature: storeReactivityBindings(), rowSortingFeature });

/** Renders a TanStack header or cell template (text or function). */
const render = (template: unknown, context: object) => flexRender(template, context) as Element;

/** The grid. */
const ALIGNS = { left: undefined, right: Sel.gridCellRight, center: Sel.gridCellCenter } as const;

export function DataGrid<T extends RowData, F extends string = string>(props: DataGridProps<T, F>): Element {
  const template = () => props.columns.map((c) => c.width ?? 'minmax(80px, 1fr)').join(' ');
  const byId = createMemo(() => new Map(props.columns.map((column) => [column.id, column])));
  const sortOf = (id: string) => {
    const column = byId().get(id);
    return props.sort?.find((t) => t.field === column?.sortBy || t.field === column?.second?.sortBy);
  };
  // a title: a button when its field orders the list
  const Title = (title: { text: Element; field?: F }) => {
    const term = () => props.sort?.find((each) => each.field === title.field);
    return (
      <Show when={title.field !== undefined && props.onSort} fallback={title.text}>
        <button type="button" class={Sel.gridSort} onClick={() => props.onSort!(nextSort(props.sort ?? [], title.field!))}>
          {title.text}
          <span class={[Sel.gridSortMark, term() && Sel.gridSortOn]} aria-hidden="true">
            {arrowOf(term())}
          </span>
        </button>
      </Show>
    );
  };
  const table = createMemo(() => {
    const columns: ColumnDef<typeof features, T>[] = props.columns.map((column) => ({
      id: column.id,
      header: column.header,
      accessorFn: (row: T) => row as never,
      cell: (info) => column.cell(info.row.original),
      enableSorting: column.sortBy !== undefined,
    }));
    // TanStack's state names columns: each term by the column that orders by its field
    const sorting: SortingState = (props.sort ?? []).flatMap((term) => {
      const column = props.columns.find((each) => each.sortBy === term.field);
      return column ? [{ id: column.id, desc: term.descending }] : [];
    });
    return constructTable({
      features,
      columns,
      // a copy, read item by item: a store reconciled in place keeps the array, and only its items tell a new page
      data: [...props.rows] as T[],
      state: { sorting },
      // the rows arrive sorted and paginated by the server; the sorting is requested from the scope, not kept here
      manualSorting: true,
      onSortingChange: () => undefined,
    });
  });
  const keyOf = (row: { original: RowData }) => (props.rowKey ? props.rowKey(row.original as T) : row.original);
  let scrollEl!: HTMLDivElement;
  onSettled(() => focusableWhileScrolling(scrollEl));
  return (
    <div class={[Sel.grid, props.loading && Sel.gridLoading, props.class]} style={{ '--grid-cols': template() }}>
      <div ref={(el) => (scrollEl = el)} class={Sel.gridScroll} role="table" aria-label={props.ariaLabel} aria-busy={props.loading ? 'true' : 'false'}>
        <For each={table().getHeaderGroups()}>
          {(group) => (
            <div class={[Sel.gridRow, Sel.gridHead]} role="row">
              <For each={group.headers} keyed={(header: { id: string }) => header.id}>
                {(header) => {
                  const column = () => byId().get(header().id);
                  const title = () => <Title text={render(header().column.columnDef.header, header().getContext())} field={column()?.sortBy} />;
                  return (
                    <div
                      class={[Sel.gridCell, ALIGNS[column()?.align ?? 'left']]}
                      role="columnheader"
                      aria-sort={ariaSortOf(sortOf(header().id))}
                    >
                      <Show when={column()?.second} fallback={title()}>
                        {(second) => <GridLines first={title()} second={<Title text={second().header} field={second().sortBy} />} />}
                      </Show>
                    </div>
                  );
                }}
              </For>
            </div>
          )}
        </For>
        <For each={table().getRowModel().rows} keyed={keyOf}>
          {(row) => (
            <div
              class={[Sel.gridRow, props.onRowClick && Sel.gridRowClick, props.rowClass?.(row().original as T)]}
              role="row"
              tabindex={props.onRowClick ? 0 : undefined}
              onClick={() => props.onRowClick?.(row().original as T)}
              onKeyDown={(event: KeyboardEvent) => {
                if (event.key === 'Enter' && props.onRowClick) props.onRowClick(row().original as T);
              }}
            >
              <For each={row().getAllCells()} keyed={(cell: { column: { id: string } }) => cell.column.id}>
                {(cell) => (
                  <div class={[Sel.gridCell, ALIGNS[byId().get(cell().column.id)?.align ?? 'left']]} role="cell">
                    {render(cell().column.columnDef.cell, cell().getContext())}
                  </div>
                )}
              </For>
            </div>
          )}
        </For>
        {/* no rows, or a failure: a row of one cell, as a table holds only rows */}
        <Show when={props.rows.length === 0 && !props.loading && !props.error}>
          <div class={Sel.gridEmpty} role="row">
            <span role="cell">{props.empty ?? t('components.ui.notFound')}</span>
          </div>
        </Show>
        <Show when={props.error}>
          <div class={[Sel.gridEmpty, Sel.gridError]} role="row">
            <span role="cell">
              <span>{props.error}</span>
              <Show when={props.onRetry}>
                <Button size="sm" onClick={() => props.onRetry!()}>
                  {t('components.ui.retry')}
                </Button>
              </Show>
            </span>
          </div>
        </Show>
      </div>
      <Show when={props.loading}>
        <div class={Sel.gridProgress} aria-hidden="true" />
      </Show>
      <Show when={props.footer}>
        <div class={Sel.gridFooter}>{props.footer}</div>
      </Show>
    </div>
  );
}

/** A cell of two lines: what it is about, and under it, softer, what goes with it. */
export function GridLines(props: { first: Element; second: Element }): Element {
  return (
    <span class={Sel.gridLines}>
      <span class={Sel.gridLine}>{props.first}</span>
      <span class={[Sel.gridLine, Sel.gridLineSecond]}>{props.second}</span>
    </span>
  );
}

/** A column's order as WAI-ARIA names it. */
function ariaSortOf(term: { descending?: boolean } | undefined): "ascending" | "descending" | "none" {
  if (!term) return "none"
  return term.descending ? "descending" : "ascending"
}

/** A column's order as its header draws it. */
function arrowOf(term: { descending?: boolean } | undefined): string {
  if (!term) return "↕"
  return term.descending ? "↓" : "↑"
}
