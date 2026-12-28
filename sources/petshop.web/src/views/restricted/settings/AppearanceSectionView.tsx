// The reader's appearance: the theme, the density, the font and the language; applied when asked, kept in the browser.
import { type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { AppearanceSectionEmitter, type AppearanceSectionState } from "@root/generated/contract/presenter/restricted/settings/AppearanceSectionScope"
import { Button, Card, Select } from "@root/components/ui"
import { type MessageKey, segmentOf, t } from "@root/i18n"
import { SectionFrame } from "./SectionFrame"
import Sel from "./settings-sel"
import { Theme } from "@root/generated/contract/Theme"
import { Density } from "@root/generated/contract/Density"
import { FontFamily } from "@root/generated/contract/FontFamily"
import { Language } from "@root/generated/messages"

export type AppearanceSectionEvents = Pick<
  AppearanceSectionEmitter,
  "onRetry" | "onTheme" | "onDensity" | "onFontSize" | "onFontFamily" | "onLanguage" | "onApply" | "onReset"
>

export const THEMES = Object.values(Theme)
export const DENSITIES = Object.values(Density)
export const FONT_SIZES = [0, 12, 13, 14, 15, 16]
export const FONT_FAMILIES = Object.values(FontFamily)

/** Each language by its own name: whoever looks for theirs reads it. */
export const LANGUAGE_NAMES: Record<Language, string> = {
  [Language.PT_BR]: "Português (Brasil)",
  [Language.EN_US]: "English (US)",
  [Language.IT_IT]: "Italiano",
}

const FAMILY_NAMES: Partial<Record<FontFamily, string>> = {
  [FontFamily.ARIAL]: "Arial",
  [FontFamily.VERDANA]: "Verdana",
  [FontFamily.GEORGIA]: "Georgia",
  [FontFamily.TREBUCHET]: "Trebuchet",
}

export function AppearanceSectionScreen(props: { scope: AppearanceSectionState; send: AppearanceSectionEvents }): Element {
  const s = props.scope
  const send = props.send
  return (
    <SectionFrame scope={s} onRetry={() => send.onRetry()}>
      <Card>
        <div class={Sel.formGrid}>
          <Select
            class={Sel.formSpan6}
            label={t("settings.appearance.theme")}
            options={THEMES.map((id) => ({ value: id, label: t(`appearance.theme.${segmentOf(id)}` as MessageKey) }))}
            value={s.theme ?? Theme.LIGHT}
            onChange={(value) => send.onTheme(value)}
          />
          <Select
            class={Sel.formSpan6}
            label={t("settings.appearance.density")}
            options={DENSITIES.map((id) => ({ value: id, label: t(`appearance.density.${segmentOf(id)}` as MessageKey) }))}
            value={s.density ?? Density.COMFORTABLE}
            onChange={(value) => send.onDensity(value)}
          />
          <Select
            class={Sel.formSpan6}
            label={t("settings.appearance.fontSize")}
            options={FONT_SIZES.map((size) => ({
              value: String(size),
              label: size === 0 ? t("appearance.themeFont") : t("appearance.px", { size: String(size) }),
            }))}
            value={String(s.fontSize ?? 0)}
            onChange={(value) => send.onFontSize(Number(value))}
          />
          <Select
            class={Sel.formSpan6}
            label={t("settings.appearance.font")}
            options={FONT_FAMILIES.map((id) => ({ value: id, label: id === FontFamily.THEME ? t("appearance.themeFamily") : FAMILY_NAMES[id]! }))}
            value={s.fontFamily ?? FontFamily.THEME}
            onChange={(value) => send.onFontFamily(value)}
          />
          <Select
            class={Sel.formSpan6}
            label={t("settings.appearance.locale")}
            options={Object.entries(LANGUAGE_NAMES).map(([value, label]) => ({ value, label }))}
            value={s.language}
            onChange={(value) => send.onLanguage(value)}
          />
        </div>
        <p class={Sel.textSecondary}>{t("settings.appearance.hint")}</p>
        <div class={Sel.formActions}>
          <Button onClick={() => send.onReset()}>{t("settings.appearance.reset")}</Button>
          <Button variant="primary" onClick={() => send.onApply()}>
            {t("settings.appearance.apply")}
          </Button>
        </div>
      </Card>
    </SectionFrame>
  )
}

export function AppearanceSectionView(props: ViewProps) {
  return <AppearanceSectionScreen {...bridge.bindView(props, AppearanceSectionEmitter)} />
}
