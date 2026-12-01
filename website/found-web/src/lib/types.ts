export type PartId = 'left' | 'right' | 'case';
export type FindTarget = PartId | 'everything';

export type PhysicalPlacement =
  | 'in_ear'
  | 'in_case'
  | 'with_user_pocket'
  | 'study_desk'
  | 'hostel_bed'
  | 'couch_blanket'
  | 'cafe_table'
  | 'library_desk'
  | 'backpack'
  | 'lost_unknown';

export type OwnerPlace =
  | 'Study Desk'
  | 'Hostel Room'
  | 'Walking Route'
  | 'Blue Tokai Cafe'
  | 'Classroom'
  | 'Library';

export type OwnerMotion = 'stationary' | 'walking' | 'in_vehicle';

export type RiskLevel = 'SAFE' | 'AT_RISK' | 'LOST' | 'PAUSED';

export type SensitivityProfile = 'quiet' | 'balanced' | 'protective';

export type CapabilityTier = 1 | 2 | 3 | 4;

export type SuppressionType = 'none' | 'keeping_here' | 'single_ear' | 'travelling';

export type AppTab = 'protect' | 'find' | 'history';

export type ProtectionHealthStatus = 'active' | 'limited' | 'paused';

export type NotificationIntent =
  | 'silent'
  | 'gentle_reminder'
  | 'walk_away_warning'
  | 'urgent_alert'
  | 'combined_alert'
  | 'degraded_health'
  | 'recovery_confirmed';

export interface PartWorldState {
  placement: PhysicalPlacement;
  lastSeenPlace: OwnerPlace;
  lastSeenTime: string;
  minutesAgo: number;
  suppression: SuppressionType;
}

export interface AndroidSystemHealth {
  bluetoothAvailable: boolean;
  notificationsEnabled: boolean;
  locationPermissionGranted: boolean;
  backgroundUnrestricted: boolean;
  transientBlipActive: boolean;
}

export interface DeviceProfile {
  id: string;
  name: string;
  capabilityTier: CapabilityTier;
  active: boolean;
}

export interface WorldSimulationState {
  deviceName: string;
  capabilityTier: CapabilityTier;
  sensitivity: SensitivityProfile;
  bluetoothOff: boolean;
  trustedHomeActive: boolean;
  singleEarIntent: boolean;
  travellingIntent: boolean;
  ownerPlace: OwnerPlace;
  ownerMotion: OwnerMotion;
  separationMeters: number;
  elapsedMinutes: number;
  huntProximity: number;
  previousHuntProximity: number;
  systemHealth: AndroidSystemHealth;
  parts: Record<PartId, PartWorldState>;
}

export interface EvaluatedPart {
  id: PartId;
  label: string;
  shortLabel: string;
  risk: RiskLevel;
  custodyHeadline: string;
  custodyDetail: string;
  confidence: 'Confirmed' | 'Likely' | 'Last known' | 'Unknown';
  lastSeenPlace: OwnerPlace;
  lastSeenTime: string;
  minutesAgo: number;
  isDetectable: boolean;
  canRing: boolean;
  signalPercent: number;
  signalTier: 'Very Close' | 'Strong' | 'Moderate' | 'Weak' | 'Offline';
  isSuppressed: boolean;
  suppressionLabel?: string;
}

export interface ProtectionHealthSummary {
  status: ProtectionHealthStatus;
  headline: string;
  checks: {
    label: string;
    ok: boolean;
    detail: string;
  }[];
}

export interface NotificationDecision {
  intent: NotificationIntent;
  title: string;
  body: string;
  items?: string[];
  primaryActionLabel: string;
  secondaryActionLabel?: string;
  targetPart?: PartId | 'everything';
  reasoning: string[];
  riskScore: number;
}

export interface LikelyArea {
  place: string;
  likelihood: 'Strong possibility' | 'Possible' | 'Check next';
  reason: string;
  timeWindow: string;
}

export interface EngineEvaluation {
  overallRisk: RiskLevel;
  heroTitle: string;
  heroSubtitle: string;
  heroFooter: string;
  parts: Record<PartId, EvaluatedPart>;
  atRiskParts: PartId[];
  primaryAtRiskPart?: PartId;
  health: ProtectionHealthSummary;
  notification: NotificationDecision;
  likelyAreas: LikelyArea[];
  adaptiveChecklist: string[];
}

export interface TimelineEvent {
  id: string;
  time: string;
  place: string;
  part: PartId | 'system' | 'everything';
  kind: 'safe' | 'transition' | 'warning' | 'lost' | 'suppressed' | 'recovered';
  title: string;
  detail: string;
}

export interface ScenarioPreset {
  id: string;
  code: string;
  name: string;
  tagline: string;
  category: 'Normal' | 'Prevention' | 'Recovery' | 'Android Edge';
  initialTab?: AppTab;
  initialFindTarget?: FindTarget | null;
  state: WorldSimulationState;
  timeline: TimelineEvent[];
}
