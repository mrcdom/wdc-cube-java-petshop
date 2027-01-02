import { defineConfig, mergeConfig } from "vitest/config"
import viteConfig from "./vite.config.mts"

// The views' tests: each pure view (XxxScreen) over a state and a recording `send` the test writes, drawn into a
// happy-dom document. No bridge, no server. Solid's browser build: under Node, solid-js resolves to its server build,
// which runs no effects.
const CLIENT = ["browser", "development"]

export default mergeConfig(
  viteConfig,
  defineConfig({
    resolve: { conditions: CLIENT },
    ssr: { resolve: { conditions: CLIENT, externalConditions: CLIENT } },
    test: {
      environment: "happy-dom",
      include: ["test/**/*.test.tsx", "test/**/*.test.ts"],
      // the layout's run in a browser (vitest.layout.config.mts)
      exclude: ["test/layout/**", "node_modules/**"],
      server: { deps: { inline: [/solid-js/, /@solidjs/, /@kobalte/] } },
      // the design tokens' stylesheet is read as text by their contrast's test; no other CSS is processed
      css: { include: [/generated\/tokens\.css/] },
    },
  }),
)
