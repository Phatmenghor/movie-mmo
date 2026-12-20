/* English-only login page. */
"use client";

import { useI18n } from "@/context/i18n-provider";
import { Suspense, useState } from "react";
import { useSearchParams } from "next/navigation";
import { useRouter } from "@/hooks/use-router";
import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import {
  AppButton,
  AuthCard,
  PasswordField,
  TextField,
} from "@/components/custom";
import { canAccessAdmin } from "@/lib/access";
import { ROUTES } from "@/constants";
import { showToast } from "@/components/shared/common/show-toast";
import { useAuthState } from "@/redux/features/auth/store/state/auth-state";
import type { UserResponseModel } from "@/redux/features/auth/store/models/response/auth-response";
import { loginService } from "@/redux/features/auth/store/thunks/auth-thunks";
import {
  LoginFormData,
  loginSchema,
} from "@/redux/features/auth/store/models/schema/auth-schema";

function LoginForm() {
  const { t } = useI18n();
  const [showPassword, setShowPassword] = useState(false);
  const router = useRouter();
  const searchParams = useSearchParams();
  const { isLoading, dispatch } = useAuthState();

  const {
    control,
    handleSubmit,
    formState: { errors },
  } = useForm<LoginFormData>({
    resolver: zodResolver(loginSchema),
    defaultValues: { email: "", password: "" },
  });

  /** Shared by email sign-in and "Continue with Google". */
  function finishLogin(user: UserResponseModel) {
    showToast.success(
      t("authentication.welcomeUser", { name: user.displayName }),
    );
    const next = searchParams.get("next");
    const safe =
      next &&
      /^\/admin(?:[/?]|$)/.test(next) &&
      !next.includes("\\") &&
      !next.startsWith("/admin/login")
        ? next
        : null;
    // one sign-in for everyone: staff are pushed to the admin console, customers to the public site
    if (canAccessAdmin(user))
      router.replace(
        safe?.startsWith("/admin") ? safe : ROUTES.DASHBOARD.INDEX,
      );
    else
      router.replace(
        safe && !safe.startsWith("/admin") ? safe : ROUTES.PUBLIC.HOME,
      );
  }

  async function onSubmit(values: LoginFormData) {
    try {
      const result = await dispatch(loginService(values)).unwrap();
      finishLogin(result.user);
    } catch (error) {
      showToast.error((error as string) || t("errors.requestFailed"));
    }
  }

  return (
    <AuthCard
      title={t("authentication.welcome")}
      description={t("authentication.description")}
    >
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        <TextField
          name="email"
          label={t("authentication.email")}
          type="email"
          placeholder={t("authentication.enterEmail")}
          autoComplete="email"
          control={control}
          error={errors.email}
          required
        />
        <PasswordField
          name="password"
          label={t("authentication.password")}
          placeholder={t("authentication.enterPassword")}
          control={control}
          error={errors.password}
          autoComplete="current-password"
          showPassword={showPassword}
          onTogglePassword={() => setShowPassword((v) => !v)}
          required
        />
        <AppButton type="submit" className="w-full" loading={isLoading}>
          {t("authentication.signIn")}
        </AppButton>
      </form>
    </AuthCard>
  );
}

export default function LoginPage() {
  return (
    <Suspense>
      <LoginForm />
    </Suspense>
  );
}
