import type { ProviderCode } from "@/catalog";

export type Provider = {
  id: number;
  provider_code: ProviderCode;
  display_name: string;
  enabled: boolean;
  priority: number;
  manual_upload_enabled: boolean;
  auto_upload_available: boolean;
  connection_status: string;
  last_verified_at: string | null;
  health_status: string;
  failure_count: number;
  last_error_code: string | null;
  last_checked_at: string | null;
  account_configured: boolean;
  upload_quota: number | null;
  config_keys: number | null;
  allowed_origins?: string[];
  capabilities: {
    url_validation: boolean;
    official_embed: boolean;
    manual_upload: boolean;
    remote_verification: boolean;
    seek_resume: boolean;
    player_events: string;
    api_upload: boolean;
  };
};
export type Media = {
  id: string;
  path: string;
  project: string;
  filename: string | null;
  modified: string;
  bytes: number;
  smallBytes?: number | null;
  smallWidth?: number | null;
  smallHeight?: number | null;
  mediumBytes?: number | null;
  mediumWidth?: number | null;
  mediumHeight?: number | null;
  originalBytes?: number | null;
  originalWidth?: number | null;
  originalHeight?: number | null;
};
