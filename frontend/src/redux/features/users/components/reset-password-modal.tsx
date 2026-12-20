/* Confirm + run "reset password to the default" for a user. Shows the default password after success. */
"use client";

import { useOptionalI18n } from "@/context/i18n-provider";
import { useEffect, useState } from "react";
import { Check, Copy, KeyRound } from "lucide-react";
import { AppButton } from "@/components/custom/app-button";
import {
  DetailItem,
  DetailSection,
} from "@/components/shared/modal/detail-modal";
import { showToast } from "@/components/shared/common/show-toast";
import {
  AppModal,
  AppModalBody,
  AppModalFooter,
  AppModalHeader,
  AppModalIcon,
} from "@/components/custom/app-modal";
import { useAppDispatch } from "@/redux/store";
import { resetUserPasswordService } from "../store/thunks/users-thunks";
import type { AdminUserResponseModel } from "../store/models/response/users-response";

export function ResetPasswordModal({
  user,
  onClose,
}: {
  user: AdminUserResponseModel | null;
  onClose: () => void;
}) {
  const { t } = useOptionalI18n();
  const dispatch = useAppDispatch();
  const [busy, setBusy] = useState(false);
  const [newPassword, setNewPassword] = useState<string | null>(null);
  const [copied, setCopied] = useState(false);

  useEffect(() => {
    setNewPassword(null);
    setCopied(false);
  }, [user?.id]);

  if (!user) return null;

  const reset = async () => {
    setBusy(true);
    try {
      setNewPassword(
        await dispatch(resetUserPasswordService(user.id)).unwrap(),
      );
      showToast.success(
        t("authentication.resetFor", { name: user.displayName }),
      );
    } catch (e) {
      showToast.error((e as string) || t("errors.requestFailed"));
    } finally {
      setBusy(false);
    }
  };

  const copy = async () => {
    if (!newPassword) return;
    try {
      await navigator.clipboard.writeText(newPassword);
      setCopied(true);
      setTimeout(() => setCopied(false), 1500);
    } catch {
      /* clipboard unavailable */
    }
  };

  return (
    <AppModal open onClose={onClose} size="md">
      <AppModalHeader
        title={t("authentication.resetPassword")}
        description={user.email}
        leading={
          newPassword ? (
            <AppModalIcon tone="primary">
              <KeyRound />
            </AppModalIcon>
          ) : (
            <AppModalIcon tone="warning">
              <KeyRound />
            </AppModalIcon>
          )
        }
      />
      <AppModalBody>
        {newPassword ? (
          <div className="space-y-4">
            <p className="text-sm text-muted-foreground">
              {t("authentication.resetDone")}
            </p>
            <DetailSection title={t("authentication.newPassword")}>
              <div className="flex items-center justify-between gap-3 py-3">
                <code className="text-lg font-semibold tracking-wider">
                  {newPassword}
                </code>
                <AppButton
                  type="button"
                  variant="outline"
                  size="sm"
                  onClick={copy}
                  leftIcon={copied ? <Check /> : <Copy />}
                >
                  {copied ? t("common.copied") : t("common.copy")}
                </AppButton>
              </div>
            </DetailSection>
          </div>
        ) : (
          <div className="space-y-4">
            <p className="text-sm">
              {t("authentication.resetHint", { name: user.displayName })}
            </p>
            <DetailSection title={t("common.user")}>
              <DetailItem label={t("common.name")} value={user.displayName} />
              <DetailItem
                label={t("authentication.email")}
                value={user.email}
              />
            </DetailSection>
          </div>
        )}
      </AppModalBody>
      <AppModalFooter>
        <AppButton
          type="button"
          variant="outline"
          onClick={onClose}
          disabled={busy}
        >
          {newPassword ? t("common.done") : t("common.cancel")}
        </AppButton>
        {!newPassword && (
          <AppButton
            type="button"
            onClick={reset}
            loading={busy}
            leftIcon={<KeyRound />}
          >
            Reset password
          </AppButton>
        )}
      </AppModalFooter>
    </AppModal>
  );
}
