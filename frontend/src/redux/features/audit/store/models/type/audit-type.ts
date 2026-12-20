import { CrudState } from "@/redux/store/crud-factory";
import { AuditLogResponseModel } from "../response/audit-response";

export interface AuditFilters {
  search: string;
  pageNo: number;
  pageSize: number;
  action: string;
  entityType: string;
}

export type AuditManagementState = CrudState<
  AuditLogResponseModel,
  AuditFilters
>;
