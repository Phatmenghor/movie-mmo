import { createCrudSelectors } from "@/redux/store/crud-factory";
import { AuditLogResponseModel } from "../models/response/audit-response";
import { AuditFilters } from "../models/type/audit-type";

export const auditSelectors = createCrudSelectors<
  AuditLogResponseModel,
  AuditFilters
>("audit");
