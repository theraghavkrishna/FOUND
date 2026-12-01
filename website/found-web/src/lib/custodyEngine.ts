import {
  CapabilityTier,
  EngineEvaluation,
  EvaluatedPart,
  LikelyArea,
  NotificationDecision,
  OwnerPlace,
  PartId,
  PartWorldState,
  PhysicalPlacement,
  ProtectionHealthSummary,
  RiskLevel,
  WorldSimulationState,
} from './types';

const PART_LABELS: Record<PartId, { label: string; short: string }> = {
  left: { label: 'Left earbud', short: 'Left' },
  right: { label: 'Right earbud', short: 'Right' },
  case: { label: 'Charging case', short: 'Case' },
};

const PLACEMENT_DESCRIPTIONS: Record<PhysicalPlacement, string> = {
  in_ear: 'In ear · Active',
  in_case: 'In charging case',
  with_user_pocket: 'With you · Pocket / bag',
  study_desk: 'On study desk',
  hostel_bed: 'On hostel bed',
  couch_blanket: 'In couch / blanket',
  cafe_table: 'On cafe table',
  library_desk: 'On library desk',
  backpack: 'Inside backpack',
  lost_unknown: 'Unavailable',
};

const ON_PERSON_PLACEMENTS = new Set<PhysicalPlacement>([
  'in_ear',
  'with_user_pocket',
  'backpack',
]);

function isPlacementCoLocatedWithOwner(
  placement: PhysicalPlacement,
  partLastPlace: string,
  ownerPlace: string,
  separationMeters: number
): boolean {
  if (placement === 'in_ear' || placement === 'with_user_pocket' || placement === 'backpack') {
    return true;
  }
  if (placement === 'lost_unknown') return false;
  return partLastPlace === ownerPlace && separationMeters <= 12;
}

export function getCapabilityDescription(tier: CapabilityTier): {
  title: string;
  badge: string;
  summary: string;
} {
  switch (tier) {
    case 1:
      return {
        title: 'Level 1 · Memory',
        badge: 'Universal Baseline',
        summary: 'Last detected time, phone location, connection history & detective recovery.',
      };
    case 2:
      return {
        title: 'Level 2 · Proximity',
        badge: 'Nearby Signals',
        summary: 'Detects nearby BLE signals and guides searches using signal trends.',
      };
    case 3:
      return {
        title: 'Level 3 · Live Hunt',
        badge: 'Continuous Scan',
        summary: 'Continuously scans while hunting and highlights signal improvement.',
      };
    case 4:
      return {
        title: 'Level 4 · Ring + Case',
        badge: 'Hardware Dependent',
        summary: 'Adds per-bud case status and individual earbud audible ring when safe.',
      };
  }
}

function evaluateSignal(
  isDetectable: boolean,
  tier: CapabilityTier,
  proximity: number
): { percent: number; tierLabel: EvaluatedPart['signalTier'] } {
  if (!isDetectable || tier < 2) {
    return { percent: 0, tierLabel: 'Offline' };
  }
  if (proximity >= 82) return { percent: proximity, tierLabel: 'Very Close' };
  if (proximity >= 58) return { percent: proximity, tierLabel: 'Strong' };
  if (proximity >= 32) return { percent: proximity, tierLabel: 'Moderate' };
  return { percent: Math.max(10, proximity), tierLabel: 'Weak' };
}

function evaluateProtectionHealth(world: WorldSimulationState): ProtectionHealthSummary {
  const { systemHealth, bluetoothOff } = world;
  const btOk = !bluetoothOff && systemHealth.bluetoothAvailable;

  const checks = [
    {
      label: 'Bluetooth available',
      ok: btOk,
      detail: btOk ? 'Radio active' : 'Bluetooth turned off',
    },
    {
      label: 'Device selected',
      ok: true,
      detail: world.deviceName,
    },
    {
      label: 'Notifications enabled',
      ok: systemHealth.notificationsEnabled,
      detail: systemHealth.notificationsEnabled ? 'Alerts allowed' : 'Alerts blocked in Android',
    },
    {
      label: 'Location memory',
      ok: systemHealth.locationPermissionGranted,
      detail: systemHealth.locationPermissionGranted
        ? 'Saving last-seen places'
        : 'Permission denied — nearby only',
    },
    {
      label: 'Background monitoring',
      ok: systemHealth.backgroundUnrestricted,
      detail: systemHealth.backgroundUnrestricted
        ? 'Unrestricted battery'
        : 'OEM battery saver may delay alerts',
    },
  ];

  if (!btOk || !systemHealth.notificationsEnabled) {
    return {
      status: 'paused',
      headline: !btOk ? 'Protection paused' : 'Alerts disabled',
      checks,
    };
  }

  if (!systemHealth.locationPermissionGranted || !systemHealth.backgroundUnrestricted) {
    return {
      status: 'limited',
      headline: 'Protection limited',
      checks,
    };
  }

  return {
    status: 'active',
    headline: 'Protection active',
    checks,
  };
}

