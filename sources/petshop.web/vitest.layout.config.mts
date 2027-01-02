import { playwright } from "@vitest/browser-playwright"
import { defineConfig, mergeConfig } from "vitest/config"
import viteConfig from "./vite.config.mts"

// without the development server's proxy: a view asks for a session as its module loads, and no test reaches a server
const { server: _, ...views } = viteConfig

// The views' layout (ADR 0011): the same pure views over literal states, drawn with their real styles in Chromium, for
// what only a browser computes. No server, no database. One instance per language: a page's language is its browser's.
// The views' other tests run in happy-dom (vitest.config.mts).
export default mergeConfig(
  views,
  defineConfig({
    test: {
      include: ["test/layout/**/*.test.tsx"],
      browser: {
        enabled: true,
        headless: true,
        screenshotFailures: false,
        viewport: { width: 1440, height: 900 },
        instances: ["en-US", "pt-BR", "it-IT"].map((locale) => ({
          browser: "chromium" as const,
          name: locale,
          provider: playwright({ contextOptions: { locale } }),
        })),
      },
    },
  }),
)
