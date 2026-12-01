'use client';

import React, { useState } from 'react';
import { motion, useReducedMotion } from 'motion/react';
import { CheckCircle2, AlertTriangle, ShieldCheck, Radio } from 'lucide-react';

type HeroPreviewState = 'safe' | 'separated' | 'recovered';

const PREVIEW_STATES: Record<
  HeroPreviewState,
  {
    pill: string;
    leftState: string;
    rightState: string;
    caseState: string;
    leftTone: 'safe' | 'signal' | 'muted';
    rightTone: 'safe' | 'signal' | 'muted';
    caseTone: 'safe' | 'signal' | 'muted';
    note: string;
  }
> = {
  safe: {
    pill: 'PROTECTION ACTIVE',
    leftState: 'In use',
    rightState: 'In charging case',
    caseState: 'With you',
    leftTone: 'safe',
    rightTone: 'safe',
    caseTone: 'safe',
    note: 'Quiet when everything is accounted for. No radar spinning.',
  },
  separated: {
    pill: 'RIGHT EARBUD · AT RISK',
    leftState: 'In use',
    rightState: 'On study desk · 48m behind',
    caseState: 'In pocket',
    leftTone: 'safe',
    rightTone: 'signal',
    caseTone: 'safe',
    note: 'Actionable alert fires only as you walk away — never for 2s blips.',
  },
  recovered: {
    pill: 'HUNT MODE · VERY CLOSE',
    leftState: 'In use',
    rightState: 'Signal getting stronger',
    caseState: 'With you',
    leftTone: 'safe',
    rightTone: 'safe',
    caseTone: 'safe',
    note: 'Qualitative proximity guidance without fake meter distances.',
  },
};

