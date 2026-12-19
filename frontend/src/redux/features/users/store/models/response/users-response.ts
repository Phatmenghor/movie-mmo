import { PagedData } from "@/redux/store/crud-factory";
import { UserResponseModel } from "@/redux/features/auth/store/models/response/auth-response";

/** Admin view of a user. Sign-in fields come from the backend UserResponse (Google + email/password unified accounts). */
export type AdminUserResponseModel = UserResponseModel & {
  authProvider?: "LOCAL" | "GOOGLE" | "BOTH";
  emailVerified?: boolean;
  hasPassword?: boolean;
  googleLinked?: boolean;
};
export type AllUsersResponseModel = PagedData<AdminUserResponseModel>;
