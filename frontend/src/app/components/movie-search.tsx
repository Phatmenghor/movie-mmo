"use client";

import { Film, Search, X } from "lucide-react";
import { useEffect, useId, useRef, useState, type KeyboardEvent } from "react";
import type { Movie } from "@/catalog";
import { AppButton } from "@/components/custom/app-button";
import { AppInput } from "@/components/custom/app-input";
import {
  Dialog,
  DialogClose,
  DialogContent,
  DialogTitle,
  DialogTrigger,
} from "@/components/ui/dialog";
import { useI18n } from "@/context/i18n-provider";
import { useRouter } from "@/hooks/use-router";
import type { ApiResponse } from "@/lib/api-contract";
import { movieTitle } from "@/lib/localized-catalog";
import { useDebounce } from "@/utils/debounce/debounce";

type Suggestion = Pick<Movie, "id" | "title" | "title_km">;
type Lookup = { term: string; movies: Suggestion[]; failed?: boolean };

export function MovieSearch({ variant }: { variant: "desktop" | "mobile" }) {
  const desktop = variant === "desktop";
  const { t, locale } = useI18n();
  const router = useRouter();
  const listId = useId();
  const input = useRef<HTMLInputElement>(null);
  const anchor = useRef<HTMLDivElement>(null);
  const [open, setOpen] = useState(false);
  const [query, setQuery] = useState("");
  const [selected, setSelected] = useState(-1);
  const [lookup, setLookup] = useState<Lookup>();
  const term = query.trim();
  const debounced = useDebounce(term, 250);
  const showSuggestions = open && Boolean(term);
  const ready = lookup?.term === term ? lookup : undefined;
  const movies = showSuggestions ? (ready?.movies ?? []) : [];
  const active = movies[selected];

  useEffect(() => {
    if (!open || !term || term !== debounced) return;
    const controller = new AbortController();
    fetch("/api/v1/movies?" + new URLSearchParams({ q: term }), {
      signal: controller.signal,
    })
      .then(async (response) => {
        if (!response.ok) throw new Error("Movie search failed");
        const { data } = (await response.json()) as ApiResponse<Suggestion[]>;
        if (!controller.signal.aborted)
          setLookup({ term, movies: data.slice(0, 6) });
      })
      .catch(() => {
        if (!controller.signal.aborted)
          setLookup({ term, movies: [], failed: true });
      });
    return () => controller.abort();
  }, [open, term, debounced]);

  useEffect(() => {
    if (!open) return;

    function dismissOutside(event: Event) {
      if (
        event.target instanceof Node &&
        !anchor.current?.contains(event.target)
      ) {
        setOpen(false);
        setSelected(-1);
      }
    }

    if (desktop) {
      document.addEventListener("pointerdown", dismissOutside);
      document.addEventListener("focusin", dismissOutside);
      return () => {
        document.removeEventListener("pointerdown", dismissOutside);
        document.removeEventListener("focusin", dismissOutside);
      };
    }

    // The Dialog overlay is portaled outside the mobile header controls.
    const desktopViewport = window.matchMedia("(min-width: 768px)");
    function closeOnDesktop() {
      if (desktopViewport.matches) changeDialogOpen(false);
    }
    closeOnDesktop();
    desktopViewport.addEventListener("change", closeOnDesktop);
    return () => desktopViewport.removeEventListener("change", closeOnDesktop);
  }, [desktop, open]);

  function updateQuery(value: string) {
    if (value.trim() !== term) setLookup(undefined);
    setQuery(value);
    setSelected(-1);
    setOpen(true);
  }

  function changeDialogOpen(nextOpen: boolean) {
    setOpen(nextOpen);
    if (!nextOpen) {
      setQuery("");
      setSelected(-1);
      setLookup(undefined);
    }
  }

  function navigate(id?: Movie["id"]) {
    if (!term) return;
    if (desktop) {
      setOpen(false);
      setSelected(-1);
    } else {
      changeDialogOpen(false);
    }
    router.push(
      id == null
        ? "/movies?" + new URLSearchParams({ q: term })
        : "/movies/" + id,
    );
  }

  function handleInputKeyDown(event: KeyboardEvent<HTMLInputElement>) {
    if (event.nativeEvent.isComposing) return;
    if (event.key === "Enter" && active) {
      event.preventDefault();
      navigate(active.id);
      return;
    }
    if (event.key !== "ArrowDown" && event.key !== "ArrowUp") return;
    if (!open && term) {
      event.preventDefault();
      setOpen(true);
      return;
    }
    if (!movies.length) return;

    event.preventDefault();
    const forward = event.key === "ArrowDown";
    const step = forward ? 1 : -1;
    const current = selected === -1 && !forward ? 0 : selected;
    const next = (current + step + movies.length) % movies.length;
    setSelected(next);
    document
      .getElementById(listId + "-" + movies[next].id)
      ?.scrollIntoView({ block: "nearest" });
  }

  const form = (
    <form
      role="search"
      className={
        desktop
          ? "flex items-center rounded-full border border-[var(--border-subtle-hex)] bg-background focus-within:border-primary/60"
          : "flex items-center gap-2"
      }
      onSubmit={(event) => {
        event.preventDefault();
        navigate();
      }}
    >
      <div className="min-w-0 flex-1">
        <AppInput
          ref={input}
          value={query}
          maxLength={200}
          autoComplete="off"
          role="combobox"
          aria-label={t("search.byTitle")}
          aria-autocomplete="list"
          aria-expanded={movies.length > 0}
          aria-controls={movies.length ? listId : undefined}
          aria-activedescendant={active ? listId + "-" + active.id : undefined}
          placeholder={t("search.byTitle")}
          className={
            desktop
              ? "rounded-full border-0 bg-transparent pl-4 shadow-none focus-visible:ring-0"
              : undefined
          }
          leftIcon={
            desktop ? undefined : <Search className="size-4" aria-hidden="true" />
          }
          onFocus={() => setOpen(true)}
          onClick={() => setOpen(true)}
          onChange={(event) => updateQuery(event.target.value)}
          onKeyDown={handleInputKeyDown}
        />
      </div>
      {desktop ? (
        <>
          {query && (
            <AppButton
              type="button"
              size="icon"
              variant="ghost"
              className="mr-1 h-8 min-h-0 w-8 shrink-0 rounded-full"
              aria-label={t("common.clear")}
              onClick={() => {
                input.current?.focus();
                updateQuery("");
              }}
            >
              <X aria-hidden="true" />
            </AppButton>
          )}
          <AppButton
            type="submit"
            variant="ghost"
            className="w-12 shrink-0 rounded-l-none rounded-r-full border-l-border bg-muted/50 px-0 text-foreground"
            aria-label={t("common.search")}
          >
            <Search aria-hidden="true" />
          </AppButton>
        </>
      ) : (
        <DialogClose asChild>
          <AppButton
            type="button"
            size="icon"
            variant="ghost"
            className="shrink-0"
            aria-label={t("common.close")}
          >
            <X aria-hidden="true" />
          </AppButton>
        </DialogClose>
      )}
    </form>
  );

  const suggestions = showSuggestions && (
    <>
      {movies.length > 0 ? (
        <div
          id={listId}
          role="listbox"
          aria-label={t("search.suggestions")}
          className="max-h-[45dvh] overflow-y-auto"
        >
          {movies.map((movie, index) => (
            <AppButton
              key={movie.id}
              id={listId + "-" + movie.id}
              type="button"
              role="option"
              aria-selected={index === selected}
              tabIndex={-1}
              variant={index === selected ? "soft" : "ghost"}
              className="w-full justify-start px-3 text-foreground"
              onClick={() => navigate(movie.id)}
            >
              <Film className="text-muted-foreground" aria-hidden="true" />
              <span className="min-w-0 truncate">
                {movieTitle(movie, locale)}
              </span>
            </AppButton>
          ))}
        </div>
      ) : (
        <p role="status" className="px-3 py-1 text-sm text-muted-foreground">
          {t(
            !ready
              ? "common.loading"
              : ready.failed
                ? "errors.requestFailed"
                : "movies.empty",
          )}
        </p>
      )}
      <AppButton
        type="button"
        variant="ghost"
        className="w-full min-w-0 justify-start px-3 text-primary"
        onClick={() => navigate()}
      >
        <Search aria-hidden="true" />
        <span className="min-w-0 truncate">
          {t("search.searchFor", { query: term })}
        </span>
      </AppButton>
    </>
  );

  if (desktop) {
    return (
      <div
        ref={anchor}
        className="relative mx-auto hidden min-w-0 max-w-xl flex-1 md:block"
        onKeyDown={(event) => {
          if (
            event.key !== "Escape" ||
            !showSuggestions ||
            event.nativeEvent.isComposing
          ) return;
          event.preventDefault();
          input.current?.focus();
          setOpen(false);
          setSelected(-1);
        }}
      >
        {form}
        {showSuggestions && (
          <div className="absolute inset-x-0 top-full z-10 mt-2 grid gap-1 rounded-2xl border border-border bg-popover p-2 text-popover-foreground shadow-lg">
            {suggestions}
          </div>
        )}
      </div>
    );
  }

  return (
    <Dialog open={open} onOpenChange={changeDialogOpen}>
      <DialogTrigger asChild>
        <AppButton
          type="button"
          size="icon"
          variant="outline"
          className="w-11 md:hidden"
          aria-label={t("common.search")}
        >
          <Search aria-hidden="true" />
        </AppButton>
      </DialogTrigger>
      <DialogContent
        hideCloseButton
        aria-describedby={undefined}
        onOpenAutoFocus={(event) => {
          event.preventDefault();
          input.current?.focus();
        }}
        className="top-[max(4.75rem,env(safe-area-inset-top))] w-[calc(100%_-_1rem)] translate-y-0 gap-2 rounded-2xl p-3 sm:top-[15vh] sm:p-4 md:hidden"
      >
        <DialogTitle className="sr-only">{t("common.search")}</DialogTitle>
        {form}
        {suggestions}
      </DialogContent>
    </Dialog>
  );
}
