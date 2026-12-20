import { Edit, KeyRound, Trash } from "lucide-react";
import { ActionButton } from "@/components/button/action-button";
import { TableColumn } from "@/components/shared/common/data-table";
import { CustomAvatar } from "@/components/shared/avator/custom-avator";
import { resolveImageUrl } from "@/lib/files";
import { SignInPill } from "@/components/profile/sign-in-badges";
import { indexDisplay } from "@/utils/common/common";
import { getRoleColor, getStatusColor } from "@/utils/styles/enum-style";
import {
  AdminUserResponseModel,
  AllUsersResponseModel,
} from "@/redux/features/users/store/models/response/users-response";

interface Options {
  t: (key: string) => string;
  formatDate: (date: string, options?: Intl.DateTimeFormatOptions) => string;
  data: AllUsersResponseModel | null;
  currentUserId?: string;
  handlers: {
    handleEdit: (u: AdminUserResponseModel) => void;
    handleDelete: (u: AdminUserResponseModel) => void;
    handleResetPassword: (u: AdminUserResponseModel) => void;
  };
}

export const usersTableColumns = ({
  data,
  currentUserId,
  handlers,
  t,
  formatDate,
}: Options): TableColumn<AdminUserResponseModel>[] => [
  {
    key: "index",
    label: "#",
    render: (_, index) => (
      <span className="font-medium">
        {indexDisplay(data?.pageNo || 1, data?.pageSize || 15, index + 1)}
      </span>
    ),
  },
  {
    key: "user",
    label: t("common.user"),
    sortable: true,
    sortField: "displayName",
    render: (u) => (
      <div className="flex items-center gap-3">
        <CustomAvatar
          size="sm"
          name={u.displayName}
          imageUrl={resolveImageUrl(u.avatarUrl, "thumb")}
        />
        <div className="min-w-0">
          <div className="truncate text-sm font-medium">{u.displayName}</div>
          <div className="truncate text-xs text-muted-foreground">
            {u.email}
          </div>
        </div>
      </div>
    ),
  },
  {
    key: "signIn",
    label: t("profile.signIn"),
    render: (u) => <SignInPill user={u} />,
  },
  {
    key: "role",
    label: t("roles.role"),
    sortable: true,
    render: (u) => (
      <span className={`text-sm ${getRoleColor(u.adminAccess)}`}>
        {["ADMIN", "EDITOR"].includes(u.role)
          ? t("roles.builtin." + u.role)
          : (u.roleName ?? u.role)}
      </span>
    ),
  },
  {
    key: "status",
    label: t("common.status"),
    sortable: true,
    render: (u) => (
      <span className={`text-sm uppercase ${getStatusColor(u.status)}`}>
        {t(u.status === "ACTIVE" ? "common.active" : "common.inactive")}
      </span>
    ),
  },
  {
    key: "lastLoginAt",
    label: t("profile.lastLogin"),
    sortable: true,
    render: (u) => (
      <span className="text-sm text-muted-foreground">
        {u.lastLoginAt
          ? formatDate(u.lastLoginAt, {
              dateStyle: "short",
              timeStyle: "short",
              timeZone: "Asia/Phnom_Penh",
            })
          : "—"}
      </span>
    ),
  },
  {
    key: "createdAt",
    label: t("profile.joined"),
    sortable: true,
    render: (u) => (
      <span className="text-sm text-muted-foreground">
        {u.createdAt
          ? formatDate(u.createdAt, {
              dateStyle: "short",
              timeStyle: "short",
              timeZone: "Asia/Phnom_Penh",
            })
          : "—"}
      </span>
    ),
  },
  {
    key: "actions",
    label: t("common.actions"),
    render: (u) => (
      <div className="flex items-center gap-2">
        <ActionButton
          icon={<Edit className="w-4 h-4" />}
          tooltip={t("users.edit")}
          onClick={() => handlers.handleEdit(u)}
        />
        <ActionButton
          icon={<KeyRound className="w-4 h-4" />}
          tooltip={t(
            u.id === currentUserId
              ? "users.selfChange"
              : "authentication.resetPassword",
          )}
          onClick={() => handlers.handleResetPassword(u)}
          disabled={u.id === currentUserId}
        />
        <ActionButton
          icon={<Trash className="w-4 h-4" />}
          tooltip={t(
            u.id === currentUserId ? "users.noSelfDelete" : "users.delete",
          )}
          onClick={() => handlers.handleDelete(u)}
          variant="destructive"
          disabled={u.id === currentUserId}
        />
      </div>
    ),
  },
];
