// The views of the door (sign-in, password recovery): what each scope is drawn by. The views themselves (views.ts) come the first time one is drawn.
import { onDemand, type Registration } from "../on-demand"
import { SignInId } from "@root/generated/contract/presenter/account/signin/SignInScope.id"
import { ForgotPasswordId } from "@root/generated/contract/presenter/account/forgot/ForgotPasswordScope.id"

const view = onDemand(() => import("./views"))

export const ACCOUNT: Registration[] = [
  { id: SignInId, view: view("SignInView") },
  { id: ForgotPasswordId, view: view("ForgotPasswordView") },
]
