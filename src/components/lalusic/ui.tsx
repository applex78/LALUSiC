"use client";

import Image from "next/image";
import { useEffect, useRef, useState, type ReactNode } from "react";

export function Artwork({
  url,
  urls,
  title,
  size = 56,
  radius = 14,
  glow = false,
  className = "",
}: {
  url?: string | null;
  urls?: string[] | null;
  title?: string;
  size?: number;
  radius?: number;
  glow?: boolean;
  className?: string;
}) {
  const candidates = urls && urls.length ? urls : url ? [url] : [];
  const [index, setIndex] = useState(0);
  const style: React.CSSProperties = {
    width: size,
    height: size,
    borderRadius: radius,
  };
  const current = candidates[index];
  return (
    <div
      className={`relative shrink-0 overflow-hidden bg-gradient-to-br from-[var(--accent)] to-[#7C3AED] ${glow ? "shadow-[0_10px_40px_-8px_var(--accent)]" : ""} ${className}`}
      style={style}
    >
      {current ? (
        // eslint-disable-next-line @next/next/no-img-element
        <img
          src={current}
          alt={title ?? "Album artwork"}
          className="h-full w-full object-cover"
          onError={() => setIndex((value) => value + 1)}
        />
      ) : (
        <div className="flex h-full w-full items-center justify-center text-white/90">
          <svg viewBox="0 0 24 24" width={size * 0.45} height={size * 0.45} fill="currentColor">
            <path d="M12 3v10.55A4 4 0 1 0 14 17V7h4V3h-6Z" />
          </svg>
        </div>
      )}
    </div>
  );
}

export function SongRow({
  title,
  subtitle,
  artwork,
  artworkUrls,
  onPlay,
  onFavorite,
  favorite,
  onMore,
  active,
  playing,
}: {
  title: string;
  subtitle: string;
  artwork?: string | null;
  artworkUrls?: string[] | null;
  onPlay: () => void;
  onFavorite?: () => void;
  favorite?: boolean;
  onMore?: () => void;
  active?: boolean;
  playing?: boolean;
}) {
  return (
    <div className="group flex w-full items-center gap-3 rounded-2xl px-3 py-2 transition hover:bg-white/5">
      <button onClick={onPlay} className="relative shrink-0" aria-label={`Play ${title}`}>
        <Artwork url={artwork} urls={artworkUrls} title={title} size={48} radius={12} />
        {active && playing ? (
          <span className="absolute inset-0 flex items-center justify-center rounded-[12px] bg-black/45">
            <span className="flex items-end gap-[3px]">
              {[8, 14, 10].map((height, index) => (
                <span
                  key={index}
                  className="w-[3px] animate-pulse rounded-full bg-white"
                  style={{ height, animationDelay: `${index * 120}ms` }}
                />
              ))}
            </span>
          </span>
        ) : null}
      </button>
      <button onClick={onPlay} className="min-w-0 flex-1 text-left">
        <p
          className={`truncate text-[15px] font-semibold ${
            active ? "text-[var(--accent)]" : "text-white"
          }`}
        >
          {title}
        </p>
        <p className="truncate text-[13px] text-[#A1A1AA]">{subtitle}</p>
      </button>
      {onFavorite ? (
        <button onClick={onFavorite} className="rounded-full p-2 text-[#A1A1AA] hover:bg-white/10" aria-label="Toggle favourite">
          <svg viewBox="0 0 24 24" width="18" height="18" fill={favorite ? "var(--accent)" : "none"} stroke={favorite ? "var(--accent)" : "currentColor"} strokeWidth="1.8">
            <path d="M12 20s-7-4.35-9.33-8.2C.9 9.2 2.4 5.5 6 5.5c2 0 3.2 1.1 4 2.4.8-1.3 2-2.4 4-2.4 3.6 0 5.1 3.7 3.33 6.3C19 15.65 12 20 12 20Z" />
          </svg>
        </button>
      ) : null}
      {onMore ? (
        <button onClick={onMore} className="rounded-full p-2 text-[#A1A1AA] hover:bg-white/10" aria-label="More actions">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="currentColor">
            <circle cx="12" cy="5" r="1.8" />
            <circle cx="12" cy="12" r="1.8" />
            <circle cx="12" cy="19" r="1.8" />
          </svg>
        </button>
      ) : null}
    </div>
  );
}

export function Section({
  title,
  action,
  onAction,
  children,
}: {
  title: string;
  action?: string;
  onAction?: () => void;
  children: ReactNode;
}) {
  return (
    <section className="mt-7">
      <div className="mb-2 flex items-baseline justify-between px-1">
        <h2 className="text-[19px] font-bold tracking-tight text-white">{title}</h2>
        {action && onAction ? (
          <button onClick={onAction} className="text-[13px] font-semibold text-[var(--accent)] hover:opacity-80">
            {action}
          </button>
        ) : null}
      </div>
      {children}
    </section>
  );
}

