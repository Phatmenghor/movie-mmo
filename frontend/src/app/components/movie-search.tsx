"use client";

import { Film, Search, X } from "lucide-react";
import { useEffect, useId, useRef, useState } from "react";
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

export function MovieSearch() {
  const { t, locale } = useI18n();
  const router = useRouter();
  const listId = useId();
  const input = useRef<HTMLInputElement>(null);
  const [open, setOpen] = useState(false);
  const [query, setQuery] = useState("");
  const [selected, setSelected] = useState(-1);
  const [lookup, setLookup] = useState<Lookup>();
  const term = query.trim();
  const debounced = useDebounce(term, 250);
  const ready = lookup?.term === term ? lookup : undefined;
  const movies = ready?.movies ?? [];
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

  function closeOrOpen(nextOpen: boolean) {
    setOpen(nextOpen);
    if (!nextOpen) {
      setQuery("");
      setSelected(-1);
      setLookup(undefined);
    }
  }

  function navigate(id?: number) {
    if (!term) return;
    closeOrOpen(false);
    router.push(
      id == null
        ? "/movies?" + new URLSearchParams({ q: term })
        : "/movies/" + id,
    );
  }

  return (
    <Dialog open={open} onOpenChange={closeOrOpen}>
      <DialogTrigger asChild>
        <AppButton
          type="button"
          size="icon"
          variant="outline"
          className="max-md:w-11"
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
        className="top-[max(4.75rem,env(safe-area-inset-top))] w-[calc(100%_-_1rem)] translate-y-0 gap-2 rounded-2xl p-3 sm:top-[15vh] sm:p-4"
      >
        <DialogTitle className="sr-only">{t("common.search")}</DialogTitle>
        <form
          className="flex items-center gap-2"
          onSubmit={(event) => {
            event.preventDefault();
            navigate(active?.id);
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
              aria-activedescendant={
                active ? listId + "-" + active.id : undefined
              }
              placeholder={t("search.byTitle")}
              leftIcon={<Search className="size-4" aria-hidden="true" />}
              onChange={(event) => {
                setQuery(event.target.value);
                setSelected(-1);
              }}
              onKeyDown={(event) => {
                if (
                  !movies.length ||
                  !["ArrowDown", "ArrowUp"].includes(event.key)
                )
                  return;
                event.preventDefault();
                const next =
                  selected === -1
                    ? event.key === "ArrowDown"
                      ? 0
                      : movies.length - 1
                    : (selected +
                        (event.key === "ArrowDown" ? 1 : -1) +
                        movies.length) %
                      movies.length;
                setSelected(next);
                document
                  .getElementById(listId + "-" + movies[next].id)
                  ?.scrollIntoView({ block: "nearest" });
              }}
            />
          </div>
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
        </form>
        {term && (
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
                    <Film
                      className="text-muted-foreground"
                      aria-hidden="true"
                    />
                    <span className="min-w-0 truncate">
                      {movieTitle(movie, locale)}
                    </span>
                  </AppButton>
                ))}
              </div>
            ) : (
              <p
                role="status"
                className="px-3 py-1 text-sm text-muted-foreground"
              >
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
              className="min-w-0 justify-start px-3 text-primary"
              onClick={() => navigate()}
            >
              <Search aria-hidden="true" />
              <span className="min-w-0 truncate">
                {t("search.searchFor", { query: term })}
              </span>
            </AppButton>
          </>
        )}
      </DialogContent>
    </Dialog>
  );
}