function evaluatePart(
  id: PartId,
  partState: PartWorldState,
  world: WorldSimulationState,
  caseCoLocated: boolean
): EvaluatedPart {
  const { label, short } = PART_LABELS[id];
  const placement = partState.placement;
  const btOff = world.bluetoothOff || !world.systemHealth.bluetoothAvailable;

  const isSuppressed =
    partState.suppression !== 'none' ||
    world.travellingIntent ||
    (world.trustedHomeActive &&
      (partState.lastSeenPlace === 'Hostel Room' || partState.lastSeenPlace === 'Study Desk'));

  let suppressionLabel: string | undefined;
  if (partState.suppression === 'keeping_here') suppressionLabel = 'Leaving it here';
  else if (world.travellingIntent) suppressionLabel = 'Travel mode';
  else if (world.trustedHomeActive) suppressionLabel = 'Trusted place';

  const effectivelyInCase = id !== 'case' && placement === 'in_case';

  const partSeparated =
    placement === 'lost_unknown' ||
    (effectivelyInCase
      ? !caseCoLocated
      : !isPlacementCoLocatedWithOwner(
          placement,
          partState.lastSeenPlace,
          world.ownerPlace,
          world.separationMeters
        ));

  const distance = effectivelyInCase
    ? caseCoLocated
      ? 0
      : world.separationMeters
    : isPlacementCoLocatedWithOwner(
          placement,
          partState.lastSeenPlace,
          world.ownerPlace,
          world.separationMeters
        )
      ? 0
      : world.separationMeters;

  let isDetectable = false;
  if (!btOff && world.capabilityTier >= 2) {
    if (ON_PERSON_PLACEMENTS.has(placement)) {
      isDetectable = true;
    } else if (effectivelyInCase) {
      isDetectable = world.capabilityTier === 4 && distance <= 28;
    } else if (placement !== 'lost_unknown') {
      const effectiveProx = distance === 0 ? world.huntProximity : Math.max(0, 100 - distance * 2.5);
      isDetectable = distance <= 32 && effectiveProx > 8;
    }
  }

  const localProximity =
    distance === 0
      ? placement === 'in_ear' || placement === 'with_user_pocket'
        ? 95
        : world.huntProximity
      : Math.max(0, Math.round(100 - distance * 2.4));

  const { percent, tierLabel } = evaluateSignal(isDetectable, world.capabilityTier, localProximity);

  let risk: RiskLevel = 'SAFE';
  let custodyHeadline = '';
  let custodyDetail = '';

  if (btOff) {
    risk = 'PAUSED';
    custodyHeadline = 'Last seen';
    custodyDetail = world.systemHealth.locationPermissionGranted
      ? `Last detected near ${partState.lastSeenPlace} · ${partState.lastSeenTime}`
      : `Last detected · ${partState.lastSeenTime}`;
  } else if (effectivelyInCase) {
    if (caseCoLocated) {
      risk = 'SAFE';
      custodyHeadline = 'In charging case';
      custodyDetail = 'Safely stored';
    } else if (isSuppressed) {
      risk = 'SAFE';
      custodyHeadline = `Stored · ${suppressionLabel ?? 'Saved'}`;
      custodyDetail = `Left at ${partState.lastSeenPlace} intentionally`;
    } else if (distance > 90 || world.parts.case.placement === 'lost_unknown') {
      risk = 'LOST';
      custodyHeadline = 'Left behind with case';
      custodyDetail = `Last detected near ${partState.lastSeenPlace} · ${partState.lastSeenTime}`;
    } else {
      risk = 'AT_RISK';
      custodyHeadline = 'Inside left-behind case';
      custodyDetail = `Case near ${world.parts.case.lastSeenPlace} · ${world.elapsedMinutes}m ago`;
    }
  } else if (placement === 'in_ear') {
    risk = 'SAFE';
    custodyHeadline = 'In use';
    custodyDetail = 'With you';
  } else if (placement === 'with_user_pocket' || placement === 'backpack') {
    risk = 'SAFE';
    custodyHeadline = placement === 'backpack' ? 'In backpack' : 'With you';
    custodyDetail = 'Detected nearby';
  } else if (placement === 'lost_unknown') {
    risk = 'LOST';
    custodyHeadline = 'Unavailable';
    custodyDetail = world.systemHealth.locationPermissionGranted
      ? `Last detected near ${partState.lastSeenPlace} · ${partState.lastSeenTime}`
      : `Last detected · ${partState.lastSeenTime}`;
  } else {
    if (isSuppressed) {
      risk = 'SAFE';
      custodyHeadline = PLACEMENT_DESCRIPTIONS[placement];
      custodyDetail = `${suppressionLabel ?? 'Intentional'} · ${partState.lastSeenPlace}`;
    } else if (!partSeparated && world.ownerMotion === 'stationary') {
      if (world.elapsedMinutes >= 4 || placement === 'couch_blanket') {
        risk = 'AT_RISK';
        custodyHeadline =
          placement === 'couch_blanket' ? 'Nearby · Unsecured' : 'Outside case · Nearby';
        custodyDetail = `Last placed at ${partState.lastSeenPlace} · ${world.elapsedMinutes}m ago`;
      } else {
        risk = world.sensitivity === 'protective' && id !== 'case' ? 'AT_RISK' : 'SAFE';
        custodyHeadline = PLACEMENT_DESCRIPTIONS[placement];
        custodyDetail =
          risk === 'AT_RISK'
            ? `Not in case (${world.elapsedMinutes}m)`
            : `Nearby at ${partState.lastSeenPlace}`;
      }
    } else if (distance > 90 || (!isDetectable && distance > 40)) {
      risk = 'LOST';
      custodyHeadline = id === 'case' ? 'Left behind' : 'Separated';
      custodyDetail = `Last detected near ${partState.lastSeenPlace} · ${partState.lastSeenTime}`;
    } else {
      risk = 'AT_RISK';
      custodyHeadline = id === 'case' ? 'May be left behind' : 'Not in charging case';
      custodyDetail = `Last detected near ${partState.lastSeenPlace} · ${world.elapsedMinutes}m ago`;
    }
  }

  // Honest 4-level internal confidence
  let confidence: EvaluatedPart['confidence'] = 'Confirmed';
  if (btOff && world.capabilityTier === 1) {
    confidence = 'Unknown';
  } else if (risk === 'LOST' || !isDetectable) {
    confidence = 'Last known';
  } else if (world.capabilityTier <= 2 && (effectivelyInCase || id === 'case')) {
    confidence = 'Likely';
  }

  const canRing =
    world.capabilityTier === 4 &&
    isDetectable &&
    id !== 'case' &&
    placement !== 'in_ear';

  return {
    id,
    label,
    shortLabel: short,
    risk,
    custodyHeadline,
    custodyDetail,
    confidence,
    lastSeenPlace: partState.lastSeenPlace,
    lastSeenTime: partState.lastSeenTime,
    minutesAgo: partState.minutesAgo,
    isDetectable,
    canRing,
    signalPercent: percent,
    signalTier: tierLabel,
    isSuppressed,
    suppressionLabel,
  };
}

