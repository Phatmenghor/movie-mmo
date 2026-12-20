/**
 * Audit Log - Redux Slice (built with the shared CRUD factory, read-only)
 */
import { createCrudSlice } from "@/redux/store/crud-factory";
import { AuditLogResponseModel } from "../models/response/audit-response";
import { AuditFilters } from "../models/type/audit-type";
import { fetchAllAuditLogService } from "../thunks/audit-thunks";

export const AUDIT_DEFAULT_FILTERS: AuditFilters = {
  search: "",
  pageNo: 1,
  pageSize: 15,
  action: "ALL",
  entityType: "ALL",
};

const auditSlice = createCrudSlice<AuditLogResponseModel, AuditFilters>({
  name: "audit",
  initialFilters: AUDIT_DEFAULT_FILTERS,
  thunks: { fetchAll: fetchAllAuditLogService },
});

export const {
  setSearchFilter,
  setPageNo,
  setFilters,
  clearError,
  setPageSize,
  hydrateFilters,
  resetFilters,
  resetState,
} = auditSlice.actions;
export default auditSlice.reducer;
