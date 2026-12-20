import { Edit, Trash } from "lucide-react";
import { ActionButton } from "@/components/button/action-button";
import type { TableColumn } from "@/components/shared/common/data-table";
import type { RoleModel } from "@/redux/features/users/hooks/use-roles";

export const rolesTableColumns = (h: {
  t: (key: string) => string;
  formatDate: (value: string, options?: Intl.DateTimeFormatOptions) => string;
  onEdit: (r: RoleModel) => void;
  onDelete: (r: RoleModel) => void;
}): TableColumn<RoleModel>[] => [
  {
    key: "name",
    label: h.t("common.name"),
    sortable: true,
    render: (r) => (
      <span className="text-sm font-medium text-foreground">
        {["ADMIN", "EDITOR"].includes(r.code)
          ? h.t("roles.builtin." + r.code)
          : r.name}
      </span>
    ),
  },
  {
    key: "code",
    label: h.t("common.code"),
    sortable: true,
    render: (r) => (
      <span className="text-xs font-mono text-muted-foreground">{r.code}</span>
    ),
  },
  {
    key: "userCount",
    label: h.t("users.title"),
    sortable: true,
    render: (r) => <span className="text-sm">{r.userCount}</span>,
  },
  {
    key: "createdAt",
    label: h.t("common.created"),
    sortable: true,
    render: (r) => (
      <span className="text-sm text-muted-foreground">
        {r.createdAt
          ? h.formatDate(r.createdAt, {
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
    label: h.t("common.actions"),
    render: (r) => (
      <div className="flex items-center gap-2">
        <ActionButton
          icon={<Edit className="h-4 w-4" />}
          tooltip={h.t("roles.edit")}
          onClick={() => h.onEdit(r)}
        />
        <ActionButton
          icon={<Trash className="h-4 w-4" />}
          tooltip={h.t(
            ["ADMIN", "EDITOR"].includes(r.code)
              ? "roles.builtinLocked"
              : "roles.delete",
          )}
          variant="destructive"
          disabled={["ADMIN", "EDITOR"].includes(r.code) || r.userCount > 0}
          onClick={() => h.onDelete(r)}
        />
      </div>
    ),
  },
];
