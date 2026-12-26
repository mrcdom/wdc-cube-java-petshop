// Patas & Cia in the browser: the views of the presentation that runs on the server (the remote bridge). Each scope
// class of the presentation is drawn by the view registered under its emitter.
import { render } from "@solidjs/web"
import bridge, { BrowserEmitter } from "@root/bridge"
import { LANGUAGE, t } from "@root/i18n"
import { RootEmitter } from "@root/generated/contract/presenter/RootScope"
import { SignInEmitter } from "@root/generated/contract/presenter/account/signin/SignInScope"
import { ForgotPasswordEmitter } from "@root/generated/contract/presenter/account/forgot/ForgotPasswordScope"
import { NavItemEmitter, RestrictedEmitter } from "@root/generated/contract/presenter/restricted/RestrictedScope"
import { SectionEmitter } from "@root/generated/contract/presenter/restricted/SectionScope"
import { TourEmitter } from "@root/generated/contract/presenter/restricted/tour/TourScope"
import { AlertEmitter } from "@root/generated/contract/br/com/wdc/framework/cube/AlertScope"
import { ConfirmEmitter } from "@root/generated/contract/br/com/wdc/framework/cube/ConfirmScope"
import "@root/components/ui"
import "@root/styles/index.css"
import "@root/views/account/account.css"
import "@root/views/restricted/restricted.css"
import { BrowserView } from "@root/views/browser/BrowserView"
import { RootView } from "@root/views/root/RootView"
import { AlertView, ConfirmView } from "@root/views/dialog/DialogViews"
import { SignInView } from "@root/views/account/SignInView"
import { ForgotPasswordView } from "@root/views/account/ForgotPasswordView"
import { NavItemView, RestrictedView } from "@root/views/restricted/RestrictedView"
import { SectionView } from "@root/views/restricted/SectionView"
import { TourView } from "@root/views/tour/TourView"

document.documentElement.lang = LANGUAGE
document.title = t("common.brand")

bridge.configure("~ps:", {
  outdatedMessage: t("connection.outdatedPage"),
  takenOverMessage: t("connection.replacedPage"),
  insecureMessage: t("connection.insecurePage"),
})

bridge.register(BrowserEmitter, BrowserView)
bridge.register(RootEmitter, RootView)
bridge.register(SignInEmitter, SignInView)
bridge.register(ForgotPasswordEmitter, ForgotPasswordView)
bridge.register(RestrictedEmitter, RestrictedView)
bridge.register(NavItemEmitter, NavItemView)
bridge.register(SectionEmitter, SectionView)
bridge.register(TourEmitter, TourView)
bridge.register(ConfirmEmitter, ConfirmView)
bridge.register(AlertEmitter, AlertView)

render(() => bridge.createBrowserView(), document.getElementById("root")!)