function buildLikelyAreas(world: WorldSimulationState): LikelyArea[] {
  const missingParts = (['left', 'right', 'case'] as PartId[]).filter((id) => {
    const p = world.parts[id];
    return !ON_PERSON_PLACEMENTS.has(p.placement) && p.placement !== 'in_case';
  });

  const anchorPlace =
    missingParts.length > 0
      ? world.parts[missingParts[0]].lastSeenPlace
      : world.parts.case.lastSeenPlace;

  const areas: LikelyArea[] = [
    {
      place: anchorPlace,
      likelihood: 'Strong possibility',
      reason: 'Last confirmed detection before custody broke.',
      timeWindow: world.parts[missingParts[0] ?? 'case'].lastSeenTime,
    },
  ];

  if (world.ownerPlace !== anchorPlace) {
    areas.push({
      place: `Route from ${anchorPlace} to ${world.ownerPlace}`,
      likelihood: 'Possible',
      reason: 'Signal dropped as you moved between areas.',
      timeWindow: `${world.elapsedMinutes}m window`,
    });
    areas.push({
      place: world.ownerPlace,
      likelihood: 'Check next',
      reason: 'Check pockets, bags, and surfaces where you arrived.',
      timeWindow: 'Current area',
    });
  } else {
    areas.push({
      place: 'Immediate surroundings (1-3m radius)',
      likelihood: 'Possible',
      reason: 'Object may have slipped into fabric, bag folds, or under furniture.',
      timeWindow: 'Current area',
    });
  }

  return areas;
}

