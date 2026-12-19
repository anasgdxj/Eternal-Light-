/**
 * Strongly typed design tokens synchronized with `/design-system/tokens.json`
 * and Android `Color.kt` / `Type.kt`.
 */
export type NoorMoodId =
  | "sacredNight"
  | "morningLight"
  | "fajrDawn"
  | "asrAmber"
  | "maghribDusk";

export interface NoorPaletteTokens {
  readonly labelAr: string;
  readonly isDark: boolean;
  readonly background: string;
  readonly skyHorizon: string;
  readonly surface: string;
  readonly surfaceVariant: string;
  readonly surfaceContainer: string;
  readonly textPrimary: string;
  readonly textSecondary: string;
  readonly goldPrimary: string;
  readonly goldSoft: string;
  readonly emeraldAccent: string;
  readonly emeraldContainer: string;
  readonly glassSurface: string;
  readonly glassBorder: string;
  readonly divider: string;
  readonly error: string;
}

export const NOOR_PALETTES: Record<NoorMoodId, NoorPaletteTokens> = {
  sacredNight: {
    labelAr: "الليل القدسي",
    isDark: true,
    background: "#070A0E",
    skyHorizon: "#101822",
    surface: "#11161D",
    surfaceVariant: "#19212B",
    surfaceContainer: "#141A23",
    textPrimary: "#F6F5F0",
    textSecondary: "#9AA4B2",
    goldPrimary: "#DAB166",
    goldSoft: "#EDD093",
    emeraldAccent: "#5FC2A2",
    emeraldContainer: "#122620",
    glassSurface: "#131922",
    glassBorder: "rgba(255, 255, 255, 0.13)",
    divider: "rgba(255, 255, 255, 0.08)",
    error: "#E57373"
  },
  morningLight: {
    labelAr: "النور الصباحي",
    isDark: false,
    background: "#F6F3EB",
    skyHorizon: "#EBE4D3",
    surface: "#FCFBF7",
    surfaceVariant: "#EEE8D9",
    surfaceContainer: "#FDFBF7",
    textPrimary: "#121C18",
    textSecondary: "#54635C",
    goldPrimary: "#8F6518",
    goldSoft: "#B38632",
    emeraldAccent: "#155D49",
    emeraldContainer: "#E4F0EB",
    glassSurface: "#FDFBF7",
    glassBorder: "rgba(18, 28, 24, 0.13)",
    divider: "rgba(18, 28, 24, 0.08)",
    error: "#B3261E"
  },
  fajrDawn: {
    labelAr: "فجرٌ وسكينة",
    isDark: true,
    background: "#071014",
    skyHorizon: "#10252C",
    surface: "#0F1B21",
    surfaceVariant: "#16272F",
    surfaceContainer: "#111F26",
    textPrimary: "#F1F6F7",
    textSecondary: "#93ADB3",
    goldPrimary: "#E2BE78",
    goldSoft: "#F1D7A1",
    emeraldAccent: "#62C4AA",
    emeraldContainer: "#132A27",
    glassSurface: "#101D24",
    glassBorder: "rgba(159, 229, 214, 0.13)",
    divider: "rgba(255, 255, 255, 0.09)",
    error: "#E57373"
  },
  asrAmber: {
    labelAr: "أصيلٌ دافئ",
    isDark: false,
    background: "#F5EFE4",
    skyHorizon: "#E8DAC2",
    surface: "#FFFCF7",
    surfaceVariant: "#EBE0CC",
    surfaceContainer: "#FFFCF7",
    textPrimary: "#1E1914",
    textSecondary: "#635749",
    goldPrimary: "#995912",
    goldSoft: "#C27E30",
    emeraldAccent: "#475C2E",
    emeraldContainer: "#EDE7D5",
    glassSurface: "#FFFCF7",
    glassBorder: "rgba(30, 25, 20, 0.13)",
    divider: "rgba(30, 25, 20, 0.09)",
    error: "#B3261E"
  },
  maghribDusk: {
    labelAr: "شفقُ الغروب",
    isDark: true,
    background: "#0D0A11",
    skyHorizon: "#26171C",
    surface: "#16121C",
    surfaceVariant: "#221B28",
    surfaceContainer: "#191420",
    textPrimary: "#F8F3F1",
    textSecondary: "#AD9AA4",
    goldPrimary: "#E6A060",
    goldSoft: "#F3C089",
    emeraldAccent: "#CA806B",
    emeraldContainer: "#27191D",
    glassSurface: "#18131E",
    glassBorder: "rgba(242, 188, 130, 0.13)",
    divider: "rgba(255, 255, 255, 0.09)",
    error: "#E57373"
  }
};

export function resolveMoodByHour(hour24: number): NoorMoodId {
  if (hour24 >= 4 && hour24 <= 5) return "fajrDawn";
  if (hour24 >= 6 && hour24 <= 14) return "morningLight";
  if (hour24 >= 15 && hour24 <= 16) return "asrAmber";
  if (hour24 >= 17 && hour24 <= 18) return "maghribDusk";
  return "sacredNight";
}
