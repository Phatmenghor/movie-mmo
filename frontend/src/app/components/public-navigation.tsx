"use client";

import Link from "next/link";
import { Clapperboard, Film, House, Menu } from "lucide-react";
import { AppButton } from "@/components/custom/app-button";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { LocaleSwitcher } from "@/components/site/locale-switcher";
import { ThemeToggle } from "@/components/site/theme-toggle";
import { MovieSearch } from "./movie-search";
import { useI18n } from "@/context/i18n-provider";

const links = [
  { href: "/", label: "navigation.home", icon: House },
  { href: "/movies", label: "navigation.movies", icon: Film },
] as const;

export function PublicNavigation() {
  const { t } = useI18n();

  return (
    <>
      <div className="mobile-nav">
        <DropdownMenu>
          <DropdownMenuTrigger asChild>
            <AppButton
              type="button"
              variant="outline"
              size="icon"
              className="w-11"
              aria-label={t("navigation.toggleMenu")}
            >
              <Menu aria-hidden="true" />
            </AppButton>
          </DropdownMenuTrigger>
          <DropdownMenuContent
            align="start"
            sideOffset={8}
            className="min-w-44"
          >
            {links.map(({ href, label, icon: Icon }) => (
              <DropdownMenuItem key={href} asChild className="min-h-11">
                <Link href={href}>
                  <Icon aria-hidden="true" />
                  {t(label)}
                </Link>
              </DropdownMenuItem>
            ))}
          </DropdownMenuContent>
        </DropdownMenu>
      </div>
      <Link href="/" className="wordmark">
        <span className="wordmark-icon">
          <Clapperboard size={20} aria-hidden="true" />
        </span>
        <span className="wordmark-name">ShadowMovies</span>
      </Link>
      <nav className="desktop-nav" aria-label={t("navigation.main")}>
        {links.map(({ href, label, icon: Icon }) => (
          <AppButton asChild variant="ghost" key={href}>
            <Link href={href}>
              <Icon aria-hidden="true" />
              {t(label)}
            </Link>
          </AppButton>
        ))}
      </nav>
      <MovieSearch variant="desktop" />
      <div className="nav-right">
        <MovieSearch variant="mobile" />
        <LocaleSwitcher className="max-md:w-11 max-md:px-0" />
        <ThemeToggle />
      </div>
    </>
  );
}
