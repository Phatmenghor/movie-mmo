import { PagedData } from "@/redux/store/crud-factory";

export interface AuditLogResponseModel {
  id: string;
  actorEmail: string;
  action: string;
  entityType: string;
  entityId?: string | null;
  details?: string | null;
  createdAt: string;
}

export type AllAuditLogResponseModel = PagedData<AuditLogResponseModel>;
