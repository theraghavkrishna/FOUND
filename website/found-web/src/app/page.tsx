import React from 'react';
import {
  ArrowRight,
  BellOff,
  Bluetooth,
  CheckCircle2,
  Compass,
  Download,
  EyeOff,
  Headphones,
  Layers,
  Lock,
  MapPin,
  Radio,
  ShieldCheck,
  Smartphone,
} from 'lucide-react';
import { HeroEarbudsStage } from '@/components/HeroEarbudsStage';
import { WalkAwayStory } from '@/components/WalkAwayStory';
import { InteractiveSimulator } from '@/components/InteractiveSimulator';
import { ApkDownloadSection } from '@/components/ApkDownloadSection';

const PROBLEM_CARDS = [
  {
    title: 'Put one down for a second',
    body: 'You take out the right earbud to order coffee or talk to someone at your desk.',
  },
  {
    title: 'Walk out wearing only one',
    body: 'Music keeps playing in your left ear, so nothing feels missing while you leave.',
  },
  {
    title: 'Forget the charging case',
    body: 'Closed cases stop broadcasting on most TWS models. You only notice hours later.',
  },
  {
    title: 'Realize 20 minutes too late',
    body: 'Generic Bluetooth trackers only say “Disconnected” — never which piece or where.',
  },
];

const FEATURE_CARDS = [
  {
    icon: ShieldCheck,
    tag: 'Prevention',
    title: 'Never leave them behind',
    body: 'Evaluates motion, displacement, and case return instead of screaming on every 2-second Bluetooth drop.',
  },
  {
    icon: MapPin,
    tag: 'Memory',
    title: 'Remember where they were',
    body: 'Every meaningful transition creates a local memory with time, place, and honest confidence level.',
  },
  {
    icon: Radio,
    tag: 'Hunt Mode',
    title: 'Find them nearby',
    body: 'Smoothed live signal trend tells you when you are getting closer — never fake meter numbers or compass arrows.',
  },
  {
    icon: Layers,
    tag: '3 Objects',
    title: 'Find the missing piece',
    body: 'Left earbud, Right earbud, and Charging case are tracked as three independent physical objects.',
  },
];

const CAPABILITY_LEVELS = [
  {
    level: 'Level 1',
    name: 'Memory',
    compatibility: 'Universal (all Bluetooth earbuds)',
    delivers: 'Last detected time, phone location, connection history, walk-away inference, detective checklist.',
  },
  {
    level: 'Level 2',
    name: 'Proximity',
    compatibility: 'BLE-advertising earbuds',
    delivers: 'Nearby signal detection and qualitative proximity bands (Weak, Moderate, Strong, Very close).',
  },
  {
    level: 'Level 3',
    name: 'Live Hunt',
    compatibility: 'Continuous BLE broadcasters',
    delivers: 'Real-time smoothed signal trend guidance while searching rooms, pockets, or bags.',
  },
  {
    level: 'Level 4',
    name: 'Ring',
    compatibility: 'Hardware-dependent',
    delivers: 'Safe locator chime only when supported and never while worn inside your ear.',
  },
];

const FAQS = [
  {
    q: 'Does FOUND work with all earbuds?',
    a: 'Yes at Level 1 (Memory & Walk-Away Detection) for standard Bluetooth TWS earbuds. Live BLE proximity and Hunt Mode activate automatically when your specific earbud model exposes BLE advertisements.',
  },
  {
    q: 'Does it require internet?',
    a: 'No. All Bluetooth monitoring, risk evaluation, location memory, Hunt Mode, and event history work completely offline on your phone.',
  },
  {
    q: 'Can it locate earbuds with GPS?',
    a: 'Earbuds do not have GPS chips. FOUND records your phone’s location when an earbud is detected or disconnected, and honestly labels it as your last confirmed detection.',
  },
  {
    q: 'Does it work when earbuds are inside a closed case?',
    a: 'Most charging cases stop broadcasting Bluetooth once the lid closes. FOUND never fakes live tracking for a closed case — it uses transition heuristics and last-known co-location memory.',
  },
  {
    q: 'Can it ring my earbuds?',
    a: 'Only on supported devices and only when safe (not actively worn in your ear). FOUND never pretends every earbud supports per-bud ringing.',
  },
  {
    q: 'Does it run in the background without spamming me?',
    a: 'Yes. FOUND uses a lightweight Foreground Service with debouncing, hysteresis, cooldowns, and one-tap “I’m leaving it here” exceptions so it stays silent until separation risk is real.',
  },
  {
    q: 'What Android versions are supported?',
    a: 'Android 8.0 (API 26) through Android 15 (API 35).',
  },
  {
    q: 'Is it free and private?',
    a: 'Yes. Free, no account required, no ad SDKs, and all memories stay in local Room storage on your device.',
  },
];

