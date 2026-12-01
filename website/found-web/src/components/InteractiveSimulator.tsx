'use client';

import React, { useMemo, useState } from 'react';
import { motion, useReducedMotion } from 'motion/react';
import {
  AlertTriangle,
  CheckCircle2,
  Clock,
  History,
  MapPin,
  Radio,
  Search,
  Shield,
  ShieldCheck,
  WifiOff,
} from 'lucide-react';
import { evaluateCustodyWorld } from '@/lib/custodyEngine';
import { SCENARIOS } from '@/lib/scenarios';
import { AppTab, FindTarget, PartId, TimelineEvent, WorldSimulationState } from '@/lib/types';

const SIM_PRESETS = [
  { id: 'scenario-a', label: 'All Safe' },
  { id: 'scenario-b', label: 'Earbud Left Behind' },
  { id: 'scenario-c', label: 'Case Separated' },
  { id: 'scenario-j', label: 'Searching (Hunt)' },
  { id: 'scenario-i', label: 'Unreachable / Offline' },
];

export function InteractiveSimulator() {
  const initialScenario = SCENARIOS.find((s) => s.id === 'scenario-a') ?? SCENARIOS[0];
  const [selectedPresetId, setSelectedPresetId] = useState<string>(initialScenario.id);
  const [world, setWorld] = useState<WorldSimulationState>(() =>
    structuredClone(initialScenario.state)
  );
  const [timeline, setTimeline] = useState<TimelineEvent[]>(() =>
    structuredClone(initialScenario.timeline)
  );
  const [tab, setTab] = useState<AppTab>('protect');
  const [findTarget, setFindTarget] = useState<FindTarget | null>(null);
  const [recoveredBanner, setRecoveredBanner] = useState(false);

  const reduceMotion = useReducedMotion();
  const evaluation = useMemo(() => evaluateCustodyWorld(world), [world]);

  const selectPreset = (presetId: string) => {
    const found = SCENARIOS.find((s) => s.id === presetId) ?? SCENARIOS[0];
    setSelectedPresetId(found.id);
    setWorld(structuredClone(found.state));
    setTimeline(structuredClone(found.timeline));
    setTab(found.initialTab ?? 'protect');
    setFindTarget(found.initialFindTarget ?? null);
    setRecoveredBanner(false);
  };

  const handleLeaveHere = (partId: PartId) => {
    setWorld((prev) => ({
      ...prev,
      parts: {
        ...prev.parts,
        [partId]: {
          ...prev.parts[partId],
          suppression: 'keeping_here',
        },
      },
    }));
    setTimeline((prev) => [
      {
        id: `sim-${Date.now()}`,
        time: 'Just now',
        place: world.parts[partId].lastSeenPlace,
        part: partId,
        kind: 'suppressed',
        title: `Intentional separation set for ${evaluation.parts[partId].label}`,
        detail: 'Temporary 4-hour exception saved. Alerts silenced without blind spots.',
      },
      ...prev,
    ]);
  };

  const handleMarkRecovered = () => {
    setWorld((prev) => ({
      ...prev,
      ownerMotion: 'stationary',
      separationMeters: 0,
      huntProximity: 96,
      parts: {
        left: { ...prev.parts.left, placement: 'in_ear', suppression: 'none', minutesAgo: 0 },
        right: { ...prev.parts.right, placement: 'in_case', suppression: 'none', minutesAgo: 0 },
        case: { ...prev.parts.case, placement: 'with_user_pocket', suppression: 'none', minutesAgo: 0 },
      },
    }));
    setTimeline((prev) => [
      {
        id: `rec-${Date.now()}`,
        time: 'Just now',
        place: world.ownerPlace,
        part: 'everything',
        kind: 'recovered',
        title: 'Recovered · Protection restored',
        detail: 'All three objects confirmed back with you.',
      },
      ...prev,
    ]);
    setFindTarget(null);
    setTab('protect');
    setRecoveredBanner(true);
  };

  const riskAccent =
    evaluation.overallRisk === 'SAFE'
      ? 'text-safe-bright border-safe/35 bg-safe/15'
      : evaluation.overallRisk === 'AT_RISK'
        ? 'text-signal border-signal/40 bg-signal/15'
        : 'text-red-400 border-red-400/35 bg-red-500/15';

  return (
    <div className="grid gap-8 lg:grid-cols-[0.95fr_1.05fr] items-start">
      {/* Controls & Engine Explanation */}
      <div className="space-y-6">
        <div>
          <span className="tabular-mono text-xs uppercase tracking-widest text-signal font-medium">
            Interactive Product Demo
          </span>
          <h3 className="font-display mt-2 text-3xl sm:text-4xl text-carbon">
            Test FOUND&apos;s custody engine across real life.
          </h3>
          <p className="mt-3 text-sm sm:text-base text-carbon-muted leading-relaxed">
            Switch scenarios below to see how FOUND separates Left, Right, and Case states, avoids
            notification spam, and degrades gracefully when a live Bluetooth signal disappears.
          </p>
        </div>

        {/* Scenario State Selector */}
        <div className="flex flex-wrap gap-2">
          {SIM_PRESETS.map((preset) => {
            const active = selectedPresetId === preset.id && !recoveredBanner;
            return (
              <button
                key={preset.id}
                type="button"
                onClick={() => selectPreset(preset.id)}
                className={`pressable rounded-full px-4 py-2 text-xs font-semibold border ${
                  active
                    ? 'bg-carbon text-porcelain border-carbon'
                    : 'bg-porcelain-elevated text-carbon border-porcelain-border hover:border-carbon/40'
                }`}
              >
                {preset.label}
              </button>
            );
          })}
          <button
            type="button"
            onClick={handleMarkRecovered}
            className={`pressable rounded-full px-4 py-2 text-xs font-semibold border ${
              recoveredBanner
                ? 'bg-safe text-white border-safe'
                : 'bg-porcelain-elevated text-carbon border-porcelain-border hover:border-safe/60'
            }`}
          >
            Recovered
          </button>
        </div>

        {/* Live Notification Decision Card */}
        <div className="rounded-2xl border border-porcelain-border bg-porcelain-elevated p-5">
          <div className="flex items-center justify-between gap-2">
            <span className="tabular-mono text-[11px] uppercase tracking-wider text-carbon-muted">
              Notification Engine Output
            </span>
            <span className="tabular-mono rounded-full bg-porcelain px-2.5 py-0.5 text-[11px] font-medium text-carbon border border-porcelain-border">
              Risk Score: {evaluation.notification.riskScore}/100
            </span>
          </div>

          <div className="mt-3 text-base font-semibold text-carbon">
            {evaluation.notification.title}
          </div>
          <p className="mt-1 text-sm text-carbon-muted">{evaluation.notification.body}</p>

          <ul className="mt-3 space-y-1.5 border-t border-porcelain-border pt-3 text-xs text-carbon-muted">
            {evaluation.notification.reasoning.slice(0, 3).map((line, i) => (
              <li key={i} className="flex items-start gap-2">
                <span className="mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full bg-signal" />
                <span>{line}</span>
              </li>
            ))}
          </ul>
        </div>
      </div>

      {/* Tactile Phone Simulator */}
      <div className="mx-auto w-full max-w-[390px] rounded-[36px] border border-carbon/20 bg-carbon p-3 shadow-[0_28px_70px_-24px_rgba(25,24,23,0.45)]">
        <div className="flex h-[620px] flex-col overflow-hidden rounded-[28px] bg-[#141312] text-porcelain border border-white/10">
          {/* App Top Bar */}
          <div className="flex items-center justify-between border-b border-white/10 px-4 py-3">
            <div className="flex items-center gap-2 rounded-full bg-white/5 px-3 py-1 text-xs font-medium">
              <span className="h-2 w-2 rounded-full bg-safe-bright" />
              <span>{world.deviceName}</span>
            </div>
            <span className="tabular-mono text-[11px] text-porcelain/60">
              {world.sensitivity} · L{world.capabilityTier}
            </span>
          </div>

          {/* Scrollable Body */}
          <div className="flex-1 overflow-y-auto p-4 space-y-3">
            {tab === 'protect' && (
              <motion.div
                key={`protect-${selectedPresetId}-${recoveredBanner}`}
                initial={reduceMotion ? false : { opacity: 0, y: 6 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ duration: 0.18 }}
                className="space-y-3"
              >
                <div className="rounded-2xl border border-white/10 bg-[#1D1B1A] p-4">
                  <span
                    className={`inline-flex items-center gap-1.5 rounded-full border px-2.5 py-0.5 text-[10.5px] font-medium tabular-mono ${riskAccent}`}
                  >
                    {evaluation.overallRisk === 'SAFE' ? (
                      <ShieldCheck className="h-3 w-3" />
                    ) : (
                      <AlertTriangle className="h-3 w-3" />
                    )}
                    {evaluation.overallRisk === 'SAFE'
                      ? 'PROTECTION ACTIVE'
                      : evaluation.overallRisk === 'AT_RISK'
                        ? 'AT RISK'
                        : 'UNREACHABLE'}
                  </span>
                  <div className="mt-3 text-lg font-bold tracking-tight text-porcelain">
                    {evaluation.heroTitle}
                  </div>
                  <div className="mt-1 text-xs text-porcelain/70">{evaluation.heroSubtitle}</div>
                  <div className="mt-2 text-[11px] text-porcelain/50">{evaluation.heroFooter}</div>
                </div>

                {evaluation.primaryAtRiskPart && (
                  <div className="rounded-2xl border border-signal/40 bg-signal/15 p-3.5 space-y-2.5">
                    <div className="text-xs font-semibold text-porcelain">
                      {evaluation.parts[evaluation.primaryAtRiskPart].label} ·{' '}
                      {evaluation.parts[evaluation.primaryAtRiskPart].lastSeenPlace}
                    </div>
                    <div className="flex gap-2">
                      <button
                        type="button"
                        onClick={() => {
                          const p = evaluation.primaryAtRiskPart;
                          setFindTarget(p ?? 'everything');
                          setTab('find');
                        }}
                        className="pressable flex-1 rounded-xl bg-signal py-2 text-xs font-semibold text-white"
                      >
                        Find it
                      </button>
                      <button
                        type="button"
                        onClick={() =>
                          evaluation.primaryAtRiskPart &&
                          handleLeaveHere(evaluation.primaryAtRiskPart)
                        }
                        className="pressable flex-1 rounded-xl border border-white/15 bg-white/5 py-2 text-xs font-medium text-porcelain"
                      >
                        I&apos;m leaving it here
                      </button>
                    </div>
                  </div>
                )}

                {/* 3 Independent Objects */}
                {(['left', 'right', 'case'] as PartId[]).map((id) => {
                  const p = evaluation.parts[id];
                  const pillColor =
                    p.risk === 'SAFE'
                      ? 'text-safe-bright bg-safe/15'
                      : p.risk === 'AT_RISK'
                        ? 'text-signal bg-signal/15'
                        : 'text-red-400 bg-red-500/15';
                  return (
                    <button
                      key={id}
                      type="button"
                      onClick={() => {
                        setFindTarget(id);
                        setTab('find');
                      }}
                      className="pressable w-full rounded-2xl border border-white/10 bg-[#1D1B1A] p-3.5 text-left flex items-center justify-between gap-3"
                    >
                      <div>
                        <div className="text-xs font-semibold text-porcelain">{p.label}</div>
                        <div className="mt-0.5 text-[11px] text-porcelain/65">
                          {p.custodyHeadline} · {p.confidence}
                        </div>
                        <div className="tabular-mono mt-0.5 text-[10.5px] text-porcelain/45">
                          {p.lastSeenPlace} · {p.lastSeenTime}
                        </div>
                      </div>
                      <span className={`rounded-full px-2.5 py-1 text-[10.5px] font-medium ${pillColor}`}>
                        {p.risk === 'SAFE' ? 'Safe' : p.risk === 'AT_RISK' ? 'At risk' : 'Lost'}
                      </span>
                    </button>
                  );
                })}
              </motion.div>
            )}

            {tab === 'find' && (
              <div className="space-y-3">
                {!findTarget ? (
                  <>
                    <div className="text-sm font-semibold text-porcelain">
                      What are you looking for?
                    </div>
                    {(['left', 'right', 'case', 'everything'] as FindTarget[]).map((target) => (
                      <button
                        key={target}
                        type="button"
                        onClick={() => setFindTarget(target)}
                        className="pressable w-full rounded-2xl border border-white/10 bg-[#1D1B1A] p-3.5 text-left flex items-center justify-between"
                      >
                        <span className="text-xs font-semibold capitalize text-porcelain">
                          {target === 'everything'
                            ? 'Everything'
                            : target === 'case'
                              ? 'Charging case'
                              : `${target} earbud`}
                        </span>
                        <span className="text-[11px] text-porcelain/60">Select →</span>
                      </button>
                    ))}
                  </>
                ) : (
                  <div className="space-y-3">
                    <button
                      type="button"
                      onClick={() => setFindTarget(null)}
                      className="text-xs text-porcelain/65 hover:text-porcelain"
                    >
                      ← Choose another object
                    </button>

                    {(() => {
                      const targetPart =
                        findTarget === 'everything'
                          ? evaluation.parts[evaluation.primaryAtRiskPart ?? 'right']
                          : evaluation.parts[findTarget];

                      if (targetPart.isDetectable) {
                        return (
                          <div className="rounded-2xl border border-sky-400/30 bg-[#1D1B1A] p-4 space-y-3 text-center">
                            <span className="tabular-mono inline-flex items-center gap-1.5 rounded-full bg-sky-400/15 px-3 py-1 text-[10.5px] text-sky-300">
                              <Radio className="h-3 w-3" />
                              HUNT MODE · {targetPart.signalTier.toUpperCase()}
                            </span>
                            <div className="mx-auto flex h-24 w-24 items-center justify-center rounded-full border-2 border-sky-400/60 bg-sky-400/10 text-xs font-semibold">
                              {targetPart.signalTier}
                            </div>
                            <div className="text-xs font-medium text-porcelain">
                              {world.huntProximity >= world.previousHuntProximity
                                ? 'Signal getting stronger — keep moving this way.'
                                : 'Signal weakened — step back a few paces.'}
                            </div>
                            <p className="text-[11px] text-porcelain/55">
                              No fake meter numbers. Check pockets, bags, or cushion folds.
                            </p>
                          </div>
                        );
                      }

                      return (
                        <div className="rounded-2xl border border-signal/35 bg-[#1D1B1A] p-4 space-y-2.5">
                          <span className="tabular-mono inline-flex items-center gap-1.5 rounded-full bg-signal/15 px-2.5 py-0.5 text-[10.5px] text-signal">
                            <WifiOff className="h-3 w-3" />
                            UNREACHABLE · LAST KNOWN
                          </span>
                          <div className="text-sm font-semibold text-porcelain">
                            We can&apos;t reach {targetPart.label.toLowerCase()} right now
                          </div>
                          <div className="flex items-center gap-1.5 text-xs text-porcelain/75">
                            <MapPin className="h-3.5 w-3.5 text-signal" />
                            Last detected near {targetPart.lastSeenPlace} ·{' '}
                            <span className="tabular-mono">{targetPart.lastSeenTime}</span>
                          </div>
                          <div className="pt-2 border-t border-white/10 space-y-1.5">
                            {evaluation.adaptiveChecklist.slice(0, 3).map((item) => (
                              <div key={item} className="text-[11px] text-porcelain/70">
                                • {item}
                              </div>
                            ))}
                          </div>
                        </div>
                      );
                    })()}

                    <button
                      type="button"
                      onClick={handleMarkRecovered}
                      className="pressable w-full rounded-xl bg-safe py-2.5 text-xs font-semibold text-white"
                    >
                      Mark recovered
                    </button>
                  </div>
                )}
              </div>
            )}

            {tab === 'history' && (
              <div className="space-y-2.5">
                <div className="text-sm font-semibold text-porcelain">Recent Memory Timeline</div>
                {timeline.map((ev) => (
                  <div
                    key={ev.id}
                    className="rounded-2xl border border-white/10 bg-[#1D1B1A] p-3 space-y-1"
                  >
                    <div className="flex items-center justify-between text-[10.5px] text-porcelain/55 tabular-mono">
                      <span className="inline-flex items-center gap-1">
                        <Clock className="h-3 w-3" />
                        {ev.time}
                      </span>
                      <span>{ev.place}</span>
                    </div>
                    <div className="text-xs font-semibold text-porcelain">{ev.title}</div>
                    <div className="text-[11px] text-porcelain/65">{ev.detail}</div>
                  </div>
                ))}
              </div>
            )}
          </div>

          {/* 3-Tab Bottom Navigation */}
          <div className="grid grid-cols-3 border-t border-white/10 bg-[#191817] px-2 py-2">
            {(
              [
                { id: 'protect', label: 'Protect', Icon: Shield },
                { id: 'find', label: 'Find', Icon: Search },
                { id: 'history', label: 'History', Icon: History },
              ] as { id: AppTab; label: string; Icon: React.ComponentType<{ className?: string }> }[]
            ).map(({ id, label, Icon }) => (
              <button
                key={id}
                type="button"
                onClick={() => setTab(id)}
                className={`pressable flex flex-col items-center gap-1 rounded-xl py-1.5 text-[11px] font-medium ${
                  tab === id ? 'text-signal' : 'text-porcelain/55 hover:text-porcelain'
                }`}
              >
                <Icon className="h-4 w-4" />
                {label}
              </button>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
