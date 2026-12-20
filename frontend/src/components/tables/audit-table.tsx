import { getStatusColor } from "@/utils/styles/enum-style";
import { TableColumn } from "@/components/shared/common/data-table";
import { indexDisplay } from "@/utils/common/common";
import {
  AllAuditLogResponseModel,
  AuditLogResponseModel,
} from "@/redux/features/audit/store/models/response/audit-response";

export const auditTableColumns = (
  data: AllAuditLogResponseModel | null,
  t: (key: string, vars?: Record<string, string>) => string,
  formatDate: (date: string, options?: Intl.DateTimeFormatOptions) => string,
): TableColumn<AuditLogResponseModel>[] => [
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
    key: "createdAt",
    label: t("auditLogs.when"),
    sortable: true,
    render: (l) => (
      <span className="text-sm text-muted-foreground">
        {formatDate(l.createdAt, {
          dateStyle: "short",
          timeStyle: "short",
          timeZone: "Asia/Phnom_Penh",
        })}
      </span>
    ),
  },
  {
    key: "actorEmail",
    label: t("auditLogs.actor"),
    truncate: true,
    render: (l) => (
      <span className="text-sm">
        {l.actorEmail === "System"
          ? t("auditLogs.systemActor")
          : t("auditLogs.userNumber", {
              id: l.actorEmail.replace("User #", ""),
            })}
      </span>
    ),
  },
  {
    key: "action",
    label: t("auditLogs.action"),
    render: (l) => (
      <span
        className={`text-sm font-medium ${getStatusColor(l.action === "DELETE" ? "FAILED" : l.action === "UPDATE" ? "DRAFT" : "ACTIVE")}`}
      >
        {t("auditLogs.actions." + l.action)}
      </span>
    ),
  },
  {
    key: "entityType",
    label: t("auditLogs.entity"),
    render: (l) => (
      <span className="text-xs font-medium">
        {t("auditLogs.entities." + l.entityType)}
      </span>
    ),
  },
  {
    key: "details",
    label: t("common.details"),
    truncate: true,
    maxWidth: "420px",
    render: (l) => (
      <span className="text-xs text-muted-foreground" title={l.details ?? ""}>
        {l.entityId || "—"}
      </span>
    ),
  },
];
