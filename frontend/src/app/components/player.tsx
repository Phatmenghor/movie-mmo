"use client";
import { AppButton } from "@/components/custom";
import { useCallback, useEffect, useRef, useState } from "react";
import { useI18n } from "@/context/i18n-provider";
import type { PlaybackConfig, PlaybackSource } from "@/catalog";

type Status = "loading" | "ready" | "unavailable";
type Props = {
  movieId: number;
  title: string;
  sources: PlaybackSource[];
  config: PlaybackConfig;
  migration?: boolean;
};

const ALLOW = "autoplay; fullscreen; picture-in-picture; encrypted-media";
const SANDBOX =
  "allow-scripts allow-same-origin allow-presentation allow-popups allow-popups-to-escape-sandbox allow-forms";

function frameSource(source: PlaybackSource) {
  // Only provider URLs built by the backend from validated identifiers are ever used.
  if (source.provider === "PEERTUBE") return source.embed_url + "?api=1";
  return source.embed_url;
}

function report(
  movieId: number,
  type: string,
  sourceId?: number,
  code?: string,
) {
  void fetch("/api/v1/playback/events", {
    method: "POST",
    keepalive: true,
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      movie_id: movieId,
      source_id: sourceId ?? null,
      event_type: type,
      error_code: code ?? null,
    }),
  }).catch(() => {});
}

/** Only resume across sources that are known to be the same cut (durations within 2 s). */
function sameVersion(a?: PlaybackSource, b?: PlaybackSource) {
  return (
    !!a &&
    !!b &&
    a.duration_seconds != null &&
    b.duration_seconds != null &&
    Math.abs(a.duration_seconds - b.duration_seconds) <= 2
  );
}