export default function HomePage() {
  return (
    <div className="min-h-screen bg-porcelain text-carbon">
      {/* Translucent Sticky Header */}
      <header className="sticky top-0 z-40 border-b border-porcelain-border/80 bg-porcelain/80 backdrop-blur-xl">
        <div className="mx-auto flex max-w-6xl items-center justify-between px-5 sm:px-8 py-3.5">
          <a href="#" className="flex items-center gap-2.5 font-bold tracking-wider text-sm">
            <span className="inline-flex h-7 w-7 items-center justify-center rounded-lg bg-carbon text-porcelain text-xs">
              F
            </span>
            <span>FOUND</span>
          </a>

          <nav className="hidden md:flex items-center gap-7 text-xs font-medium text-carbon-muted">
            <a href="#problem" className="hover:text-carbon transition-colors">Problem</a>
            <a href="#solution" className="hover:text-carbon transition-colors">How it works</a>
            <a href="#simulator" className="hover:text-carbon transition-colors">Interactive Demo</a>
            <a href="#privacy" className="hover:text-carbon transition-colors">Privacy</a>
            <a href="#faq" className="hover:text-carbon transition-colors">FAQ</a>
          </nav>

          <a
            href="#download"
            className="pressable inline-flex items-center gap-2 rounded-full bg-signal px-4 py-2 text-xs font-semibold text-white hover:bg-signal-hover"
          >
            <Download className="h-3.5 w-3.5" />
            Download APK
          </a>
        </div>
      </header>

      <main className="mx-auto max-w-6xl px-5 sm:px-8">
        {/* 1. HERO */}
        <section className="pt-12 pb-20 sm:pt-20 sm:pb-28">
          <div className="grid gap-12 lg:grid-cols-[1.05fr_0.95fr] items-center">
            <div>
              <span className="tabular-mono inline-flex items-center gap-2 rounded-full border border-porcelain-border bg-porcelain-elevated px-3.5 py-1 text-[11px] font-medium uppercase tracking-widest text-carbon-muted">
                <Headphones className="h-3.5 w-3.5 text-signal" />
                FOUND · Personal Audio Protection
              </span>

              <h1 className="font-display mt-5 text-5xl sm:text-6xl lg:text-[68px] text-carbon">
                Your earbuds shouldn&apos;t{' '}
                <span className="italic text-signal">disappear.</span>
              </h1>

              <p className="mt-5 max-w-xl text-lg sm:text-xl font-medium text-carbon">
                FOUND remembers. FOUND protects. FOUND helps you find.
              </p>

              <p className="mt-3 max-w-xl text-base text-carbon-muted leading-relaxed">
                Get alerted before you leave a single earbud or charging case behind. Remember where
                each piece was last detected. Find it without fake radar promises.
              </p>

              <div className="mt-8 flex flex-wrap items-center gap-4">
                <a
                  href="#download"
                  className="pressable pressable-lift inline-flex items-center gap-2.5 rounded-2xl bg-signal px-6 py-4 text-sm font-semibold text-white shadow-lg shadow-signal/20 hover:bg-signal-hover"
                >
                  <Download className="h-4 w-4" />
                  Download FOUND for Android
                </a>
                <a
                  href="#simulator"
                  className="pressable inline-flex items-center gap-2 rounded-2xl border border-porcelain-border bg-porcelain-elevated px-5 py-4 text-sm font-semibold text-carbon hover:border-carbon/40"
                >
                  Try interactive demo
                  <ArrowRight className="h-4 w-4" />
                </a>
              </div>

              <div className="mt-5 flex flex-wrap items-center gap-4 text-xs text-carbon-muted tabular-mono">
                <span>Android APK</span>
                <span>·</span>
                <span>Free</span>
                <span>·</span>
                <span>Privacy-first &amp; offline</span>
              </div>
            </div>

            <HeroEarbudsStage />
          </div>
        </section>

        {/* 2. THE PROBLEM */}
        <section id="problem" className="scroll-mt-24 border-t border-porcelain-border py-20">
          <div className="max-w-2xl">
            <span className="tabular-mono text-xs uppercase tracking-widest text-signal font-medium">
              The Problem
            </span>
            <h2 className="font-display mt-3 text-4xl sm:text-5xl text-carbon">
              You don&apos;t lose your earbuds all at once.
            </h2>
            <p className="mt-3 text-base text-carbon-muted leading-relaxed">
              Earbuds aren&apos;t one object. Losses happen quietly in fragments — one bud on a desk,
              the case in a jacket, the other bud still playing in your ear.
            </p>
          </div>

          <div className="mt-10 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            {PROBLEM_CARDS.map((card, i) => (
              <div
                key={card.title}
                className="rounded-2xl border border-porcelain-border bg-porcelain-elevated p-6"
              >
                <span className="tabular-mono text-xs font-semibold text-signal">
                  0{i + 1}
                </span>
                <h3 className="mt-3 text-base font-semibold text-carbon">{card.title}</h3>
                <p className="mt-2 text-sm text-carbon-muted leading-relaxed">{card.body}</p>
              </div>
            ))}
          </div>
        </section>

        {/* 3. THE SOLUTION SEQUENCE */}
        <section id="solution" className="scroll-mt-24 border-t border-porcelain-border py-20">
          <div className="mb-10 max-w-2xl">
            <span className="tabular-mono text-xs uppercase tracking-widest text-signal font-medium">
              Protect → Remember → Find
            </span>
            <h2 className="font-display mt-3 text-4xl sm:text-5xl text-carbon">
              Protection before panic.
            </h2>
            <p className="mt-3 text-base text-carbon-muted leading-relaxed">
              FOUND interprets context — motion, duration, case return, and intentional exceptions —
              so it intervenes only at the moment intervention actually helps.
            </p>
          </div>

          <WalkAwayStory />
        </section>

        {/* 4. FEATURE STORYTELLING */}
        <section className="border-t border-porcelain-border py-20">
          <div className="grid gap-5 sm:grid-cols-2">
            {FEATURE_CARDS.map(({ icon: Icon, tag, title, body }) => (
              <div
                key={title}
                className="rounded-[24px] border border-porcelain-border bg-porcelain-elevated p-7"
              >
                <div className="flex items-center justify-between">
                  <span className="tabular-mono text-xs uppercase tracking-wider text-signal font-medium">
                    {tag}
                  </span>
                  <Icon className="h-5 w-5 text-carbon-muted" />
                </div>
                <h3 className="mt-4 text-xl font-semibold text-carbon tracking-tight">{title}</h3>
                <p className="mt-2 text-sm text-carbon-muted leading-relaxed">{body}</p>
              </div>
            ))}
          </div>
        </section>

        {/* 5. INTERACTIVE PRODUCT DEMONSTRATION */}
        <section id="simulator" className="scroll-mt-24 border-t border-porcelain-border py-20">
          <InteractiveSimulator />
        </section>

        {/* 6. HONEST CAPABILITY LADDER */}
        <section className="border-t border-porcelain-border py-20">
          <div className="max-w-2xl">
            <span className="tabular-mono text-xs uppercase tracking-widest text-signal font-medium">
              Honest Hardware Engineering
            </span>
            <h2 className="font-display mt-3 text-4xl sm:text-5xl text-carbon">
              One product. Capabilities that adapt to your hardware.
            </h2>
            <p className="mt-3 text-base text-carbon-muted leading-relaxed">
              FOUND never pretends generic TWS earbuds behave like AirPods. Every paired device is
              profiled transparently into what Android and your earbuds actually expose.
            </p>
          </div>

          <div className="mt-10 overflow-hidden rounded-2xl border border-porcelain-border bg-porcelain-elevated">
            <div className="grid grid-cols-1 divide-y divide-porcelain-border">
              {CAPABILITY_LEVELS.map((row) => (
                <div
                  key={row.level}
                  className="grid gap-3 p-5 sm:grid-cols-[150px_220px_1fr] sm:items-center"
                >
                  <div className="tabular-mono text-xs font-semibold text-signal">
                    {row.level} · {row.name}
                  </div>
                  <div className="text-xs font-medium text-carbon">{row.compatibility}</div>
                  <div className="text-sm text-carbon-muted">{row.delivers}</div>
                </div>
              ))}
            </div>
          </div>
        </section>

        {/* 7. PRIVACY */}
        <section id="privacy" className="scroll-mt-24 border-t border-porcelain-border py-20">
          <div className="grid gap-8 lg:grid-cols-[0.9fr_1.1fr] items-center">
            <div>
              <span className="tabular-mono text-xs uppercase tracking-widest text-safe font-medium">
                Privacy Architecture
              </span>
              <h2 className="font-display mt-3 text-4xl sm:text-5xl text-carbon">
                Your belongings. Your data.
              </h2>
              <p className="mt-3 text-base text-carbon-muted leading-relaxed">
                FOUND handles Bluetooth presence and phone location memories. So local-first privacy
                isn&apos;t marketing copy — it&apos;s how the database is built.
              </p>
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              {[
                { icon: Smartphone, title: 'Local-first storage', desc: 'Room & DataStore keep all history on your phone.' },
                { icon: EyeOff, title: 'No account required', desc: 'Zero sign-up walls or cloud tracking.' },
                { icon: Lock, title: 'Zero ad SDKs', desc: 'No analytics brokers or location selling.' },
                { icon: BellOff, title: 'Delete anytime', desc: 'One-tap wipe of your entire event history.' },
              ].map(({ icon: Icon, title, desc }) => (
                <div
                  key={title}
                  className="rounded-2xl border border-porcelain-border bg-porcelain-elevated p-5"
                >
                  <Icon className="h-5 w-5 text-safe" />
                  <h3 className="mt-3 text-sm font-semibold text-carbon">{title}</h3>
                  <p className="mt-1 text-xs text-carbon-muted leading-relaxed">{desc}</p>
                </div>
              ))}
            </div>
          </div>
        </section>

        {/* 8. DOWNLOAD APK */}
        <div className="py-10">
          <ApkDownloadSection />
        </div>

        {/* 9. FAQ */}
        <section id="faq" className="scroll-mt-24 border-t border-porcelain-border py-20">
          <div className="max-w-2xl">
            <span className="tabular-mono text-xs uppercase tracking-widest text-signal font-medium">
              Honest Answers
            </span>
            <h2 className="font-display mt-3 text-4xl sm:text-5xl text-carbon">
              Frequently asked questions.
            </h2>
          </div>

          <div className="mt-10 grid gap-4 md:grid-cols-2">
            {FAQS.map((item) => (
              <div
                key={item.q}
                className="rounded-2xl border border-porcelain-border bg-porcelain-elevated p-6"
              >
                <h3 className="text-base font-semibold text-carbon">{item.q}</h3>
                <p className="mt-2 text-sm text-carbon-muted leading-relaxed">{item.a}</p>
              </div>
            ))}
          </div>
        </section>
      </main>

      <footer className="border-t border-porcelain-border bg-porcelain-elevated/60 py-10">
        <div className="mx-auto flex max-w-6xl flex-col sm:flex-row items-start sm:items-center justify-between gap-4 px-5 sm:px-8 text-xs text-carbon-muted">
          <div>
            <span className="font-bold tracking-wider text-carbon">FOUND</span> · Protect. Remember. Find.
          </div>
          <div className="flex flex-wrap items-center gap-5">
            <span className="inline-flex items-center gap-1.5">
              <Bluetooth className="h-3.5 w-3.5 text-signal" /> Native Kotlin + Jetpack Compose
            </span>
            <span className="inline-flex items-center gap-1.5">
              <Compass className="h-3.5 w-3.5 text-safe" /> Built for Android 8–15
            </span>
            <span className="inline-flex items-center gap-1.5">
              <CheckCircle2 className="h-3.5 w-3.5 text-safe" /> MIT Licensed
            </span>
          </div>
        </div>
      </footer>
    </div>
  );
}
