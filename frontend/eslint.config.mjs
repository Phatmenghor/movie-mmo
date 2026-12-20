import next from "eslint-config-next/core-web-vitals";
import typescript from "eslint-config-next/typescript";

export default [
  ...next,
  ...typescript,
  {
    rules: {
      "@typescript-eslint/no-explicit-any": "warn",
      "@typescript-eslint/no-unused-vars": [
        "warn",
        { argsIgnorePattern: "^_", varsIgnorePattern: "^_" },
      ],
    },
  },
  {
    // These reference components use manual synchronization and are not React Compiler inputs.
    // Keep the compiler diagnostics visible while retaining the reference effect and list-state behavior.
    files: [
      "src/components/custom/app-date-picker.tsx",
      "src/components/custom/app-image.tsx",
      "src/components/layout/dashboard-layout.tsx",
      "src/components/profile/profile-forms.tsx",
      "src/components/shared/modal/confirm-modal.tsx",
      "src/components/site/theme-toggle.tsx",
      "src/context/i18n-provider.tsx",
      "src/context/theme-provider.tsx",
      "src/hooks/use-encrypted-route-state.ts",
      "src/hooks/use-server-list.ts",
      "src/redux/features/users/components/reset-password-modal.tsx",
      "src/redux/features/users/components/role-modal.tsx",
      "src/redux/store/use-crud-list-page.ts",
      "src/redux/store/use-mobile.tsx",
    ],
    rules: {
      "react-hooks/immutability": "warn",
      "react-hooks/preserve-manual-memoization": "warn",
      "react-hooks/refs": "warn",
      "react-hooks/set-state-in-effect": "warn",
    },
  },
];
