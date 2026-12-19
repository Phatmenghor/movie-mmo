/**
 * Auth State Hook
 */
import { useAppDispatch, useAppSelector } from "@/redux/store";
import {
  selectAccessToken,
  selectCurrentUser,
  selectError,
  selectIsAdmin,
  selectIsAuthenticated,
  selectIsLoading,
  selectIsProfileLoading,
  selectIsStaff,
  selectProfile,
  selectUser,
} from "../selectors/auth-selectors";

export const useAuthState = () => {
  const dispatch = useAppDispatch();
  return {
    isLoading: useAppSelector(selectIsLoading),
    isProfileLoading: useAppSelector(selectIsProfileLoading),
    error: useAppSelector(selectError),
    isAuthenticated: useAppSelector(selectIsAuthenticated),
    user: useAppSelector(selectUser),
    profile: useAppSelector(selectProfile),
    currentUser: useAppSelector(selectCurrentUser),
    isStaff: useAppSelector(selectIsStaff),
    isAdmin: useAppSelector(selectIsAdmin),
    accessToken: useAppSelector(selectAccessToken),
    dispatch,
  };
};
