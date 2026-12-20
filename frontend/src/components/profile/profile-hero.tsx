/* ProfileHero: cover photo + overlapping avatar + name, with photo upload. Shared by the customer profile
 * (account layout) and the admin profile page. */
"use client";

import { AppInput } from "@/components/custom/app-input";
import { AppButton } from "@/components/custom/app-button";
import { useOptionalI18n } from "@/context/i18n-provider";
import { useRef, useState } from "react";
import { Camera, Loader2, Trash2 } from "lucide-react";
import { AppImage } from "@/components/custom/app-image";
import { AppProgress } from "@/components/custom/app-progress";
import { ProfileAvatar } from "@/components/profile/profile-parts";
import { DeleteConfirmationModal } from "@/components/shared/modal/delete-confirmation-modal";
import {
  useProfileImages,
  type ProfileImageKind,
} from "@/components/profile/use-profile-images";
import { useAuthState } from "@/redux/features/auth/store/state/auth-state";
import { cn } from "@/lib/utils";

/** Deterministic gradient from the name, shown until a cover photo is uploaded. */
function coverFallback(seed: string) {
  let h = 0;
  for (const c of seed) h = (h * 31 + c.charCodeAt(0)) % 360;
  return {
    background: `linear-gradient(120deg, hsl(${h} 80% 55%), hsl(${(h + 60) % 360} 80% 50%) 55%, hsl(${(h + 130) % 360} 75% 45%))`,
  };
}

export function ProfileHero({
  rounded = "bottom",
  className,
}: {
  rounded?: "bottom" | "all";
  className?: string;
}) {
  const { t } = useOptionalI18n();
  const { currentUser } = useAuthState();
  const { busy, progress, change, remove } = useProfileImages();
  const [removing, setRemoving] = useState<ProfileImageKind>();
  const coverInput = useRef<HTMLInputElement>(null);
  const avatarInput = useRef<HTMLInputElement>(null);
  if (!currentUser) return null;

  const name = currentUser.displayName;
  const handle = currentUser.email ? `@${currentUser.email.split("@")[0]}` : "";

  return (
    <div className={className}>
      {removing && (
        <DeleteConfirmationModal
          isOpen
          onClose={() => setRemoving(undefined)}
          title={t(
            removing === "avatarUrl"
              ? "profile.removePhoto"
              : "profile.removeCover",
          )}
          description={t("dialogs.deleteRecord")}
          isSubmitting={busy === removing}
          onDelete={async () => {
            await remove(removing);
            setRemoving(undefined);
          }}
        />
      )}
      {/* cover photo */}
      <div
        className={cn(
          "relative h-40 w-full overflow-hidden bg-muted sm:h-72",
          rounded === "all" ? "rounded-3xl" : "sm:rounded-b-3xl",
        )}
        style={
          currentUser.coverUrl
            ? undefined
            : coverFallback(name || t("users.entity"))
        }
      >
        <AppImage
          src={currentUser.coverUrl}
          alt={t("profile.cover")}
          responsive
          sizes="(min-width: 1024px) 1024px, 100vw"
          className={cn("h-full w-full", !currentUser.coverUrl && "hidden")}
        />
        <AppButton
          variant="plain"
          type="button"
          aria-label={
            currentUser.coverUrl
              ? t("profile.editCover")
              : t("profile.addCover")
          }
          onClick={() => coverInput.current?.click()}
          disabled={busy === "coverUrl"}
          className="absolute bottom-3 right-3 z-10 flex items-center gap-2 rounded-xl bg-background px-3 py-2 text-sm font-semibold shadow-lg ring-1 ring-border hover:bg-muted"
        >
          {busy === "coverUrl" ? (
            <Loader2 className="h-4 w-4 animate-spin" />
          ) : (
            <Camera className="h-4 w-4" />
          )}
          <span className="hidden sm:inline">
            {busy === "coverUrl"
              ? `${progress}%`
              : currentUser.coverUrl
                ? t("profile.editCover")
                : t("profile.addCover")}
          </span>
        </AppButton>
        {currentUser.coverUrl && (
          <AppButton
            type="button"
            size="icon"
            variant="outline"
            aria-label={t("profile.removeCover")}
            onClick={() => setRemoving("coverUrl")}
            disabled={Boolean(busy)}
            className="absolute bottom-3 left-3 z-10 bg-background"
          >
            <Trash2 aria-hidden="true" />
          </AppButton>
        )}
        <AppInput
          ref={coverInput}
          type="file"
          accept="image/*"
          hidden
          onChange={(e) => {
            change("coverUrl", e.target.files?.[0]);
            e.target.value = "";
          }}
        />
      </div>

      {/* avatar + name */}
      <header className="-mt-12 flex flex-col items-center gap-3 px-4 text-center sm:-mt-16 sm:flex-row sm:items-end sm:gap-5 sm:text-left">
        <div className="relative shrink-0">
          <ProfileAvatar
            name={name}
            src={currentUser.avatarUrl}
            size="medium"
            className="h-28 w-28 ring-4 ring-background sm:h-40 sm:w-40 [&_span]:text-4xl sm:[&_span]:text-6xl"
          />
          <AppButton
            variant="plain"
            type="button"
            aria-label={t("profile.editPhoto")}
            onClick={() => avatarInput.current?.click()}
            disabled={busy === "avatarUrl"}
            className="absolute bottom-1 right-1 flex w-10 items-center justify-center rounded-full bg-muted shadow-md ring-2 ring-background hover:bg-accent"
          >
            {busy === "avatarUrl" ? (
              <Loader2 className="h-4 w-4 animate-spin" />
            ) : (
              <Camera className="h-4 w-4" />
            )}
          </AppButton>
          {currentUser.avatarUrl && (
            <AppButton
              type="button"
              size="icon"
              variant="outline"
              aria-label={t("profile.removePhoto")}
              onClick={() => setRemoving("avatarUrl")}
              disabled={Boolean(busy)}
              className="absolute bottom-1 left-1 rounded-full bg-background"
            >
              <Trash2 aria-hidden="true" />
            </AppButton>
          )}
          <AppInput
            ref={avatarInput}
            type="file"
            accept="image/*"
            hidden
            onChange={(e) => {
              change("avatarUrl", e.target.files?.[0]);
              e.target.value = "";
            }}
          />
        </div>
        <div className="min-w-0 pb-2">
          <h1 className="truncate text-3xl font-bold tracking-tight">{name}</h1>
          <p className="truncate text-sm text-muted-foreground">
            {handle}
            {currentUser.roleName && ` · ${currentUser.roleName}`}
          </p>
        </div>
      </header>
      {busy && progress > 0 && (
        <div className="mt-3 px-4 sm:px-0">
          <AppProgress value={progress} />
        </div>
      )}
    </div>
  );
}
