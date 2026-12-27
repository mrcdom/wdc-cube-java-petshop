// Patas & Cia in the browser: the views of the presentation that runs on the server (the remote bridge). Each scope
// class of the presentation is drawn by the view registered under its emitter (views/registry.ts).
import { render } from "@solidjs/web"
import bridge from "@root/bridge"
import { LANGUAGE, t } from "@root/i18n"
import "@root/components/ui"
import "@root/styles/index.css"
import "@root/views/account/account.css"
import "@root/views/restricted/restricted.css"
import { VIEWS } from "@root/views/registry"

document.documentElement.lang = LANGUAGE
document.title = t("common.brand")

bridge.configure("~ps:", {
  outdatedMessage: t("connection.outdatedPage"),
  takenOverMessage: t("connection.replacedPage"),
  insecureMessage: t("connection.insecurePage"),
})

for (const { emitter, view } of VIEWS) {
  bridge.register(emitter as never, view)
}

render(() => bridge.createBrowserView(), document.getElementById("root")!)
