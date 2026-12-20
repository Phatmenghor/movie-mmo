/* Upload an avatar / cover image and save its URL on the profile. */
"use client";

import { useI18n } from "@/context/i18n-provider";
import { useState } from "react";
import { showToast } from "@/components/shared/common/show-toast";
import { useAuthState } from "@/redux/features/auth/store/state/auth-state";
import { updateProfileService } from "@/redux/features/auth/store/thunks/auth-thunks";
import { getErrorMessage } from "@/lib/errors";
import { upload } from "@/lib/media-client";

export type ProfileImageKind = "avatarUrl" | "coverUrl";

export function useProfileImages() {
  const { t } = useI18n();
  const { dispatch } = useAuthState();
  const [busy, setBusy] = useState<ProfileImageKind | null>(null);
  const [progress, setProgress] = useState<number>(0);

  const change = async (kind: ProfileImageKind, file?: File | null) => {
    if (!file) return;
    setBusy(kind);
    setProgress(1);
    try {
      const url = await upload(
        file,
        "general",
        (pct) => setProgress(Math.min(95, pct)),
        kind === "avatarUrl" ? "SMALL" : "BOTH",
      );
      await dispatch(updateProfileService({ [kind]: url })).unwrap();
      setProgress(100);
      showToast.success(
        t(
          kind === "avatarUrl"
            ? "profile.photoUpdated"
            : "profile.coverUpdated",
        ),
      );
    } catch (e) {
      showToast.error(getErrorMessage(e, t("errors.requestFailed")));
    } finally {
      setBusy(null);
      setProgress(0);
    }
  };

  const remove = async (kind: ProfileImageKind) => {
    setBusy(kind);
    try {
      await dispatch(updateProfileService({ [kind]: "" })).unwrap();
      showToast.success(t("notifications.deleted"));
    } catch (error) {
      showToast.error(
        error instanceof Error ? error.message : t("errors.requestFailed"),
      );
    } finally {
      setBusy(null);
    }
  };

  return { busy, progress, change, remove };
}
