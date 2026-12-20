/* Profile information (left) + password (right). Each card has a clean VIEW mode and an EDIT mode.
 * Shared by the customer profile and the admin profile pages. */
"use client";

import { useEffect, useState, type ReactNode } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { Pencil } from "lucide-react";
import { AppButton } from "@/components/custom";
import { TextField } from "@/components/shared/form-field/text-field";
import { PasswordField } from "@/components/shared/form-field/password-field";
import { DateField } from "@/components/shared/form-field/date-field";
import { showToast } from "@/components/shared/common/show-toast";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { getFieldError } from "@/utils/common/get-field-error";
import { useAuthState } from "@/redux/features/auth/store/state/auth-state";
import {
  Pill,
  SignInPill,
  useSignInRows,
} from "@/components/profile/sign-in-badges";
import { useOptionalI18n } from "@/context/i18n-provider";
import {
  changePasswordService,
  updateProfileService,
} from "@/redux/features/auth/store/thunks/auth-thunks";
import {
  ChangePasswordFormData,
  ProfileFormData,
  changePasswordSchema,
  profileSchema,
} from "@/redux/features/auth/store/models/schema/auth-schema";
import { dateTimeFormat } from "@/utils/date/date-time-format";

function Card({
  title,
  hint,
  action,
  children,
}: {
  title: string;
  hint?: string;
  action?: ReactNode;
  children: ReactNode;
}) {
  return (
    <section className="rounded-3xl bg-card p-5 shadow-sm ring-1 ring-border/60 sm:p-6">
      <div className="flex items-start justify-between gap-3">
        <div>
          <h2 className="text-lg font-bold">{title}</h2>
          {hint && (
            <p className="mt-0.5 text-sm text-muted-foreground">{hint}</p>
          )}
        </div>
        {action}
      </div>
      <div className="mt-4">{children}</div>
    </section>
  );
}

function EditButton({
  onClick,
  label = "Edit",
}: {
  onClick: () => void;
  label?: string;
}) {
  return (
    <AppButton
      type="button"
      variant="outline"
      size="sm"
      className="shrink-0 gap-1.5 rounded-full"
      onClick={onClick}
    >
      <Pencil className="h-3.5 w-3.5" />
      {label}
    </AppButton>
  );
}

function Row({ label, value }: { label: string; value?: ReactNode }) {
  const empty = value === null || value === undefined || value === "";
  return (
    <div className="grid gap-0.5 border-b border-border/60 py-3 text-sm last:border-0 sm:grid-cols-[9rem_1fr] sm:gap-4">
      <dt className="text-muted-foreground">{label}</dt>
      <dd
        className={
          empty ? "text-muted-foreground" : "min-w-0 break-words font-medium"
        }
      >
        {empty ? "Not set" : value}
      </dd>
    </div>
  );
}

const fmtDate = (v?: string | null) =>
  v
    ? new Date(v + "T00:00:00").toLocaleDateString(undefined, {
        day: "numeric",
        month: "long",
        year: "numeric",
      })
    : null;

export function SignInSecuritySummary({
  user,
}: {
  user: NonNullable<ReturnType<typeof useAuthState>["currentUser"]>;
}) {
  const r = useSignInRows(user);
  return (
    <dl data-testid="signin-security">
      <Row label={r.t("signIn.method")} value={<SignInPill user={user} />} />
      <Row
        label={r.t("signIn.emailStatus")}
        value={
          <Pill tone={r.verified ? "ok" : "warn"} testId="email-status">
            {r.verified ? r.t("signIn.verified") : r.t("signIn.unverified")}
          </Pill>
        }
      />
      <Row
        label={r.t("signIn.password")}
        value={
          <Pill tone={r.hasPassword ? "ok" : "warn"} testId="password-status">
            {r.hasPassword
              ? r.t("signIn.passwordSet")
              : r.t("signIn.passwordNone")}
          </Pill>
        }
      />
    </dl>
  );
}

