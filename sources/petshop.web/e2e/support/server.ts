// The server the tests run against: the fat JAR over a work directory and a database of their own, made for the run
// and dropped at its end. The database's server is the tests' (PETSHOP_TEST_PG_URL, a JDBC URL without the database;
// PETSHOP_TEST_PG_USER, PETSHOP_TEST_PG_PASSWORD), the compose one by default.
import { spawn, type ChildProcess } from "node:child_process"
import { cpSync, existsSync, mkdtempSync, realpathSync, mkdirSync, copyFileSync, rmSync, writeFileSync, createWriteStream } from "node:fs"
import { createServer } from "node:net"
import { tmpdir } from "node:os"
import path from "node:path"
import { fileURLToPath } from "node:url"
import pg from "pg"

const here = path.dirname(fileURLToPath(import.meta.url))
const ROOT = path.resolve(here, "../../../..")
const JAR = path.join(ROOT, "sources/petshop.backend/target/petshop.backend-1.0.0.jar")
const FRONTEND = path.join(ROOT, "work/frontend")

function database() {
  const url = process.env["PETSHOP_TEST_PG_URL"] || "jdbc:postgresql://127.0.0.1:5433/"
  const match = /^jdbc:postgresql:\/\/([^:/]+)(?::(\d+))?\//.exec(url)
  if (!match) throw new Error(`Not a PostgreSQL JDBC URL: ${url}`)
  return {
    url: url.endsWith("/") ? url : url + "/",
    host: match[1]!,
    port: Number(match[2] ?? 5432),
    user: process.env["PETSHOP_TEST_PG_USER"] || "postgres",
    password: process.env["PETSHOP_TEST_PG_PASSWORD"] || "petshop",
  }
}

async function admin<T>(run: (client: pg.Client) => Promise<T>): Promise<T> {
  const db = database()
  const client = new pg.Client({ host: db.host, port: db.port, user: db.user, password: db.password, database: "postgres" })
  try {
    await client.connect()
  } catch (unreachable) {
    throw new Error(`The e2e tests need PostgreSQL at ${db.host}:${db.port} (docker compose up -d db, or set PETSHOP_TEST_PG_URL)`, {
      cause: unreachable,
    })
  }
  try {
    return await run(client)
  } finally {
    await client.end()
  }
}

function freePort(): Promise<number> {
  return new Promise((resolve, reject) => {
    const probe = createServer()
    probe.once("error", reject)
    probe.listen(0, "127.0.0.1", () => {
      const { port } = probe.address() as { port: number }
      probe.close(() => resolve(port))
    })
  })
}

async function ready(base: string, server: ChildProcess, log: string): Promise<void> {
  const until = Date.now() + 180_000
  while (Date.now() < until) {
    if (server.exitCode !== null) throw new Error(`The server stopped (exit ${server.exitCode}); its output: ${log}`)
    try {
      if ((await fetch(`${base}/health/ready`)).ok) return
    } catch {
      // not listening yet
    }
    await new Promise((resolve) => setTimeout(resolve, 500))
  }
  throw new Error(`The server did not get ready in time; its output: ${log}`)
}

/** Starts it; gives back its base address and how to stop it (the server, its work directory, its database). */
export async function startServer(): Promise<{ base: string; stop: () => Promise<void> }> {
  const java = process.env["JAVA25_HOME"] || process.env["JAVA_HOME"]
  if (!java || !existsSync(path.join(java, "bin/java"))) throw new Error("Set JAVA25_HOME (or JAVA_HOME) to a Java 25 JDK")
  if (!existsSync(JAR)) throw new Error(`No ${JAR}: build it first (cd sources && mvn install -DskipTests)`)
  if (!existsSync(path.join(FRONTEND, "remote.web/index.html"))) throw new Error("No web client: pnpm build first")

  const name = `petshop_e2e_${Math.random().toString(36).slice(2, 10)}`
  await admin((client) => client.query(`CREATE DATABASE ${name}`))
  const db = database()
  // its real path: the server serves no file through a link (macOS's temporary folder is under one)
  const work = realpathSync(mkdtempSync(path.join(tmpdir(), "petshop-e2e-")))
  mkdirSync(path.join(work, "config"))
  copyFileSync(path.join(ROOT, "work/config/logback.xml"), path.join(work, "config/logback.xml"))
  // a copy: the server follows no link out of its work directory
  cpSync(FRONTEND, path.join(work, "frontend"), { recursive: true })
  const port = await freePort()
  writeFileSync(
    path.join(work, "config/application.toml"),
    `[database]
url = "${db.url}${name}"
username = "${db.user}"
password = "${db.password}"

[server]
port = ${port}
# every test opens its pages from one address: no limit per address
sessionsPerAddress = 0
sessionInitsPerMinute = 0

[security]
auth.requestsPerMinute = 0
`,
  )
  const logFile = path.join(work, "server.out")
  const server = spawn(path.join(java, "bin/java"), ["-jar", JAR, `--workdir=${work}`], { stdio: ["ignore", "pipe", "pipe"] })
  const out = createWriteStream(logFile)
  server.stdout!.pipe(out)
  server.stderr!.pipe(out)
  const base = `http://127.0.0.1:${port}`
  const stop = async () => {
    if (server.exitCode === null) {
      server.kill("SIGTERM")
      await new Promise((resolve) => server.once("exit", resolve))
    }
    await admin((client) => client.query(`DROP DATABASE IF EXISTS ${name} WITH (FORCE)`))
    rmSync(work, { recursive: true, force: true })
  }
  try {
    await ready(base, server, logFile)
  } catch (failed) {
    await stop()
    throw failed
  }
  return { base, stop }
}
