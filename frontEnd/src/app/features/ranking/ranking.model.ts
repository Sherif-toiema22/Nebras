export interface RankedStudent {
  rank: number;
  studentId: number;
  fullName: string;
  score: number;
  commitment: number;
  participation: number;
  homework: number;
  behavior: number;
}

export interface Unrated {
  studentId: number;
  fullName: string;
}

/** ما يراه المعلم */
export interface ClassroomTop {
  month: string;
  ranked: RankedStudent[];
  unrated: Unrated[];
}

export interface PodiumEntry {
  rank: number;
  fullName: string;
  score: number;
}

/** ما يراه الطالب وولي أمره: أول 3 وترتيب الطالب فقط */
export interface StudentTop {
  month: string;
  podium: PodiumEntry[];
  me: { rank: number; score: number } | null;
  rankedCount: number;
}

export const MEDALS: Record<number, string> = { 1: '🥇', 2: '🥈', 3: '🥉' };