function buildAdaptiveChecklist(lastPlace: OwnerPlace, placement: PhysicalPlacement): string[] {
  if (lastPlace === 'Hostel Room' || placement === 'hostel_bed' || placement === 'couch_blanket') {
    return [
      'Check between bed sheets, pillows, and blanket folds',
      'Check sofa cushions and mattress edges',
      'Check the charging case slots',
      'Check pant and hoodie pockets',
      'Check under your study desk or bedside floor',
    ];
  }

  if (lastPlace === 'Classroom' || lastPlace === 'Library' || placement === 'library_desk') {
    return [
      'Check the charging case and backpack compartments',
      'Check under your desk, chair, and notebook stack',
      'Check jacket and pant pockets',
      'Return to the last detected seat or row',
      `Ask at the ${lastPlace} lost-and-found desk`,
    ];
  }

  if (lastPlace === 'Blue Tokai Cafe' || placement === 'cafe_table') {
    return [
      'Check the charging case and bag sleeve',
      'Check jacket pockets and table edge / floor beneath chair',
      'Return to the last detected table area',
      'Ask the cafe counter staff if anything was turned in',
    ];
  }

  return [
    'Open the charging case to confirm both slots',
    'Check your pockets and inner backpack compartments',
    'Check under your desk and surrounding surfaces',
    'Retrace the route from your last detected area',
  ];
}

export function evaluateCustodyWorld(world: WorldSimulationState): EngineEvaluation {
  const health = evaluateProtectionHealth(world);
  const btOff = world.bluetoothOff || !world.systemHealth.bluetoothAvailable;

  const caseState = world.parts.case;
  const caseCoLocated = isPlacementCoLocatedWithOwner(
    caseState.placement,
    caseState.lastSeenPlace,
    world.ownerPlace,
    world.separationMeters
  );

  const left = evaluatePart('left', world.parts.left, world, caseCoLocated);
  const right = evaluatePart('right', world.parts.right, world, caseCoLocated);
  const caseEval = evaluatePart('case', world.parts.case, world, caseCoLocated);

  const parts: Record<PartId, EvaluatedPart> = { left, right, case: caseEval };
  const allParts = [left, right, caseEval];

  let overallRisk: RiskLevel = 'SAFE';
  if (btOff) {
    overallRisk = 'PAUSED';
  } else if (allParts.some((p) => p.risk === 'LOST')) {
    overallRisk = 'LOST';
  } else if (allParts.some((p) => p.risk === 'AT_RISK')) {
    overallRisk = 'AT_RISK';
  }

  const atRiskParts = allParts
    .filter((p) => p.risk === 'AT_RISK' || p.risk === 'LOST')
    .map((p) => p.id);

  const primaryAtRiskPart =
    allParts.find((p) => p.risk === 'LOST')?.id ??
    allParts.find((p) => p.risk === 'AT_RISK')?.id;

  let heroTitle = 'Everything is accounted for.';
  let heroSubtitle = '';
  let heroFooter = 'Your earbuds are safe. Nothing needs your attention.';

  if (overallRisk === 'PAUSED') {
    heroTitle = 'Protection is paused.';
    heroSubtitle = 'Bluetooth is turned off';
    heroFooter =
      'Left-behind alerts cannot detect nearby items while Bluetooth is off. Last-seen memory is preserved.';
  } else if (overallRisk === 'SAFE') {
    const inUseCount = [left, right].filter(
      (p) => world.parts[p.id].placement === 'in_ear'
    ).length;
    const inCaseCount = [left, right].filter(
      (p) => world.parts[p.id].placement === 'in_case'
    ).length;

    if (inUseCount === 1 && inCaseCount === 1) {
      heroSubtitle = '1 in use · 1 in charging case';
    } else if (inUseCount === 2) {
      heroSubtitle = 'Both earbuds in active use';
    } else if (inCaseCount === 2) {
      heroSubtitle = 'Both earbuds stored in case';
    } else if (allParts.some((p) => p.isSuppressed)) {
      heroSubtitle = 'Temporary exception active';
      heroFooter = 'Separation alerts paused until context changes or exception expires.';
    } else {
      heroSubtitle = 'All three parts accounted for';
    }
  } else if (overallRisk === 'AT_RISK') {
    const target = primaryAtRiskPart ? parts[primaryAtRiskPart] : right;
    if (atRiskParts.length >= 2) {
      heroTitle = `${atRiskParts.length === 2 ? 'Two' : 'Three'} items may be left behind.`;
      heroSubtitle = atRiskParts.map((id) => parts[id].label).join(' · ');
      heroFooter = `Last detected near ${target.lastSeenPlace}.`;
    } else {
      heroTitle = `${target.label} may be left behind.`;
      heroSubtitle = target.custodyHeadline;
      heroFooter = target.custodyDetail;
    }
  } else {
    const lostParts = allParts.filter((p) => p.risk === 'LOST');
    if (lostParts.length === 3) {
      heroTitle = 'Set is currently unreachable.';
      heroSubtitle = `Last detected near ${caseEval.lastSeenPlace}`;
    } else if (atRiskParts.length >= 2) {
      heroTitle = `${atRiskParts.length} items need attention.`;
      heroSubtitle = atRiskParts.map((id) => parts[id].label).join(' · ');
    } else {
      const target = primaryAtRiskPart ? parts[primaryAtRiskPart] : right;
      heroTitle = `${target.label} is unreachable.`;
      heroSubtitle = target.custodyDetail;
    }
    heroFooter = 'Open Find to run Hunt Mode or trace last-known detections.';
  }

  const notification = computeNotificationDecision(
    world,
    parts,
    overallRisk,
    atRiskParts,
    primaryAtRiskPart
  );

  const checklistTarget = primaryAtRiskPart ?? 'right';
  const adaptiveChecklist = buildAdaptiveChecklist(
    world.parts[checklistTarget].lastSeenPlace,
    world.parts[checklistTarget].placement
  );

  return {
    overallRisk,
    heroTitle,
    heroSubtitle,
    heroFooter,
    parts,
    atRiskParts,
    primaryAtRiskPart,
    health,
    notification,
    likelyAreas: buildLikelyAreas(world),
    adaptiveChecklist,
  };
}

