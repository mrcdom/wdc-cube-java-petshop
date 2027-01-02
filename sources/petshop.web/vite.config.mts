import path from "node:path"
import solid from "@solidjs/vite-plugin"
import { defineConfig } from "vite"

const here = import.meta.dirname
// The bridges come from their sources, in the read-only clone of the framework (.claude/vendor). Their own
// dependencies (the protocol's @noble/*) resolve from their folders; Solid from this one, one copy in the bundle.
const bridges = path.resolve(
  here,
  "../../.claude/vendor/wdc-cube-java/fontes/br.com.wdc.framework/br.com.wdc.framework.cube.remote",
)

export default defineConfig({
  plugins: [solid()],
  base: "./",
  resolve: {
    alias: [
      { find: /^@root\/(.*)$/, replacement: path.resolve(here, "src") + "/$1" },
      { find: /^wdc-cube-java-remote-bridge$/, replacement: `${bridges}/remote.bridge.typescript/src/index.ts` },
      { find: /^wdc-cube-java-remote-bridge-solid$/, replacement: `${bridges}/remote.bridge.solid/src/index.ts` },
    ],
    dedupe: ["solid-js", "@solidjs/web"],
  },
  server: {
    host: "127.0.0.1",
    port: 5183,
    strictPort: true,
    // the presentation is the pet shop's server: the session's start, the WebSocket and the API through Vite
    proxy: {
      "/api": { target: process.env.PETSHOP_SERVER ?? "http://127.0.0.1:8080" },
      "/dispatcher": { target: process.env.PETSHOP_SERVER ?? "http://127.0.0.1:8080", ws: true },
    },
  },
  build: {
    outDir: path.resolve(here, "../../work/deployment/remote.web"),
    emptyOutDir: true,
    sourcemap: true,
    chunkSizeWarningLimit: 1024,
    rolldownOptions: {
      output: {
        // a module's views (ADR 0010) under the module's name: assets/customers-<hash>.js
        chunkFileNames: (chunk) => {
          const module = /\/([^/]+)\/views\.ts$/.exec(chunk.facadeModuleId ?? "")
          return `assets/${module ? module[1] : "[name]"}-[hash].js`
        },
        codeSplitting: {
          groups: [
            { name: "bridge", test: /\/remote\.bridge\.|\/@noble\//, priority: 1 },
            // the scopes' emitters, which the registries name: one script, not one for each that a module shares
            { name: "contract", test: /\/src\/generated\/contract\// },
          ],
        },
      },
    },
  },
})
