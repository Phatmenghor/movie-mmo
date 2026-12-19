import { createCrudStateHook } from "@/redux/store/crud-factory";
import { auditSelectors } from "../selectors/audit-selector";

export const useAuditState = createCrudStateHook(auditSelectors);
