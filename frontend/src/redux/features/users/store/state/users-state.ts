import { createCrudStateHook } from "@/redux/store/crud-factory";
import { usersSelectors } from "../selectors/users-selector";

export const useUsersState = createCrudStateHook(usersSelectors);
