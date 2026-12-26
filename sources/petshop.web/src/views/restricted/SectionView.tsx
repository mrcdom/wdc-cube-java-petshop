// A section whose screen is not ported yet: its name and the unit.
import { type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { SectionEmitter } from "@root/generated/contract/presenter/restricted/SectionScope"
import { Icon } from "@root/components/ui"
import { tm } from "@root/i18n"

export function SectionView(props: ViewProps): Element {
  const { scope } = bridge.bindView(props, SectionEmitter)
  return (
    <section class="section-placeholder" data-section={scope.section}>
      <h1 class="row">
        <Icon name={scope.section ?? ""} size={22} />
        {tm(scope.title)}
      </h1>
    </section>
  )
}
