export interface OptionView {
  id: number;
  text: string;
  correct: boolean;
}

export interface QuestionView {
  id: number;
  body: string;
  unit: string | null;
  difficulty: number | null;
  skill: string | null;
  explanation: string | null;
  score: number;
  used: boolean;
  options: OptionView[];
}

export interface QuestionRequest {
  body: string;
  unit: string;
  difficulty: number;
  skill: string;
  explanation: string;
  score: number;
  options: { text: string; correct: boolean }[];
}