export function Player({ movieId, title, sources, config, migration }: Props) {
  const { t, formatNumber } = useI18n();
  const [activeId, setActiveId] = useState<number | undefined>(sources[0]?.id);
  const [reload, setReload] = useState(0);
  const [attempt, setAttempt] = useState(0);
  const [status, setStatus] = useState<Status>(
    sources.length ? "loading" : "unavailable",
  );
  const [notice, setNotice] = useState<{
    key: string;
    values: Record<string, string>;
  }>();
  const failed = useRef(new Set<number>());
  const position = useRef(0);
  const resumeAt = useRef(0);
  const frame = useRef<HTMLIFrameElement>(null);
  const retryTimer = useRef<ReturnType<typeof setTimeout>>(undefined);
  const current = sources.find((source) => source.id === activeId);
  const failRef = useRef<(code: string) => void>(() => {});

  const handoff = useCallback(
    (next: PlaybackSource) => {
      resumeAt.current = sameVersion(current, next) ? position.current : 0;
      clearTimeout(retryTimer.current);
      setActiveId(next.id);
      setAttempt(0);
      setStatus("loading");
    },
    [current],
  );

  useEffect(() => {
    failRef.current = (code: string) => {
      if (!current) return;
      report(movieId, "error", current.id, code);
      if (attempt < config.maxRetries) {
        setNotice({
          key: "player.retrying",
          values: { name: current.display_name },
        });
        retryTimer.current = setTimeout(
          () => {
            setAttempt((value) => value + 1);
            setStatus("loading");
          },
          1000 * 2 ** attempt,
        );
        return;
      }
      failed.current.add(current.id);
      const next = sources.find((source) => !failed.current.has(source.id));
      if (next) {
        report(movieId, "failover", next.id, code);
        setNotice({
          key: "player.failover",
          values: { previous: current.display_name, next: next.display_name },
        });
        handoff(next);
      } else {
        setNotice(undefined);
        setStatus("unavailable");
        report(movieId, "unavailable", current.id, code);
      }
    };
  });

  const sourceId = current?.id;
  const embedUrl = current?.embed_url;
  const provider = current?.provider;
  useEffect(() => {
    const iframe = frame.current;
    if (!sourceId || !embedUrl || !provider || !iframe) return;
    let cancelled = false;
    let done = false;
    let player: { destroy(): void } | undefined;
    const gates = {
      preflight: false,
      load: false,
      api: provider !== "PEERTUBE",
    };
    const abort = new AbortController();
    const cleanup: Array<() => void> = [];
    const fail = (code: string) => {
      if (!cancelled && !done) {
        cancelled = true;
        failRef.current(code);
      }
    };
    const timer = setTimeout(
      () => fail("init_timeout"),
      config.readinessTimeoutMs,
    );
    let seek: ((seconds: number) => void) | undefined;
    const check = () => {
      if (done || cancelled || !gates.preflight || !gates.load || !gates.api)
        return;
      done = true;
      clearTimeout(timer);
      setStatus("ready");
      setNotice((value) =>
        value?.key === "player.retrying" ? undefined : value,
      );
      report(movieId, "ready", sourceId);
      if (resumeAt.current > 5) seek?.(resumeAt.current);
    };
    // Reachability check (no-cors: only network failure rejects). Iframe load alone cannot prove the provider answered.
    fetch(embedUrl, {
      mode: "no-cors",
      cache: "no-store",
      credentials: "omit",
      referrerPolicy: "no-referrer",
      signal: abort.signal,
    }).then(
      () => {
        gates.preflight = true;
        check();
      },
      () => fail("network_error"),
    );
    const onLoad = () => {
      gates.load = true;
      check();
    };
    iframe.addEventListener("load", onLoad);
    cleanup.push(() => iframe.removeEventListener("load", onLoad));

    if (provider === "PEERTUBE") {
      import("@peertube/embed-api")
        .then(async ({ PeerTubePlayer }) => {
          if (cancelled) return;
          const peertube = new PeerTubePlayer(iframe);
          player = peertube;
          seek = (seconds) => {
            void peertube.seek(seconds).catch(() => {});
          };
          await peertube.ready;
          if (cancelled) return;
          let playing = false;
          peertube.addEventListener(
            "playbackStatusUpdate",
            (state: { position: number; playbackState: string }) => {
              position.current = state.position;
              if (state.playbackState === "playing" && !playing) {
                playing = true;
                report(movieId, "playing", sourceId);
              }
            },
          );
          gates.api = true;
          check();
        })
        .catch(() => fail("player_error"));
    }
    return () => {
      cancelled = true;
      clearTimeout(timer);
      abort.abort();
      cleanup.forEach((run) => run());
      try {
        player?.destroy();
      } catch {
        /* player already gone */
      }
    };
  }, [
    sourceId,
    embedUrl,
    provider,
    attempt,
    reload,
    movieId,
    config.readinessTimeoutMs,
  ]);

  useEffect(() => () => clearTimeout(retryTimer.current), []);

  function choose(source: PlaybackSource) {
    if (status !== "unavailable" && source.id === activeId) return;
    setReload((value) => value + 1);
    failed.current.delete(source.id);
    setNotice(undefined);
    handoff(source);
  }

  function retryAll() {
    clearTimeout(retryTimer.current);
    failed.current.clear();
    position.current = 0;
    resumeAt.current = 0;
    setNotice(undefined);
    setStatus("loading");
    setAttempt(0);
    setActiveId(sources[0]?.id);
    setReload((value) => value + 1);
  }

  return (
    <>
      <div className="player-box">
        {status === "unavailable" || !current ? (
          <div className="player player-state" role="alert">
            <p>{t(migration ? "player.migrating" : "player.unavailable")}</p>
            {sources.length > 0 && (
              <AppButton type="button" onClick={retryAll}>
                {t("errors.retry")}
              </AppButton>
            )}
          </div>
        ) : (
          <div className="player-wrap">
            <iframe
              key={current.id + "-" + attempt + "-" + reload}
              ref={frame}
              className="player"
              title={t("player.providerTitle", {
                title,
                name: current.display_name,
              })}
              src={frameSource(current)}
              allow={ALLOW}
              sandbox={SANDBOX}
              allowFullScreen
              referrerPolicy="strict-origin-when-cross-origin"
            />
            {status === "loading" && (
              <div className="player-loading" role="status">
                {t("player.loading", { name: current.display_name })}
              </div>
            )}
          </div>
        )}
      </div>
      {sources.length > 0 && (
        <div className="actions servers" aria-label={t("player.source")}>
          {sources.map((source, index) => (
            <AppButton
              key={source.id}
              type="button"
              aria-pressed={status !== "unavailable" && source.id === activeId}
              variant={
                status !== "unavailable" && source.id === activeId
                  ? "default"
                  : "outline"
              }
              onClick={() => choose(source)}
            >
              {t("player.server", {
                number: formatNumber(index + 1),
                name: source.display_name,
              })}
            </AppButton>
          ))}
        </div>
      )}
      {notice && (
        <p role="status" className="muted">
          {t(notice.key, notice.values)}
        </p>
      )}
    </>
  );
}
