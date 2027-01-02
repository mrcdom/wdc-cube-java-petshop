// The views of the door (sign-in, password recovery): what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../on-demand"
import { SignInEmitter } from "@root/generated/contract/presenter/account/signin/SignInScope"
import { ForgotPasswordEmitter } from "@root/generated/contract/presenter/account/forgot/ForgotPasswordScope"

const view = onDemand(() => import("./views"))

export const ACCOUNT: Registration[] = [
  { emitter: SignInEmitter, view: view("SignInView") },
  { emitter: ForgotPasswordEmitter, view: view("ForgotPasswordView") },
]
