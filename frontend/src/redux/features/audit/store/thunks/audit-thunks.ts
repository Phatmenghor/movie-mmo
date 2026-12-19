/**
 * Audit Log - Async Thunks (admin, read-only)
 */
import { axiosClientWithAuth } from "@/utils/axios";
import { createApiThunk } from "@/utils/axios/apiWrapper";
import { AllAuditLogRequest } from "../models/request/audit-request";
import { AllAuditLogResponseModel } from "../models/response/audit-response";

export const fetchAllAuditLogService = createApiThunk<AllAuditLogResponseModel, AllAuditLogRequest>(
  "audit/fetchAll",
  async (params) => (await axiosClientWithAuth.post("/api/v1/admin/audit-logs/all", params)).data.data
);
