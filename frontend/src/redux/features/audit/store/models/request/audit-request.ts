import { BaseGetAllRequest } from "@/utils/common/get-all-request";

export interface AllAuditLogRequest extends BaseGetAllRequest {
  action?: string;
  entityType?: string;
}
