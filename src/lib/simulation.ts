export const steps = [
  { title: 'Ouverture navigateur', detail: 'pr.social/tasks', tag: 'NAV', log: 'Ouverture Brave → pr.social/tasks' },
  { title: 'Sélection tâche', detail: 'détection OCR', tag: 'OCR', log: 'Tâche détectée • zone de clic calibrée' },
  { title: 'Lancement tâche', detail: 'clic Commencer', tag: 'OCR', log: 'Clic « Commencer »' },
  { title: 'Ouverture profil', detail: 'Instagram', tag: 'NAV', log: 'Ouverture du profil Instagram' },
  { title: 'Abonnement IG', detail: 'clic Suivre', tag: 'IG', log: 'Clic « Suivre » • abonnement simulé' },
  { title: 'Retour tâches', detail: 'vérification statut', tag: 'NAV', log: 'Retour tâches • statut contrôlé' },
  { title: 'Validation tâche', detail: 'clic Vérifier mon abonnement', tag: 'OK', log: 'Clic « Vérifier mon abonnement » • tâche vérifiée' },
  { title: 'Tâche suivante', detail: 'attente 5s + boucle', tag: 'WAIT', log: 'Attente 5s avant la prochaine boucle' },
] as const;
export type Status = 'idle' | 'running' | 'paused' | 'cooldown';
export interface BotState { status: Status; step: number; verified: number; cycle: number; attempts: number; cooldown: number }
export const initialBot: BotState = { status: 'idle', step: 0, verified: 3, cycle: 3, attempts: 12, cooldown: 0 };
export type BotAction = { type: 'start' | 'pause' | 'stop' | 'tick' };
export function botReducer(state: BotState, action: BotAction): BotState {
  if (action.type === 'start') return state.status === 'cooldown' ? state : { ...state, status: 'running' };
  if (action.type === 'pause') return state.status === 'running' ? { ...state, status: 'paused' } : state;
  if (action.type === 'stop') return { ...state, status: 'idle', step: 0, cooldown: 0, cycle: state.cycle >= 50 ? 0 : state.cycle };
  if (state.status === 'cooldown') return state.cooldown > 1 ? { ...state, cooldown: state.cooldown - 1 } : { ...state, status: 'running', cycle: 0, step: 0, cooldown: 0 };
  if (state.status !== 'running') return state;
  if (state.step === 6) {
    const cycle = state.cycle + 1;
    return { ...state, step: 7, verified: state.verified + 1, attempts: state.attempts + 1, cycle, ...(cycle >= 50 ? { status: 'cooldown' as const, cooldown: 35 * 60 } : {}) };
  }
  return { ...state, step: (state.step + 1) % 8 };
}
export function metrics(state: BotState) { return { gains: (state.verified * (0.0067 / 3)).toFixed(4), rate: Math.round(state.verified / state.attempts * 100), places: state.attempts - state.verified }; }
