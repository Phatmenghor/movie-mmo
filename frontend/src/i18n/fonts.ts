import localFont from "next/font/local";

export const plusJakartaSans = localFont({
  src: "../../public/fonts/PlusJakartaSans-Variable.woff2",
  weight: "400 800",
  variable: "--font-jakarta",
  display: "swap",
  fallback: ["system-ui", "sans-serif"],
});

export const notoSansKhmer = localFont({
  src: "../../public/fonts/NotoSansKhmer-Variable.woff2",
  weight: "400 700",
  variable: "--font-khmer",
  display: "swap",
  fallback: ["system-ui", "sans-serif"],
});
