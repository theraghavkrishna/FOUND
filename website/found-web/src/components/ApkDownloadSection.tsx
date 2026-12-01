'use client';

import React, { useState } from 'react';
import { Check, Copy, Download, ShieldCheck, Smartphone } from 'lucide-react';
import releaseInfo from '@/lib/releaseInfo.json';

export function ApkDownloadSection() {
  const [copied, setCopied] = useState(false);

  const handleCopyChecksum = async () => {
    try {
      await navigator.clipboard.writeText(releaseInfo.sha256);
      setCopied(true);
      setTimeout(() => setCopied(false), 1800);
    } catch {
      // Clipboard blocked in non-HTTPS contexts
    }
  };

  return (
    <section id="download" className="scroll-mt-24">
      <div className="rounded-[32px] border border-porcelain-border bg-carbon p-8 sm:p-12 text-porcelain">
        <div className="grid gap-10 lg:grid-cols-[1.1fr_0.9fr] items-start">
          <div>
            <span className="tabular-mono text-xs uppercase tracking-widest text-signal font-medium">
              Native Android APK
            </span>
            <h2 className="font-display mt-3 text-4xl sm:text-5xl text-porcelain">
              Meet FOUND on your phone.
            </h2>
            <p className="mt-4 max-w-xl text-base text-porcelain/75 leading-relaxed">
              No account. No cloud dependency. No advertising SDK. Download the APK directly,
              verify its SHA-256 checksum, and run the built-in Hardware Reality Lab on your own
              earbuds.
            </p>

            <div className="mt-7 flex flex-wrap items-center gap-4">
              <a
                href={releaseInfo.apkPath}
                download={releaseInfo.apkFileName}
                className="pressable pressable-lift inline-flex items-center gap-2.5 rounded-2xl bg-signal px-6 py-4 text-sm font-semibold text-white shadow-lg shadow-signal/25 hover:bg-signal-hover"
              >
                <Download className="h-4 w-4" />
                Download Android APK ({releaseInfo.version})
              </a>
              <span className="tabular-mono text-xs text-porcelain/65">
                {releaseInfo.fileSizeMb} · Free · {releaseInfo.minAndroid}
              </span>
            </div>

            {/* Metadata Grid */}
            <dl className="mt-8 grid grid-cols-2 sm:grid-cols-3 gap-4 border-t border-white/10 pt-6 text-xs">
              <div>
                <dt className="text-porcelain/50">Version</dt>
                <dd className="tabular-mono mt-1 font-medium text-porcelain">
                  {releaseInfo.version} (build {releaseInfo.buildCode})
                </dd>
              </div>
              <div>
                <dt className="text-porcelain/50">Release Date</dt>
                <dd className="tabular-mono mt-1 font-medium text-porcelain">
                  {releaseInfo.releaseDate}
                </dd>
              </div>
              <div>
                <dt className="text-porcelain/50">Target SDK</dt>
                <dd className="tabular-mono mt-1 font-medium text-porcelain">
                  {releaseInfo.targetAndroid}
                </dd>
              </div>
            </dl>

            {/* SHA-256 Checksum */}
            <div className="mt-5 rounded-2xl border border-white/10 bg-white/[0.04] p-4">
              <div className="flex items-center justify-between gap-2">
                <span className="inline-flex items-center gap-1.5 text-xs font-medium text-porcelain/80">
                  <ShieldCheck className="h-4 w-4 text-safe-bright" />
                  SHA-256 Verification Checksum
                </span>
                <button
                  type="button"
                  onClick={handleCopyChecksum}
                  className="pressable inline-flex items-center gap-1 rounded-lg border border-white/10 bg-white/5 px-2.5 py-1 text-[11px] text-porcelain hover:bg-white/10"
                >
                  {copied ? <Check className="h-3 w-3 text-safe-bright" /> : <Copy className="h-3 w-3" />}
                  {copied ? 'Copied' : 'Copy'}
                </button>
              </div>
              <code className="tabular-mono mt-2 block break-all text-[11px] text-porcelain/65">
                {releaseInfo.sha256}
              </code>
            </div>
          </div>

          {/* Right Column: Release Notes + Install Steps */}
          <div className="space-y-5">
            <div className="rounded-2xl border border-white/10 bg-carbon-elevated p-5">
              <h3 className="text-sm font-semibold text-porcelain">What&apos;s in {releaseInfo.version}</h3>
              <ul className="mt-3 space-y-2 text-xs text-porcelain/75 leading-relaxed">
                {releaseInfo.releaseNotes.map((note) => (
                  <li key={note} className="flex items-start gap-2">
                    <span className="mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full bg-safe-bright" />
                    <span>{note}</span>
                  </li>
                ))}
              </ul>
              <p className="mt-4 border-t border-white/10 pt-3 text-[11.5px] text-porcelain/60 leading-relaxed">
                <strong className="text-porcelain/85">Compatibility note:</strong>{' '}
                {releaseInfo.compatibilityNotes}
              </p>
            </div>

            <div className="rounded-2xl border border-white/10 bg-carbon-elevated p-5">
              <div className="flex items-center gap-2 text-sm font-semibold text-porcelain">
                <Smartphone className="h-4 w-4 text-signal" />
                How to install the APK on Android
              </div>
              <ol className="mt-3 space-y-2 text-xs text-porcelain/75 leading-relaxed list-decimal list-inside">
                <li>Download <span className="tabular-mono text-porcelain">{releaseInfo.apkFileName}</span> on your phone.</li>
                <li>Tap the downloaded file and allow your browser to install apps when prompted.</li>
                <li>Open FOUND, select your paired earbuds, and run the 30-second capability check.</li>
              </ol>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
