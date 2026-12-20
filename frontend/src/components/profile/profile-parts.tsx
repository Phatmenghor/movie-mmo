/* Building blocks shared by AdminProfile and PublicProfile (Facebook-style account menu). */
"use client";

import { AppButton } from "@/components/custom/app-button";
import { useOptionalI18n } from "@/context/i18n-provider";
import type { ReactNode } from "react";
import { ChevronRight, LogOut, Monitor, Moon, Sun } from "lucide-react";
import { Avatar, AvatarFallback, AvatarImage } from "@/components/ui/avatar";
import { ConfirmModal } from "@/components/shared/modal/confirm-modal";
import { DropdownMenuItem } from "@/components/ui/dropdown-menu";
import { useTheme, type ThemeMode } from "@/context/theme-provider";
import { getInitials } from "@/lib/access";
import { resolveImageUrl, type ImageSize } from "@/lib/files";
import { cn } from "@/lib/utils";

export function ProfileAvatar({
  name,
  src,
  className,
  size = "thumb",
}: {
  name?: string | null;
  src?: string | null;
  className?: string;
  size?: ImageSize;
}) {
  return (
    <Avatar className={cn("h-9 w-9 ring-2 ring-primary/20", className)}>
      {src ? (
        <AvatarImage src={resolveImageUrl(src, size)} alt={name ?? ""} />
      ) : null}
      <AvatarFallback className="bg-primary/10 text-sm font-bold text-primary">
        {getInitials(name)}
      </AvatarFallback>
    </Avatar>
  );
}

/** Top card: avatar + name + role, with a "see your profile" action (like Facebook). */
export function ProfileCard({
  name,
  email,
  src,
  roleName,
  actionLabel,
  onAction,
}: {
  name: string;
  email?: string;
  src?: string | null;
  roleName?: string | null;
  actionLabel: string;
  onAction: () => void;
}) {
  return (
    <div className="rounded-2xl bg-card p-2 shadow-md ring-1 ring-border/60">
      <DropdownMenuItem onSelect={onAction} className="gap-3 rounded-xl p-2">
        <ProfileAvatar name={name} src={src} className="h-12 w-12 ring-0" />
        <div className="min-w-0">
          <p className="truncate text-[15px] font-semibold text-foreground">
            {name}
          </p>
          {roleName && (
            <p className="text-xs font-medium text-primary">{roleName}</p>
          )}
          {email && (
            <p className="truncate text-xs text-muted-foreground">{email}</p>
          )}
        </div>
      </DropdownMenuItem>
      <div className="mx-2 my-1 h-px bg-border" />
      <DropdownMenuItem
        onSelect={onAction}
        className="justify-center rounded-xl py-2 text-sm font-semibold text-primary focus:text-primary"
      >
        {actionLabel}
      </DropdownMenuItem>
    </div>
  );
}

/** Round grey icon + label + chevron row. */
export function MenuRow({
  icon,
  label,
  onSelect,
  chevron = true,
  danger = false,
}: {
  icon: ReactNode;
  label: string;
  onSelect: () => void;
  chevron?: boolean;
  danger?: boolean;
}) {
  return (
    <DropdownMenuItem
      onSelect={onSelect}
      className={cn(
        "gap-3 rounded-xl px-2 py-2",
        danger &&
          "text-destructive focus:bg-destructive/10 focus:text-destructive",
      )}
    >
      <span
        className={cn(
          "flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-muted text-foreground",
          danger && "text-destructive",
        )}
      >
        {icon}
      </span>
      <span className="flex-1 text-[15px] font-medium">{label}</span>
      {chevron && <ChevronRight className="h-4 w-4 text-muted-foreground" />}
    </DropdownMenuItem>
  );
}

const THEMES: { value: ThemeMode; icon: typeof Sun; label: string }[] = [
  { value: "light", icon: Sun, label: "Light" },
  { value: "dark", icon: Moon, label: "Dark" },
  { value: "system", icon: Monitor, label: "Auto" },
];

/** Inline iOS-style segmented control for the display theme. */
export function ThemeSegment() {
  const { theme, setTheme } = useTheme();
  return (
    <div
      className="mx-1 my-1 flex rounded-xl bg-muted p-1"
      onKeyDown={(e) => e.stopPropagation()}
    >
      {THEMES.map(({ value, icon: Icon, label }) => (
        <AppButton
          variant="plain"
          key={value}
          type="button"
          onClick={(e) => {
            e.stopPropagation();
            setTheme(value);
          }}
          className={cn(
            "flex flex-1 items-center justify-center gap-1.5 rounded-lg py-1.5 text-xs font-semibold transition",
            theme === value
              ? "bg-card text-foreground shadow-sm"
              : "text-muted-foreground hover:text-foreground",
          )}
        >
          <Icon className="h-3.5 w-3.5" />
          {label}
        </AppButton>
      ))}
    </div>
  );
}

export function LogoutConfirm({
  open,
  onOpenChange,
  onConfirm,
  description,
  confirmLabel = "Sign out",
}: {
  open: boolean;
  onOpenChange: (v: boolean) => void;
  onConfirm: () => void;
  description: string;
  confirmLabel?: string;
}) {
  const { t } = useOptionalI18n();
  return (
    <ConfirmModal
      isOpen={open}
      onClose={() => onOpenChange(false)}
      onConfirm={() => {
        onConfirm();
        onOpenChange(false);
      }}
      title={t("authentication.logOut")}
      description={description}
      variant="warning"
      destructive
      confirmLabel={confirmLabel}
      cancelLabel={t("common.cancel")}
      confirmIcon={<LogOut />}
    />
  );
}
