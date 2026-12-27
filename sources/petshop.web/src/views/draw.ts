// How a view draws a child view (a vsid its scope names): in the page, the bridge's createView; in a view's test, a
// stand-in that marks where the child goes.
import type { Element } from "solid-js"
import bridge from "@root/bridge"

export type Draw = (vsid: string | null | undefined, props?: Record<string, unknown>) => Element

export const drawView: Draw = (vsid, props) => bridge.createView(vsid, props) as Element
