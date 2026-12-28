// The record's Photos tab: the main photo (or the drawn portrait), the photos sent, sending more, choosing the main one.
import { For, Show, type Element } from "solid-js"
import bridge, { type ViewProps } from "@root/bridge"
import { PetPhotosTabEmitter, type PetPhotosTabState } from "@root/generated/contract/presenter/restricted/petrecord/tabs/PetPhotosTabScope"
import { Badge, Button, Dropzone, Icon } from "@root/components/ui"
import { t, tm } from "@root/i18n"
import Sel from "./pet-record-sel"

export type PetPhotosTabEvents = Pick<PetPhotosTabEmitter, "onUpload" | "onMain" | "onRemove">

/** The largest photo, in bytes. */
export const MAX_PHOTO = 5 * 1024 * 1024

export function PetPhotosTabScreen(props: { scope: PetPhotosTabState; send: PetPhotosTabEvents }): Element {
  const s = props.scope
  const send = props.send
  const photos = () => s.photos ?? []
  const main = () => photos().find((photo) => photo.id === s.mainPhotoId)?.file ?? s.portrait
  return (
    <div class={Sel.photos}>
      <figure class={[Sel.card, Sel.portrait]}>
        <img src={bridge.downloadUrl(main()) ?? ""} alt={t("pets.photos.main")} />
        <figcaption class={Sel.textSecondary}>
          {s.mainPhotoId === undefined || s.mainPhotoId === null ? t("pets.photos.generated") : t("pets.photos.main")}
        </figcaption>
      </figure>
      <div class={[Sel.flexCol, Sel.gap12]}>
        <div class={[Sel.flexItemsCenter, Sel.gap8]}>
          <h2 class={Sel.cardTitle}>{t("pets.photos.sent")}</h2>
          <span class={Sel.textSecondary}>{t("pets.photos.count", { count: String(photos().length) })}</span>
        </div>
        <Show when={s.canUpload}>
          <Dropzone
            text={s.uploading ? t("pets.sending") : t("pets.photos.drop")}
            accept="image/*"
            multiple
            maxBytes={MAX_PHOTO}
            onFiles={(files) => send.onUpload(files)}
            disabled={s.uploading}
          />
        </Show>
        <Show when={s.error}>
          <p class={Sel.formError} role="alert">
            {tm(s.error?.message)}
          </p>
        </Show>
        <div class={Sel.gallery}>
          <For each={photos()} keyed={(photo: { id?: number }) => photo.id}>
            {(photo) => (
              <figure class={[Sel.galleryItem, photo().id === s.mainPhotoId && Sel.galleryMain]}>
                <img src={bridge.downloadUrl(photo().file) ?? ""} alt="" loading="lazy" />
                <Show when={s.canUpload}>
                  <figcaption>
                    <Show when={photo().id !== s.mainPhotoId} fallback={<Badge tone="brand">{t("pets.photos.principal")}</Badge>}>
                      <Button size="sm" variant="ghost" icon="star" onClick={() => send.onMain(photo().id ?? 0)}>
                        {t("pets.photos.principal")}
                      </Button>
                    </Show>
                    <button
                      type="button"
                      class={Sel.iconBtn}
                      aria-label={t("pets.photos.remove")}
                      onClick={() => send.onRemove(photo().id ?? 0)}
                    >
                      <Icon name="trash" size={16} />
                    </button>
                  </figcaption>
                </Show>
              </figure>
            )}
          </For>
        </div>
      </div>
    </div>
  )
}

export function PetPhotosTabView(props: ViewProps): Element {
  return <PetPhotosTabScreen {...bridge.bindView(props, PetPhotosTabEmitter)} />
}