export function EmptyState({
  title,
  message,
  actionLabel,
  onAction,
  children,
}: {
  title: string;
  message: string;
  actionLabel?: string;
  onAction?: () => void;
  children?: ReactNode;
}) {
  return (
    <div className="flex flex-col items-center justify-center rounded-3xl border border-white/5 bg-[#12121A] px-6 py-14 text-center">
      <div className="mb-5 flex h-24 w-24 items-center justify-center rounded-full border border-[var(--accent)]/40 bg-[var(--accent)]/15">
        <svg viewBox="0 0 24 24" width="36" height="36" fill="var(--accent)">
          <path d="M12 3v10.55A4 4 0 1 0 14 17V7h4V3h-6Z" />
        </svg>
      </div>
      <h3 className="text-lg font-bold text-white">{title}</h3>
      <p className="mt-2 max-w-sm text-sm leading-relaxed text-[#A1A1AA]">{message}</p>
      {actionLabel && onAction ? (
        <button
          onClick={onAction}
          className="mt-6 rounded-xl bg-[var(--accent)] px-5 py-2.5 text-sm font-semibold text-white shadow-[0_8px_30px_-10px_var(--accent)] transition hover:brightness-110"
        >
          {actionLabel}
        </button>
      ) : null}
      {children}
    </div>
  );
}

export function Modal({
  open,
  onClose,
  title,
  children,
  footer,
}: {
  open: boolean;
  onClose: () => void;
  title: string;
  children: ReactNode;
  footer?: ReactNode;
}) {
  useEffect(() => {
    if (!open) return;
    const handler = (event: KeyboardEvent) => {
      if (event.key === "Escape") onClose();
    };
    window.addEventListener("keydown", handler);
    return () => window.removeEventListener("keydown", handler);
  }, [open, onClose]);

  if (!open) return null;
  return (
    <div className="fixed inset-0 z-50 flex items-end justify-center bg-black/70 p-0 backdrop-blur-sm sm:items-center sm:p-6">
      <div className="absolute inset-0" onClick={onClose} />
      <div className="relative z-10 max-h-[85vh] w-full max-w-lg overflow-y-auto rounded-t-3xl border border-white/10 bg-[#12121A] p-5 shadow-2xl sm:rounded-3xl">
        <div className="mb-4 flex items-center justify-between">
          <h3 className="text-lg font-bold text-white">{title}</h3>
          <button onClick={onClose} className="rounded-full p-2 text-[#A1A1AA] hover:bg-white/10" aria-label="Close">
            <svg viewBox="0 0 24 24" width="18" height="18" fill="currentColor">
              <path d="M18.3 5.7 12 12l6.3 6.3-1.4 1.4L10.6 13.4 5.7 18.3 4.3 16.9 10.6 10.6 4.3 4.3 5.7 2.9 12 9.2l4.9-4.9z" />
            </svg>
          </button>
        </div>
        {children}
        {footer ? <div className="mt-5 flex justify-end gap-2">{footer}</div> : null}
      </div>
    </div>
  );
}

export function Prompt({
  open,
  title,
  placeholder,
  initialValue = "",
  onSubmit,
  onClose,
}: {
  open: boolean;
  title: string;
  placeholder?: string;
  initialValue?: string;
  onSubmit: (value: string) => void;
  onClose: () => void;
}) {
  const [value, setValue] = useState(initialValue);
  const inputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (open) {
      setValue(initialValue);
      window.setTimeout(() => inputRef.current?.focus(), 50);
    }
  }, [open, initialValue]);

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={title}
      footer={
        <>
          <button onClick={onClose} className="rounded-xl px-4 py-2 text-sm text-[#A1A1AA] hover:bg-white/5">
            Cancel
          </button>
          <button
            onClick={() => {
              onSubmit(value);
              onClose();
            }}
            className="rounded-xl bg-[var(--accent)] px-4 py-2 text-sm font-semibold text-white"
          >
            Save
          </button>
        </>
      }
    >
      <input
        ref={inputRef}
        value={value}
        placeholder={placeholder}
        onChange={(event) => setValue(event.target.value)}
        onKeyDown={(event) => {
          if (event.key === "Enter") {
            onSubmit(value);
            onClose();
          }
        }}
        className="w-full rounded-xl border border-white/10 bg-[#191923] px-4 py-3 text-sm text-white outline-none focus:border-[var(--accent)]"
      />
    </Modal>
  );
}

export function Stat({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-2xl bg-[#12121A] px-3 py-3 text-center">
      <p className="truncate text-[15px] font-bold text-white">{value}</p>
      <p className="text-[11px] uppercase tracking-wider text-[#A1A1AA]">{label}</p>
    </div>
  );
}
