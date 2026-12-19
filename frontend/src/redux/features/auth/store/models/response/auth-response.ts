export interface UserResponseModel {
  id: string;
  email: string;
  displayName: string;
  avatarUrl?: string | null;
  coverUrl?: string | null;
  description?: string | null;
  phoneNumber?: string | null;
  location?: string | null;
  website?: string | null;
  jobTitle?: string | null;
  birthDate?: string | null;
  role: string;
  roleName?: string;
  permissions?: string[];
  adminAccess?: boolean;
  status: "ACTIVE" | "INACTIVE";
  lastLoginAt?: string | null;
  authProvider?: "LOCAL" | "GOOGLE" | "BOTH";
  emailVerified?: boolean;
  /** false for Google-only accounts that never set a password. */
  hasPassword?: boolean;
  googleLinked?: boolean;
  createdAt: string;
  updatedAt?: string;
  createdBy?: string | null;
  updatedBy?: string | null;
}

export interface UserAuthResponseModel {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  user: UserResponseModel;
}
