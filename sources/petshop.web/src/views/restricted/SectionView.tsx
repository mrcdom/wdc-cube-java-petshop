// A section whose screen is not ported yet: its name.
import { type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { SectionEmitter, type SectionState } from "@root/generated/contract/presenter/restricted/SectionScope"
import { Icon } from "@root/components/ui"
import { tm } from "@root/i18n"

export function SectionScreen(props: { scope: SectionState }): Element {
  return (
    <section class="section-placeholder" data-section={props.scope.section}>
      <h1 class="row">
        <Icon name={props.scope.section ?? ""} size={22} />
        {tm(props.scope.title)}
      </h1>
    </section>
  )
}

export function SectionView(props: ViewProps): Element {
  const { scope } = bridge.bindView(props, SectionEmitter)
  return <SectionScreen scope={scope} />
}
