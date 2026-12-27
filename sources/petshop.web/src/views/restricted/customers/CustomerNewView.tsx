// The registration of a new customer: the customer form in a dialog over the list.
import { type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import {
  CustomerNewEmitter,
  type CustomerNewState,
} from "@root/generated/contract/presenter/restricted/customers/list/newcustomer/CustomerNewScope"
import { DialogFrame } from "@root/components/ui"
import { t } from "@root/i18n"
import { type Draw, drawView } from "../../draw"

export type CustomerNewEvents = Pick<CustomerNewEmitter, "onClose">

export function CustomerNewScreen(props: { scope: CustomerNewState; send: CustomerNewEvents; draw: Draw }): Element {
  return (
    <DialogFrame title={t("customers.list.new")} size="lg" onClose={() => props.send.onClose()}>
      {props.draw(props.scope.formViewId)}
    </DialogFrame>
  )
}

export function CustomerNewView(props: ViewProps): Element {
  return <CustomerNewScreen {...bridge.bindView(props, CustomerNewEmitter)} draw={drawView} />
}
