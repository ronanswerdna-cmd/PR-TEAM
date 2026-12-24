import { describe, expect, it } from 'vitest';
import { botReducer, initialBot, metrics, steps } from './simulation';
describe('Simulation PR BOT', () => {
  it('débute avec les métriques demandées', () => { expect(metrics(initialBot)).toEqual({ gains: '0.0067', rate: 25, places: 9 }); });
  it('déroule huit étapes et compte une seule boucle par tâche vérifiée', () => {
    let state = botReducer(initialBot, { type: 'start' });
    expect(steps).toHaveLength(8);
    for (let i = 0; i < 6; i++) state = botReducer(state, { type: 'tick' });
    expect(state.verified).toBe(3);
    state = botReducer(state, { type: 'tick' });
    expect(state.verified).toBe(4); expect(state.cycle).toBe(4); expect(state.step).toBe(7);
    state = botReducer(state, { type: 'tick' });
    expect(state.step).toBe(0); expect(state.verified).toBe(4);
  });
  it('pause sans avancer et reprend à la même étape', () => {
    const running = { ...initialBot, status: 'running' as const, step: 3 };
    const paused = botReducer(running, { type: 'pause' });
    expect(botReducer(paused, { type: 'tick' })).toEqual(paused);
    expect(botReducer(paused, { type: 'start' })).toEqual(running);
  });
  it('arrête la séquence sans effacer les gains', () => {
    const stopped = botReducer({ ...initialBot, status: 'running', step: 5 }, { type: 'stop' });
    expect(stopped.status).toBe('idle'); expect(stopped.step).toBe(0); expect(stopped.verified).toBe(3);
    expect(botReducer(stopped, { type: 'tick' })).toEqual(stopped);
  });
  it('respecte la pause de 35 minutes après 50 boucles', () => {
    const state = botReducer({ ...initialBot, status: 'running', step: 6, cycle: 49 }, { type: 'tick' });
    expect(state.status).toBe('cooldown'); expect(state.cooldown).toBe(2100); expect(state.cycle).toBe(50);
    expect(botReducer(state, { type: 'start' })).toEqual(state);
    expect(botReducer({ ...state, cooldown: 1 }, { type: 'tick' })).toMatchObject({ status: 'running', cycle: 0, step: 0 });
  });
});