export function ProfileForms() {
  const { currentUser, dispatch } = useAuthState();
  const [editInfo, setEditInfo] = useState(false);
  const [editPassword, setEditPassword] = useState(false);
  const { t } = useOptionalI18n();

  const profileForm = useForm<ProfileFormData>({
    resolver: zodResolver(profileSchema),
    defaultValues: {
      displayName: "",
      description: "",
      jobTitle: "",
      location: "",
      phoneNumber: "",
      website: "",
      birthDate: "",
    },
    mode: "onChange",
  });
  const passwordForm = useForm<ChangePasswordFormData>({
    resolver: zodResolver(changePasswordSchema),
    defaultValues: {
      currentPassword: "",
      newPassword: "",
      confirmPassword: "",
    },
    mode: "onChange",
  });

  const resetInfo = () => {
    if (!currentUser) return;
    profileForm.reset({
      displayName: currentUser.displayName,
      description: currentUser.description ?? "",
      jobTitle: currentUser.jobTitle ?? "",
      location: currentUser.location ?? "",
      phoneNumber: currentUser.phoneNumber ?? "",
      website: currentUser.website ?? "",
      birthDate: currentUser.birthDate ?? "",
    });
  };

  useEffect(() => {
    if (!editInfo) resetInfo();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [currentUser, editInfo]);

  const saveProfile = async (d: ProfileFormData) => {
    try {
      await dispatch(
        updateProfileService({
          displayName: d.displayName,
          description: d.description ?? "",
          jobTitle: d.jobTitle ?? "",
          location: d.location ?? "",
          phoneNumber: d.phoneNumber ?? "",
          website: d.website ?? "",
          birthDate: d.birthDate || undefined,
        }),
      ).unwrap();
      showToast.success(t("profile.update"));
      setEditInfo(false);
    } catch (e) {
      showToast.error((e as string) || t("errors.requestFailed"));
    }
  };

  const changePassword = async (d: ChangePasswordFormData) => {
    try {
      await dispatch(
        changePasswordService({
          currentPassword: d.currentPassword,
          newPassword: d.newPassword,
        }),
      ).unwrap();
      showToast.success(t("authentication.passwordChanged"));
      passwordForm.reset();
      setEditPassword(false);
    } catch (e) {
      showToast.error((e as string) || t("errors.requestFailed"));
    }
  };

  if (!currentUser) return null;
  const descErr = profileForm.formState.errors.description?.message;
  const dirty = profileForm.formState.isDirty;
  const submitOnCtrlEnter = (e: React.KeyboardEvent) => {
    if (e.key === "Enter" && (e.metaKey || e.ctrlKey))
      profileForm.handleSubmit(saveProfile)();
  };

  return (
    <div className="grid items-start gap-6 md:grid-cols-2">
      {/* ───── Information ───── */}
      <Card
        title={t("common.information")}
        hint={editInfo ? t("profile.pressEnter") : undefined}
        action={
          !editInfo ? (
            <EditButton onClick={() => setEditInfo(true)} />
          ) : undefined
        }
      >
        {editInfo ? (
          <form
            onSubmit={profileForm.handleSubmit(saveProfile)}
            className="space-y-4"
            noValidate
          >
            <TextField
              control={profileForm.control}
              name="displayName"
              label={t("common.name")}
              placeholder={t("profile.enterName")}
              required
              error={getFieldError(profileForm.formState.errors.displayName)}
            />
            <div className="space-y-1.5">
              <Label>{t("authentication.email")}</Label>
              <p className="rounded-xl bg-muted/60 px-3 py-2.5 text-sm">
                {currentUser.email}
              </p>
            </div>
            <div className="grid gap-4 sm:grid-cols-2">
              <TextField
                control={profileForm.control}
                name="jobTitle"
                label={t("profile.jobTitle")}
                placeholder={t("profile.enterJobTitle")}
                error={getFieldError(profileForm.formState.errors.jobTitle)}
              />
              <TextField
                control={profileForm.control}
                name="location"
                label={t("profile.location")}
                placeholder={t("profile.enterLocation")}
                error={getFieldError(profileForm.formState.errors.location)}
              />
              <TextField
                control={profileForm.control}
                name="phoneNumber"
                label={t("profile.phone")}
                type="tel"
                placeholder={t("profile.enterPhone")}
                error={getFieldError(profileForm.formState.errors.phoneNumber)}
              />
              <DateField
                control={profileForm.control}
                name="birthDate"
                label={t("profile.birthday")}
                placeholder={t("profile.enterBirthday")}
                max={new Date().toISOString().slice(0, 10)}
                error={getFieldError(profileForm.formState.errors.birthDate)}
              />
            </div>
            <TextField
              control={profileForm.control}
              name="website"
              label={t("profile.website")}
              type="url"
              placeholder={t("profile.enterWebsite")}
              error={getFieldError(profileForm.formState.errors.website)}
            />
            <div className="space-y-1.5">
              <Label htmlFor="description">{t("common.description")}</Label>
              <Textarea
                id="description"
                rows={4}
                maxLength={500}
                placeholder={t("common.enterDescription")}
                className="rounded-xl"
                onKeyDown={submitOnCtrlEnter}
                {...profileForm.register("description")}
              />
              <div className="flex justify-between text-xs text-muted-foreground">
                <span className="text-destructive">
                  {descErr ? t(descErr) : ""}
                </span>
                <span>
                  {(profileForm.watch("description") ?? "").length}/500
                </span>
              </div>
            </div>
            <div className="flex justify-end gap-2">
              <AppButton
                type="button"
                variant="secondary"
                onClick={() => setEditInfo(false)}
                disabled={profileForm.formState.isSubmitting}
              >
                {t("common.cancel")}
              </AppButton>
              <AppButton
                type="submit"
                loading={profileForm.formState.isSubmitting}
                disabled={!dirty}
              >
                {t("common.save")}
              </AppButton>
            </div>
          </form>
        ) : (
          <dl>
            <Row label={t("common.name")} value={currentUser.displayName} />
            <Row label={t("authentication.email")} value={currentUser.email} />
            <Row label={t("profile.jobTitle")} value={currentUser.jobTitle} />
            <Row label={t("profile.location")} value={currentUser.location} />
            <Row label={t("profile.phone")} value={currentUser.phoneNumber} />
            <Row
              label={t("profile.birthday")}
              value={fmtDate(currentUser.birthDate)}
            />
            <Row
              label={t("profile.website")}
              value={
                currentUser.website ? (
                  <a
                    href={currentUser.website}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="text-primary hover:underline"
                  >
                    {currentUser.website}
                  </a>
                ) : null
              }
            />
            <Row
              label={t("common.description")}
              value={
                currentUser.description ? (
                  <span className="whitespace-pre-line">
                    {currentUser.description}
                  </span>
                ) : null
              }
            />
            <Row
              label={t("roles.role")}
              value={currentUser.roleName ?? currentUser.role}
            />
            <Row
              label={t("profile.memberSince")}
              value={
                currentUser.createdAt
                  ? dateTimeFormat(currentUser.createdAt)
                  : null
              }
            />
            <Row
              label={t("profile.lastSignIn")}
              value={
                currentUser.lastLoginAt
                  ? dateTimeFormat(currentUser.lastLoginAt)
                  : null
              }
            />
          </dl>
        )}
      </Card>

      {/* ───── Sign-in & Security ───── */}
      {currentUser && (
        <Card title={t("signIn.title")}>
          <SignInSecuritySummary user={currentUser} />
        </Card>
      )}

      {/* ───── Password ───── */}
      <Card
        title={t("authentication.password")}
        hint={editPassword ? t("profile.pressEnter") : undefined}
        action={
          !editPassword ? (
            <EditButton
              onClick={() => setEditPassword(true)}
              label={t("profile.change")}
            />
          ) : undefined
        }
      >
        {editPassword ? (
          <form
            onSubmit={passwordForm.handleSubmit(changePassword)}
            className="space-y-4"
            noValidate
          >
            <PasswordField
              control={passwordForm.control}
              name="currentPassword"
              label={t("authentication.currentPassword")}
              autoComplete="current-password"
              placeholder={t("authentication.enterCurrent")}
              required
              error={getFieldError(
                passwordForm.formState.errors.currentPassword,
              )}
            />
            <PasswordField
              control={passwordForm.control}
              name="newPassword"
              label={t("authentication.newPassword")}
              placeholder={t("authentication.enterNew")}
              required
              error={getFieldError(passwordForm.formState.errors.newPassword)}
            />
            <PasswordField
              control={passwordForm.control}
              name="confirmPassword"
              label={t("authentication.confirmPassword")}
              placeholder={t("authentication.confirmNew")}
              required
              error={getFieldError(
                passwordForm.formState.errors.confirmPassword,
              )}
            />
            <div className="flex justify-end gap-2">
              <AppButton
                type="button"
                variant="secondary"
                onClick={() => {
                  passwordForm.reset();
                  setEditPassword(false);
                }}
                disabled={passwordForm.formState.isSubmitting}
              >
                {t("common.cancel")}
              </AppButton>
              <AppButton
                type="submit"
                loading={passwordForm.formState.isSubmitting}
                disabled={!passwordForm.formState.isDirty}
              >
                {t("profile.changePassword")}
              </AppButton>
            </div>
          </form>
        ) : (
          <dl>
            <Row
              label={t("authentication.password")}
              value={<span className="tracking-widest">••••••••</span>}
            />
          </dl>
        )}
      </Card>
    </div>
  );
}
