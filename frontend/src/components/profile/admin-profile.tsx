/* Admin navbar profile: a plain, normal menu (who you are + log out). */
"use client";

import { AppButton } from "@/components/custom/app-button";
import { useI18n } from "@/context/i18n-provider";
import { useState } from "react";
import { useRouter } from "@/hooks/use-router";
import { LogOut, UserRound } from "lucide-react";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { ROUTES } from "@/constants/app-routes/routes";
import { useAuthState } from "@/redux/features/auth/store/state/auth-state";
import { logoutService } from "@/redux/features/auth/store/thunks/auth-thunks";
import { LogoutConfirm, ProfileAvatar } from "./profile-parts";

export function AdminProfile() {
  const { t } = useI18n();
  const router = useRouter();
  const { currentUser, dispatch } = useAuthState();
  const [confirm, setConfirm] = useState(false);
  const name = currentUser?.displayName || t("roles.builtin.ADMIN");

  const logout = async () => {
    setConfirm(false);
    await dispatch(logoutService());
    router.replace(ROUTES.AUTH.LOGIN);
  };

  return (
    <>
      <DropdownMenu>
        <DropdownMenuTrigger asChild>
          <AppButton
            variant="plain"
            type="button"
            aria-label={t("profile.title")}
            className="rounded-full p-0.5 hover:bg-muted"
          >
            <ProfileAvatar name={name} src={currentUser?.avatarUrl} />
          </AppButton>
        </DropdownMenuTrigger>
        <DropdownMenuContent
          align="end"
          sideOffset={8}
          className="w-60 rounded-2xl p-1.5"
        >
          <div className="px-2.5 py-2">
            <p className="truncate text-sm font-semibold">{name}</p>
            <p className="truncate text-xs text-muted-foreground">
              {currentUser?.email}
            </p>
          </div>
          <DropdownMenuSeparator />
          <DropdownMenuItem
            onSelect={() => router.push(ROUTES.DASHBOARD.PROFILE)}
            className="gap-2 rounded-xl"
          >
            <UserRound className="h-4 w-4" />
            {t("profile.title")}
          </DropdownMenuItem>
          <DropdownMenuItem
            onSelect={() => setConfirm(true)}
            className="gap-2 rounded-xl text-destructive focus:bg-destructive/10 focus:text-destructive"
          >
            <LogOut className="h-4 w-4" />
            {t("authentication.logOut")}
          </DropdownMenuItem>
        </DropdownMenuContent>
      </DropdownMenu>
      <LogoutConfirm
        open={confirm}
        onOpenChange={setConfirm}
        onConfirm={logout}
        description={t("authentication.confirmLogout")}
        confirmLabel={t("authentication.logOut")}
      />
    </>
  );
}
