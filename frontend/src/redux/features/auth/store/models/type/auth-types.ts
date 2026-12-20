import {
  UserAuthResponseModel,
  UserResponseModel,
} from "../response/auth-response";

export interface AuthState {
  isAuthenticated: boolean;
  user: UserAuthResponseModel | null;
  profile: UserResponseModel | null;
  isLoading: boolean;
  isProfileLoading: boolean;
  error: string | null;
}