function computeNotificationDecision(
  world: WorldSimulationState,
  parts: Record<PartId, EvaluatedPart>,
  overallRisk: RiskLevel,
  atRiskParts: PartId[],
  primaryPart?: PartId
): NotificationDecision {
  const reasoning: string[] = [];
  let riskScore = 0;
  const btOff = world.bluetoothOff || !world.systemHealth.bluetoothAvailable;

  if (btOff) {
    return {
      intent: 'degraded_health',
      title: 'FOUND protection is limited',
      body: 'Bluetooth is off. Left-behind alerts cannot monitor nearby devices.',
      primaryActionLabel: 'Turn Bluetooth On',
      secondaryActionLabel: 'Dismiss',
      reasoning: [
        'System Bluetooth radio is disabled.',
        'Honesty rule: Never claim active protection when monitoring is degraded.',
        'Suppressed false separation alerts; showing protection-health warning once.',
      ],
      riskScore: 0,
    };
  }

  if (world.systemHealth.transientBlipActive) {
    return {
      intent: 'silent',
      title: 'Silent (Debounced)',
      body: '2-second Bluetooth disruption ignored',
      primaryActionLabel: 'View',
      reasoning: [
        'Transient disconnect (< 10s debounce window) or lift dead-zone detected.',
        'Hysteresis filter holding state steady to prevent notification spam.',
      ],
      riskScore: 12,
    };
  }

  if (world.travellingIntent) {
    return {
      intent: 'silent',
      title: 'Silent (Travel Mode)',
      body: 'Temporary transit exception active',
      primaryActionLabel: 'View',
      reasoning: ['User enabled Travel mode — movement separation alerts relaxed until cleared.'],
      riskScore: 10,
    };
  }

  if (overallRisk === 'SAFE') {
    const oneInUseOneInCase =
      (world.parts.left.placement === 'in_ear' && world.parts.right.placement === 'in_case') ||
      (world.parts.right.placement === 'in_ear' && world.parts.left.placement === 'in_case');

    if (oneInUseOneInCase) {
      reasoning.push('Single-ear usage detected with companion earbud safely stored in case.');
    } else if (world.trustedHomeActive) {
      reasoning.push('Inside trusted location — stationary separation suppressed.');
    } else {
      reasoning.push('All three objects accounted for.');
    }
    reasoning.push('Notification loop: Wait -> Verify -> Risk low -> Stay silent.');

    return {
      intent: 'silent',
      title: 'Silent',
      body: 'Everything accounted for',
      primaryActionLabel: 'View',
      reasoning,
      riskScore: 5,
    };
  }

  const target = primaryPart ? parts[primaryPart] : parts.right;
  const targetWorld = world.parts[target.id];

  if (targetWorld.placement !== 'in_case') {
    riskScore += 30;
    reasoning.push(`${target.label} is not confirmed in charging case (+30).`);
  }
  if (world.ownerMotion === 'walking') {
    riskScore += 35;
    reasoning.push('User motion transition: walking away from anchor (+35).');
  } else if (world.ownerMotion === 'stationary') {
    riskScore += 10;
    reasoning.push('User is stationary near last-seen anchor (+10).');
  } else {
    riskScore += 15;
    reasoning.push('User in vehicle — filtering micro-separation (+15).');
  }

  if (world.separationMeters >= 35) {
    riskScore += 25;
    reasoning.push(`Separation distance ~${world.separationMeters}m exceeds safe threshold (+25).`);
  }
  if (world.elapsedMinutes >= 4) {
    riskScore += 15;
    reasoning.push(`Unresolved for ${world.elapsedMinutes}m (+15).`);
  }

  if (world.sensitivity === 'quiet') {
    riskScore -= 15;
    reasoning.push('Quiet mode: raised confidence threshold (-15).');
  } else if (world.sensitivity === 'protective') {
    riskScore += 15;
    reasoning.push('Protective mode: lowered confidence threshold (+15).');
  }

  riskScore = Math.max(0, Math.min(100, riskScore));

  // Combined multi-item alert if >= 2 parts separated & risk high
  if (atRiskParts.length >= 2 && riskScore >= 60) {
    const itemNames = atRiskParts.map((id) => parts[id].label);
    return {
      intent: 'combined_alert',
      title: `${atRiskParts.length === 2 ? 'Two' : 'Three'} items may be left behind`,
      body: `Combined alert instead of spam. Last detected near ${target.lastSeenPlace}.`,
      items: itemNames,
      primaryActionLabel: 'Find Both',
      secondaryActionLabel: "I'm leaving them here",
      targetPart: 'everything',
      reasoning: [
        ...reasoning,
        `Merged ${atRiskParts.length} simultaneous risks into 1 combined alert (anti-flood rule).`,
      ],
      riskScore,
    };
  }

  if (riskScore >= 75) {
    return {
      intent: overallRisk === 'LOST' && world.separationMeters > 85 ? 'urgent_alert' : 'walk_away_warning',
      title: `${target.label} may be left behind`,
      body:
        target.id === 'case'
          ? `Last detected near ${target.lastSeenPlace}.`
          : `Last detected near ${target.lastSeenPlace} and isn't in its charging case.`,
      primaryActionLabel: 'Go Back / Find',
      secondaryActionLabel: "I'm leaving it here",
      targetPart: target.id,
      reasoning,
      riskScore,
    };
  }

  if (riskScore >= 45 && world.ownerMotion !== 'stationary') {
    return {
      intent: 'walk_away_warning',
      title: `${target.label} is no longer nearby`,
      body: `Last detected ${world.elapsedMinutes}m ago near ${target.lastSeenPlace}.`,
      primaryActionLabel: 'Find Nearby',
      secondaryActionLabel: "I'm leaving it here",
      targetPart: target.id,
      reasoning,
      riskScore,
    };
  }

  if (riskScore >= 40 && (world.sensitivity !== 'quiet' || world.elapsedMinutes >= 5)) {
    return {
      intent: 'gentle_reminder',
      title: `${target.label} still outside its case`,
      body: `Nearby at ${target.lastSeenPlace}. Leaving it there intentionally?`,
      primaryActionLabel: 'Find Nearby',
      secondaryActionLabel: "I'm leaving it here",
      targetPart: target.id,
      reasoning,
      riskScore,
    };
  }

  reasoning.push('Confidence below threshold while stationary — waiting before notifying.');
  return {
    intent: 'silent',
    title: 'Silent (Waiting)',
    body: 'Context unclear — observing before alerting',
    primaryActionLabel: 'View',
    reasoning,
    riskScore,
  };
}
