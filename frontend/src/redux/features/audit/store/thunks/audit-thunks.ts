/**
 * Audit Log - Async Thunks (admin, read-only)
 */
import { apiPost } from "@/utils/axios/api";
import { createApiThunk } from "@/utils/axios/apiWrapper";
import { AllAuditLogRequest } from "../models/request/audit-request";
import { AllAuditLogResponseModel } from "../models/response/audit-response";

export const fetchAllAuditLogService = createApiThunk<
  AllAuditLogResponseModel,
  AllAuditLogRequest
>("audit/fetchAll", async (params) =>
  apiPost<AllAuditLogResponseModel, AllAuditLogRequest>(
    "/api/v1/admin/audit-logs/all",
    params,
  ),
);
