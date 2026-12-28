// Patas & Cia in the browser: the views of the presentation that runs on the server (the remote bridge). Each scope
// class of the presentation is drawn by the view registered under its emitter (views/registry.ts).
import { render } from "@solidjs/web"
import bridge from "@root/bridge"
import { startAppearance } from "@root/appearance"
import { LANGUAGE, LANGUAGE_LOADED, t } from "@root/i18n"
import "@root/components/ui"
import "@root/styles/index.css"
import "@root/views/account/account.css"
import "@root/views/restricted/restricted.css"
import { VIEWS } from "@root/views/registry"

/** Draws the shell, once its language's texts came: everything that reads a text goes here. */
function start(): void {
  document.documentElement.lang = LANGUAGE
  document.title = t("common.brand")
  startAppearance()

  bridge.configure("~ps:", {
    outdatedMessage: t("connection.outdatedPage"),
    takenOverMessage: t("connection.replacedPage"),
    insecureMessage: t("connection.insecurePage"),
    // the reader's language, chosen or the browser's: the host words its messages in it
    locale: () => ({ language: LANGUAGE, timeZone: Intl.DateTimeFormat().resolvedOptions().timeZone || undefined }),
  })

  for (const { emitter, view } of VIEWS) {
    bridge.register(emitter as never, view)
  }

  render(() => bridge.createBrowserView(), document.getElementById("root")!)
}

void LANGUAGE_LOADED.then(start)