export function HeroEarbudsStage() {
  const [preview, setPreview] = useState<HeroPreviewState>('safe');
  const shouldReduceMotion = useReducedMotion();
  const current = PREVIEW_STATES[preview];

  const toneClass = (tone: 'safe' | 'signal' | 'muted') => {
    if (tone === 'signal') return 'border-signal/40 bg-signal/15 text-signal';
    if (tone === 'safe') return 'border-safe/30 bg-safe/10 text-safe-bright';
    return 'border-white/10 bg-white/5 text-porcelain/70';
  };

  return (
    <div className="relative rounded-[28px] border border-porcelain-border bg-carbon p-6 sm:p-8 text-porcelain shadow-[0_24px_60px_-24px_rgba(25,24,23,0.45)] overflow-hidden">
      {/* Subtle atmospheric lighting */}
      <div
        aria-hidden
        className="pointer-events-none absolute -top-24 -right-24 h-72 w-72 rounded-full opacity-35 blur-3xl"
        style={{
          background:
            preview === 'separated'
              ? 'radial-gradient(circle, rgba(198,93,50,0.55), transparent 70%)'
              : 'radial-gradient(circle, rgba(52,211,139,0.35), transparent 70%)',
        }}
      />

      {/* Top Status & State Switcher */}
      <div className="relative z-10 flex flex-wrap items-center justify-between gap-3">
        <span
          className={`inline-flex items-center gap-2 rounded-full px-3 py-1 text-[11px] font-medium tracking-wider tabular-mono border ${
            preview === 'separated'
              ? 'border-signal/40 bg-signal/15 text-signal'
              : 'border-safe/35 bg-safe/15 text-safe-bright'
          }`}
        >
          {preview === 'separated' ? (
            <AlertTriangle className="h-3.5 w-3.5" />
          ) : preview === 'recovered' ? (
            <Radio className="h-3.5 w-3.5" />
          ) : (
            <ShieldCheck className="h-3.5 w-3.5" />
          )}
          {current.pill}
        </span>

        <div className="flex items-center gap-1 rounded-full border border-white/10 bg-white/5 p-1">
          {(
            [
              { id: 'safe', label: 'Safe' },
              { id: 'separated', label: 'Left Behind' },
              { id: 'recovered', label: 'Hunt' },
            ] as { id: HeroPreviewState; label: string }[]
          ).map((item) => (
            <button
              key={item.id}
              type="button"
              onClick={() => setPreview(item.id)}
              className={`pressable rounded-full px-3 py-1 text-xs font-medium transition-colors ${
                preview === item.id
                  ? 'bg-porcelain text-carbon'
                  : 'text-porcelain/70 hover:text-porcelain'
              }`}
            >
              {item.label}
            </button>
          ))}
        </div>
      </div>

      {/* Physical 3-Object Architectural Composition */}
      <div className="relative z-10 my-7 grid grid-cols-3 gap-3 sm:gap-4 items-center">
        {/* Left Earbud */}
        <motion.div
          animate={shouldReduceMotion ? undefined : { y: preview === 'safe' ? 0 : -4 }}
          transition={{ type: 'spring', stiffness: 280, damping: 28 }}
          className="rounded-2xl border border-white/10 bg-carbon-elevated p-4 text-center"
        >
          <svg
            viewBox="0 0 64 76"
            className="mx-auto mb-3 h-14 w-12"
            aria-hidden="true"
          >
            <circle cx="32" cy="24" r="16" fill="#F4F0E8" fillOpacity="0.92" />
            <circle cx="32" cy="24" r="6" fill="#34D38B" />
            <rect x="28" y="34" width="8" height="28" rx="4" fill="#F4F0E8" fillOpacity="0.88" />
          </svg>
          <div className="text-xs font-semibold text-porcelain">Left</div>
          <div
            className={`mt-1.5 inline-block rounded-full border px-2 py-0.5 text-[10.5px] font-medium ${toneClass(
              current.leftTone
            )}`}
          >
            {current.leftState}
          </div>
        </motion.div>

        {/* Charging Case */}
        <motion.div
          animate={shouldReduceMotion ? undefined : { scale: preview === 'safe' ? 1 : 0.98 }}
          transition={{ type: 'spring', stiffness: 300, damping: 30 }}
          className="rounded-2xl border border-white/15 bg-gradient-to-b from-white/[0.08] to-white/[0.02] p-4 text-center"
        >
          <svg
            viewBox="0 0 80 76"
            className="mx-auto mb-3 h-14 w-16"
            aria-hidden="true"
          >
            <rect
              x="10"
              y="14"
              width="60"
              height="48"
              rx="18"
              fill="#191817"
              stroke="#F4F0E8"
              strokeOpacity="0.45"
              strokeWidth="2.5"
            />
            <line
              x1="13"
              y1="32"
              x2="67"
              y2="32"
              stroke="#F4F0E8"
              strokeOpacity="0.28"
              strokeWidth="2"
            />
            <circle cx="40" cy="44" r="3.5" fill="#34D38B" />
          </svg>
          <div className="text-xs font-semibold text-porcelain">Case</div>
          <div
            className={`mt-1.5 inline-block rounded-full border px-2 py-0.5 text-[10.5px] font-medium ${toneClass(
              current.caseTone
            )}`}
          >
            {current.caseState}
          </div>
        </motion.div>

        {/* Right Earbud */}
        <motion.div
          animate={
            shouldReduceMotion
              ? undefined
              : {
                  y: preview === 'separated' ? 5 : -2,
                  scale: preview === 'recovered' ? 1.03 : 1,
                }
          }
          transition={{ type: 'spring', stiffness: 280, damping: 26 }}
          className={`rounded-2xl border p-4 text-center transition-colors ${
            preview === 'separated'
              ? 'border-signal/55 bg-signal/10'
              : 'border-white/10 bg-carbon-elevated'
          }`}
        >
          <svg
            viewBox="0 0 64 76"
            className="mx-auto mb-3 h-14 w-12"
            aria-hidden="true"
          >
            <circle
              cx="32"
              cy="24"
              r="16"
              fill={preview === 'separated' ? '#C65D32' : '#F4F0E8'}
              fillOpacity="0.95"
            />
            <circle
              cx="32"
              cy="24"
              r="6"
              fill={preview === 'separated' ? '#FAF8F3' : '#34D38B'}
            />
            <rect
              x="28"
              y="34"
              width="8"
              height="28"
              rx="4"
              fill={preview === 'separated' ? '#C65D32' : '#F4F0E8'}
              fillOpacity="0.9"
            />
          </svg>
          <div className="text-xs font-semibold text-porcelain">Right</div>
          <div
            className={`mt-1.5 inline-block rounded-full border px-2 py-0.5 text-[10.5px] font-medium ${toneClass(
              current.rightTone
            )}`}
          >
            {current.rightState}
          </div>
        </motion.div>
      </div>

      {/* Bottom Explanation Row */}
      <div className="relative z-10 flex items-center justify-between gap-3 rounded-2xl border border-white/10 bg-white/[0.04] px-4 py-3 text-xs text-porcelain/80">
        <div className="flex items-center gap-2.5">
          <CheckCircle2 className="h-4 w-4 shrink-0 text-safe-bright" />
          <span>{current.note}</span>
        </div>
        <span className="tabular-mono shrink-0 text-[11px] text-porcelain/50">
          Just now
        </span>
      </div>
    </div>
  );
}
