// Starts the server of the run, unless PETSHOP_E2E_URL names one; the tests read the page's address from it.
import { startServer } from "./server"

export default async function globalSetup(): Promise<(() => Promise<void>) | void> {
  if (process.env["PETSHOP_E2E_URL"]) return
  const { base, stop } = await startServer()
  process.env["PETSHOP_E2E_URL"] = `${base}/remote.web/`
  return stop
}
