// While the connection is down the page is held: everything on it but the connection's notice is inert (no click, no
// focus, no key), whatever the page draws meanwhile too (a dialog a portal mounts on the body), and no key or pointer
// event reaches the page's own listeners (a shortcut on the window). The notice stays alive: it says when the page tries
// again, and lets it try now. The bridge refuses what is sent anyway; this keeps the user from trying.

/** The events a user acts with: stopped before any listener of the page, unless they are the notice's. */
const USER_EVENTS = [
  "keydown",
  "keyup",
  "keypress",
  "beforeinput",
  "input",
  "paste",
  "cut",
  "drop",
  "submit",
  "click",
  "auxclick",
  "dblclick",
  "contextmenu",
  "pointerdown",
  "pointerup",
  "mousedown",
  "mouseup",
  "touchstart",
  "touchend",
] as const

/** Holds the page around {@code keep}; gives back what lets it go. */
export function holdPage(keep: HTMLElement): () => void {
  const held = new Map<HTMLElement, boolean>()
  const hold = (element: Element) => {
    if (element instanceof HTMLElement && element !== keep && !element.contains(keep) && !held.has(element)) {
      held.set(element, element.inert)
      element.inert = true
    }
  }
  // every sibling on the way from the notice up to the body: the rest of the page, the portals on the body
  const path: HTMLElement[] = []
  for (let node: HTMLElement | null = keep; node && node !== document.body; node = node.parentElement) {
    path.push(node)
  }
  const parents = path.map((node) => node.parentElement).filter((parent): parent is HTMLElement => !!parent)
  for (const parent of parents) {
    for (const child of Array.from(parent.children)) hold(child)
  }
  // what is drawn meanwhile is held too
  const observer = new MutationObserver((changes) => {
    for (const change of changes) {
      for (const added of Array.from(change.addedNodes)) {
        if (added instanceof Element) hold(added)
      }
    }
  })
  for (const parent of parents) observer.observe(parent, { childList: true })
  // the focus leaves the page; a key or a pointer outside the notice reaches no listener
  if (document.activeElement instanceof HTMLElement && !keep.contains(document.activeElement)) {
    document.activeElement.blur()
  }
  const stop = (event: Event) => {
    if (!(event.target instanceof Node) || !keep.contains(event.target)) {
      event.preventDefault()
      event.stopImmediatePropagation()
    }
  }
  for (const type of USER_EVENTS) window.addEventListener(type, stop, { capture: true })
  return () => {
    observer.disconnect()
    for (const type of USER_EVENTS) window.removeEventListener(type, stop, { capture: true })
    for (const [element, inert] of held) element.inert = inert
  }
}
