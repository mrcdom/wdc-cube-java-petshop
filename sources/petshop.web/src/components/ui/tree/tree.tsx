/*
 * Copyright (c) WeDoCode. MIT License (see LICENSE).
 *
 * A navigable tree, by the ARIA tree pattern (Kobalte has none): one tab stop (a roving tabindex), the arrows move
 * among the nodes shown (down and up; right opens a branch or enters it, left closes it or goes to the parent), Home
 * and End go to the first and the last, Enter and Space activate. Each node is a `treeitem` with its level, its place
 * among its siblings, whether it is open and whether it is selected; a branch's children are its `group`. What is open
 * and what is selected are the caller's; the node with the focus is the tree's.
 */
import type { JSX } from '@solidjs/web';
import { For, Show, createMemo, createSignal, type Element } from 'solid-js';
import { Icon } from '../icon/icon';
import Sel from '@root/global-sel';
import { ariaFlag } from '../aria';

export type TreeProps<N> = {
  /** The tree's accessible name. */
  label: string;
  /** The roots. */
  nodes: readonly N[];
  /** A node's key, unique in the tree. */
  keyOf: (node: N) => string;
  childrenOf: (node: N) => readonly N[];
  isOpen: (node: N) => boolean;
  onOpenChange: (node: N, open: boolean) => void;
  isSelected: (node: N) => boolean;
  /** A click on the node, Enter or Space. */
  onActivate: (node: N) => void;
  /** The node's row, after its twist: its label and figures. */
  children: (node: N) => JSX.Element;
  class?: JSX.ClassValue;
};

/** `set` with `key` in or out: what a caller keeps of the nodes opened, or closed, by hand. */
export function toggled<K>(set: ReadonlySet<K>, key: K, present: boolean): ReadonlySet<K> {
  const next = new Set(set);
  if (present) next.add(key);
  else next.delete(key);
  return next;
}

/** A node as shown: its place in the walk of the open branches. */
type Shown<N> = { node: N; key: string; parent: string | undefined; branch: boolean; open: boolean };

/** The indent of a level, in px. */
const indentOf = (depth: number) => depth * 14 + 4;

export function Tree<N>(props: TreeProps<N>): Element {
  let root: HTMLUListElement | undefined;
  /** The nodes shown, in the order the arrows walk them. */
  const shown = createMemo(() => {
    const list: Shown<N>[] = [];
    const walk = (nodes: readonly N[], parent: string | undefined) => {
      for (const node of nodes) {
        const key = props.keyOf(node);
        const branch = props.childrenOf(node).length > 0;
        const open = branch && props.isOpen(node);
        list.push({ node, key, parent, branch, open });
        if (open) walk(props.childrenOf(node), key);
      }
    };
    walk(props.nodes, undefined);
    return list;
  });
  const [focused, setFocused] = createSignal<string>();
  /** The node that takes the tab: the one last focused if shown, else the one selected, else the first. */
  const tabStop = () => {
    const list = shown();
    return (
      list.find((each) => each.key === focused())?.key ??
      list.find((each) => props.isSelected(each.node))?.key ??
      list[0]?.key
    );
  };
  const focus = (key: string | undefined) => {
    if (key === undefined) return;
    setFocused(key);
    const item = [...(root?.querySelectorAll<HTMLElement>('[role="treeitem"]') ?? [])].find((each) => each.dataset.key === key);
    item?.focus();
  };
  const onKeyDown = (event: KeyboardEvent) => {
    const item = (event.target as HTMLElement).closest<HTMLElement>('[role="treeitem"]');
    if (!item || !root?.contains(item)) return;
    const list = shown();
    const index = list.findIndex((each) => each.key === item.dataset.key);
    const current = list[index];
    if (!current) return;
    switch (event.key) {
      case 'ArrowDown':
        focus(list[index + 1]?.key);
        break;
      case 'ArrowUp':
        focus(list[index - 1]?.key);
        break;
      case 'ArrowRight':
        if (current.branch && !current.open) props.onOpenChange(current.node, true);
        else if (current.open) focus(list[index + 1]?.key);
        break;
      case 'ArrowLeft':
        if (current.open) props.onOpenChange(current.node, false);
        else focus(current.parent);
        break;
      case 'Home':
        focus(list[0]?.key);
        break;
      case 'End':
        focus(list.at(-1)?.key);
        break;
      case 'Enter':
      case ' ':
        props.onActivate(current.node);
        break;
      default:
        return;
    }
    event.preventDefault();
  };

  const Node = (nodeProps: { node: N; depth: number; position: number; size: number }): Element => {
    const key = () => props.keyOf(nodeProps.node);
    const kids = () => props.childrenOf(nodeProps.node);
    const branch = () => kids().length > 0;
    const open = () => branch() && props.isOpen(nodeProps.node);
    const selected = () => props.isSelected(nodeProps.node);
    return (
      <li
        role="treeitem"
        class={Sel.treeItem}
        data-key={key()}
        tabindex={tabStop() === key() ? 0 : -1}
        aria-level={nodeProps.depth + 1}
        aria-posinset={nodeProps.position}
        aria-setsize={nodeProps.size}
        aria-expanded={branch() ? ariaFlag(open()) : undefined}
        aria-selected={selected() ? 'true' : 'false'}
        onFocus={(event: FocusEvent) => event.target === event.currentTarget && setFocused(key())}
      >
        {/* the pointer's way to pick; the keyboard's is the treeitem's, which holds the focus (WAI-ARIA tree) */}
        <div // NOSONAR typescript:S1082 typescript:S6848
          class={[Sel.treeRow, selected() && Sel.treeRowOn]}
          style={{ 'padding-left': `${indentOf(nodeProps.depth)}px` }}
          onClick={() => {
            focus(key());
            props.onActivate(nodeProps.node);
          }}
        >
          {/* the pointer's way to open; the keyboard's are the arrows */}
          <span
            class={Sel.treeTwist}
            aria-hidden="true"
            style={{ visibility: branch() ? 'visible' : 'hidden' }}
            onClick={(event: MouseEvent) => {
              event.stopPropagation();
              focus(key());
              props.onOpenChange(nodeProps.node, !open());
            }}
          >
            <Icon name={open() ? 'chevron-down' : 'chevron-right'} size={14} />
          </span>
          <span class={Sel.treeLabel}>{props.children(nodeProps.node)}</span>
        </div>
        <Show when={open()}>
          {/* WAI-ARIA's tree: a treeitem's children are its group */}
          <ul role="group">{/* NOSONAR typescript:S6819 */}
            <For each={kids()} keyed={(child: N) => props.keyOf(child)}>
              {(child, index) => <Node node={child()} depth={nodeProps.depth + 1} position={index() + 1} size={kids().length} />}
            </For>
          </ul>
        </Show>
      </li>
    );
  };

  return (
    <ul ref={(el) => (root = el)} class={[Sel.tree, Sel.treeList, props.class]} role="tree" aria-label={props.label} onKeyDown={onKeyDown}>
      <For each={props.nodes} keyed={(node: N) => props.keyOf(node)}>
        {(node, index) => <Node node={node()} depth={0} position={index() + 1} size={props.nodes.length} />}
      </For>
    </ul>
  );
}
