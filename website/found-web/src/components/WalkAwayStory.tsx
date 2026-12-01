'use client';

import React, { useState } from 'react';
import { motion, useReducedMotion } from 'motion/react';
import { BellRing, CheckCircle2, Footprints, Headphones, RotateCcw } from 'lucide-react';

const STEPS = [
  {
    step: '01',
    title: 'Earbud placed on desk',
    status: 'Quiet · Observing',
    detail:
      'You take your right earbud out while sitting at a cafe table. FOUND stays completely silent — no annoying notification while you’re still there.',
    icon: Headphones,
    tone: 'neutral',
  },
  {
    step: '02',
    title: 'You pack up and walk away',
    status: 'Motion + Displacement',
    detail:
      'Phone motion shifts from stationary to walking and moves ~45 meters away while the right earbud has not returned to its case.',
    icon: Footprints,
    tone: 'signal',
  },
  {
    step: '03',
    title: 'Contextual separation alert',
    status: '1 Actionable Notification',
    detail:
      '“Your right earbud may be left behind. Last detected near Blue Tokai Cafe.” Tap Go Back, Find It, or I’m Leaving It Here.',
    icon: BellRing,
    tone: 'signal',
  },
  {
    step: '04',
    title: 'You return & recover it',
    status: 'Safe · Memory Logged',
    detail:
      'You walk back before leaving the block, place it in the case, and FOUND silently restores Protection Active.',
    icon: CheckCircle2,
    tone: 'safe',
  },
] as const;

export function WalkAwayStory() {
  const [activeIdx, setActiveIdx] = useState(2);
  const reduceMotion = useReducedMotion();
  const active = STEPS[activeIdx];

  return (
    <div className="grid gap-8 lg:grid-cols-[1.05fr_0.95fr] items-center">
      <div className="space-y-3">
        {STEPS.map((item, idx) => {
          const Icon = item.icon;
          const isSelected = idx === activeIdx;
          return (
            <button
              key={item.step}
              type="button"
              onClick={() => setActiveIdx(idx)}
              className={`pressable w-full text-left rounded-2xl border p-4 sm:p-5 transition-colors ${
                isSelected
                  ? 'border-carbon bg-porcelain-elevated shadow-sm'
                  : 'border-porcelain-border bg-transparent hover:bg-porcelain-elevated/60'
              }`}
            >
              <div className="flex items-start gap-4">
                <span
                  className={`tabular-mono mt-0.5 inline-flex h-8 w-8 shrink-0 items-center justify-center rounded-full text-xs font-semibold ${
                    isSelected
                      ? item.tone === 'safe'
                        ? 'bg-safe text-white'
                        : 'bg-signal text-white'
                      : 'bg-porcelain-border/70 text-carbon-muted'
                  }`}
                >
                  {item.step}
                </span>
                <div className="min-w-0 flex-1">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="font-semibold text-carbon flex items-center gap-2">
                      <Icon className="h-4 w-4 text-carbon-muted" />
                      {item.title}
                    </span>
                    <span className="tabular-mono text-[11px] uppercase tracking-wider text-carbon-muted">
                      {item.status}
                    </span>
                  </div>
                  {isSelected && (
                    <motion.p
                      initial={reduceMotion ? false : { opacity: 0, y: 4 }}
                      animate={{ opacity: 1, y: 0 }}
                      transition={{ duration: 0.2 }}
                      className="mt-2 text-sm text-carbon-muted leading-relaxed"
                    >
                      {item.detail}
                    </motion.p>
                  )}
                </div>
              </div>
            </button>
          );
        })}
      </div>

      {/* Live Visual Notification Preview */}
      <div className="rounded-[28px] border border-porcelain-border bg-carbon p-6 sm:p-8 text-porcelain">
        <div className="flex items-center justify-between text-xs text-porcelain/60 tabular-mono">
          <span>NOTIFICATION INTELLIGENCE</span>
          <span>STEP {active.step} / 04</span>
        </div>

        <motion.div
          key={active.step}
          initial={reduceMotion ? false : { opacity: 0, y: 8 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ type: 'spring', stiffness: 320, damping: 30 }}
          className="mt-6 rounded-2xl border border-white/15 bg-carbon-elevated p-5"
        >
          <div className="flex items-center justify-between text-[11px] text-porcelain/60">
            <span className="font-semibold tracking-wider text-porcelain">FOUND</span>
            <span className="tabular-mono">Just now</span>
          </div>

          {activeIdx < 2 && (
            <div className="mt-3">
              <div className="text-sm font-semibold text-porcelain">
                Silent — waiting for meaningful context
              </div>
              <p className="mt-1 text-xs text-porcelain/70 leading-relaxed">
                {activeIdx === 0
                  ? 'Bluetooth events are noisy. Sitting at your desk with one earbud out does not warrant an interruption.'
                  : 'Evaluating displacement (~45m) + walking motion + unreturned earbud before alerting.'}
              </p>
            </div>
          )}

          {activeIdx === 2 && (
            <div className="mt-3">
              <div className="text-sm font-semibold text-porcelain">
                Your right earbud may be left behind
              </div>
              <p className="mt-1 text-xs text-porcelain/75 leading-relaxed">
                It was last detected near Blue Tokai Cafe and isn&apos;t in its charging case.
              </p>
              <div className="mt-4 flex flex-wrap gap-2">
                <span className="rounded-lg bg-signal px-3 py-1.5 text-xs font-medium text-white">
                  Go back
                </span>
                <span className="rounded-lg bg-white/10 px-3 py-1.5 text-xs font-medium text-porcelain">
                  Find it
                </span>
                <span className="rounded-lg bg-white/10 px-3 py-1.5 text-xs font-medium text-porcelain/80">
                  I&apos;m leaving it here
                </span>
              </div>
            </div>
          )}

          {activeIdx === 3 && (
            <div className="mt-3">
              <div className="text-sm font-semibold text-safe-bright">
                Your right earbud is back
              </div>
              <p className="mt-1 text-xs text-porcelain/75 leading-relaxed">
                Accounted for inside charging case. Protection restored automatically.
              </p>
            </div>
          )}
        </motion.div>

        <div className="mt-5 flex items-center justify-between text-xs text-porcelain/60">
          <span>Debounced · Cooldown protected · Zero spam</span>
          <button
            type="button"
            onClick={() => setActiveIdx((prev) => (prev + 1) % STEPS.length)}
            className="pressable inline-flex items-center gap-1.5 text-porcelain hover:text-signal"
          >
            <RotateCcw className="h-3.5 w-3.5" />
            Next step
          </button>
        </div>
      </div>
    </div>
  );
}
