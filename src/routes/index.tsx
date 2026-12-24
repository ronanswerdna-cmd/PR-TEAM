import { PrBotNative, isAndroidNative } from '@/lib/nativePrBot';
import { createFileRoute, Link } from '@tanstack/react-router';
import { useEffect, useReducer, useRef, useState } from 'react';
import { Activity, ArrowDownLeft, ArrowRight, ArrowUpRight, BookOpen, Check, CheckCheck, ChevronDown, ChevronLeft, ChevronRight, ChevronUp, CircleCheck, Crosshair, DollarSign, ExternalLink, Maximize2, Monitor, Pause, Play, Radio, Repeat2, ShieldCheck, SlidersHorizontal, Square, Terminal, X } from 'lucide-react';
import { Accordion, AccordionContent, AccordionItem, AccordionTrigger } from '@/components/ui/accordion';
import { botReducer, initialBot, metrics, steps } from '@/lib/simulation';
import teamLogo from '@/assets/pr-team-logo.png.asset.json';

export const Route = createFileRoute('/')({
  validateSearch: (search: Record<string, unknown>): { tab?: string } => search['tab'] === 'tutoriels' ? { tab: 'tutoriels' } : {},
  head: () => ({ meta: [
    { title: 'PR TEAM — Contrôle PR TEAM' },
    { name: 'description', content: 'Console mobile de pilotage de micro-tâches. Suivez les étapes, les gains estimés et le journal PR TEAM.' },
    { property: 'og:title', content: 'PR TEAM — Contrôle PR TEAM' },
    { property: 'og:description', content: 'Une console de télémétrie précise pour piloter vos micro-tâches.' },
    { property: 'og:type', content: 'website' }, { name: 'twitter:card', content: 'summary_large_image' },
  ] }), component: Dashboard,
});

interface LogLine { time: string; tag: string; text: string }

function Dashboard() {
  const { tab } = Route.useSearch();
  const tutorials = tab === 'tutoriels';
  const [bot, dispatch] = useReducer(botReducer, initialBot);
  const [osd, setOsd] = useState(false);
  const [ready, setReady] = useState(false);
    const [booting, setBooting] = useState(true);

  useEffect(() => {
    const timer = window.setTimeout(() => setBooting(false), 4000);
    return () => window.clearTimeout(timer);
  }, []);
  const [logs, setLogs] = useState<LogLine[]>([{ time: '— — : — — : — —', tag: 'SYS', text: 'PR TEAM prêt. En attente de démarrage.' }]);
  const journal = useRef<HTMLDivElement>(null);
  const isNative = isAndroidNative();

  const m = metrics(bot);
  const running = bot.status === 'running';
  const paused = bot.status === 'paused';
  const cooldown = bot.status === 'cooldown';
  const active = steps[bot.step] ?? steps[0];
  const status = running ? 'Automatisation en cours' : paused ? 'Séquence en pause' : cooldown ? 'Pause automatique' : 'En attente';

  function addLog(tag: string, text: string) {
    const time = new Date().toLocaleTimeString('fr-FR', { hour12: false });
    setLogs(old => [...old.slice(-49), { time, tag, text }]);
  }

  useEffect(() => { setReady(true); }, []);

  useEffect(() => {
    if (running) addLog(active.tag, active.log);
    if (cooldown && bot.cooldown === 2100) addLog('SYS', '50 boucles atteintes • pause automatique de 35 min');
  }, [bot.step, bot.status]);

  useEffect(() => {
    if (isNative) return;
    if (!running && !cooldown) return;
    const id = window.setTimeout(() => dispatch({ type: 'tick' }), cooldown ? 1000 : bot.step === 7 ? 5000 : 1500);
    return () => window.clearTimeout(id);
  }, [bot, isNative]);

  useEffect(() => { if (journal.current) journal.current.scrollTop = journal.current.scrollHeight; }, [logs, osd]);

  async function start() {
    if (isNative) {
      try {
        addLog('SYS', 'Vérification des permissions Android (OSD & Accessibilité)...');
        await PrBotNative.startBot();
        dispatch({ type: 'start' });
        addLog('OK', 'Pilote natif démarré • Overlay OSD actif');
      } catch (err: any) {
        const msg = err?.message || '';
        if (msg.includes('PERMISSION_OVERLAY_REQUIRED')) {
          addLog('SYS', 'Activez « Superposition sur d’autres applis » pour PR TEAM, puis relancez.');
        } else if (msg.includes('PERMISSION_ACCESSIBILITY_REQUIRED')) {
          addLog('SYS', 'Activez le service d’accessibilité « PR TEAM », puis relancez.');
        } else {
          addLog('SYS', `Erreur démarrage : ${msg}`);
        }
      }
      return;
    }
    setOsd(true);
    dispatch({ type: 'start' });
  }

  function pause() {
    dispatch({ type: 'pause' });
    addLog('SYS', 'Séquence suspendue • progression conservée');
  }

  async function stop() {
    if (isNative) {
      try {
        await PrBotNative.stopBot();
      } catch (e) {
        console.error(e);
      }
    }
    dispatch({ type: 'stop' });
    addLog('SYS', 'Séquence arrêtée • gains conservés');
  }

  function controls(compact = false) {
    return <div className={compact ? 'osd-controls' : 'action-controls'}>
      {(!running && !cooldown) ? <button className={compact ? 'icon-button primary-icon' : 'start-button'} onClick={start} disabled={!ready} aria-label={compact ? 'Démarrer depuis l’OSD' : undefined}><Play size={compact ? 16 : 18} fill="currentColor" />{!compact && (paused ? 'Reprendre l’automatisation' : 'Démarrer l’automatisation')}</button> : <button className={compact ? 'icon-button' : 'pause-button'} onClick={pause} disabled={cooldown} aria-label={compact ? 'Mettre en pause depuis l’OSD' : undefined}><Pause size={compact ? 16 : 18} />{!compact && (cooldown ? `Pause ${Math.floor(bot.cooldown / 60)}:${String(bot.cooldown % 60).padStart(2, '0')}` : 'Pause')}</button>}
      {(compact || bot.status !== 'idle') && <button className={compact ? 'icon-button stop-icon' : 'stop-button'} onClick={stop} aria-label={compact ? 'Arrêter depuis l’OSD' : undefined}><Square size={compact ? 14 : 16} fill="currentColor" />{!compact && 'Arrêter'}</button>}
    </div>;
  }
    if (booting) {
    return (
      <div className="boot-screen">
        <img className="boot-logo" src="/pr-team-logo.png" alt="Logo PR TEAM" />
        <div className="boot-title">PR TEAM<span>.</span></div>
        <div className="boot-sub">INITIALISATION DU PILOTE</div>
        <div className="boot-bar-track">
          <div className="boot-bar-fill" />
        </div>
        <div className="boot-status">CALIBRAGE DU SYSTÈME EN COURS...</div>
      </div>
    );
  }
  return <div className="app-shell">
    <header className="topbar"><div className="topbar-inner"><Link to="/" search={{}} className="brand" aria-label="PR TEAM, accueil"><img className="brand-symbol" src={teamLogo.url} alt="Logo PR TEAM" width={42} height={42} /><span>PR TEAM<span className="brand-dot">.</span></span></Link><div className="topbar-right"><span className="topbar-note">MICRO-TASK AUTOMATION</span><span className="version">v.1.0</span></div></div></header>
    <main className="workspace">
      <div className="breadcrumb"><span>ESPACE DE TRAVAIL</span><ChevronRight size={12} /><span>{tutorials ? 'TUTORIELS' : 'CONSOLE DE CONTRÔLE'}</span><span className="simulation-label"><span className="tiny-dot" /> {isNative ? 'PILOTE ANDROID' : 'MODE SIMULATION'}</span></div>
      <div className="page-heading"><div className="heading-left"><img className="team-icon" src={teamLogo.url} alt="Emblème PR TEAM" width={64} height={64} fetchPriority="high" /><div><h1>PR TEAM</h1><p>Pilote Brave <span>•</span> pr.social/tasks</p></div></div><div className="heading-actions"><span className="brave-badge"><span className="status-dot" />Brave</span><button className={`overlay-button ${osd ? 'selected' : ''}`} onClick={() => setOsd(!osd)} aria-label="Afficher l’Overlay OSD" aria-pressed={osd}><Monitor size={17} /><span>Overlay</span><Maximize2 size={12} /></button></div></div>
      {tutorials ? <section className="tutorial-page"><div className="section-title"><BookOpen size={19} /><h2>Prendre les commandes</h2><span className="small-tag">GUIDE PR TEAM</span></div><p className="tutorial-intro">Comprenez votre console, une étape à la fois.</p><Accordion type="single" collapsible defaultValue="simulation">
        <AccordionItem value="simulation"><AccordionTrigger>01 — Démarrer l’automatisation</AccordionTrigger><AccordionContent>Depuis l’onglet Contrôle, appuyez sur « Démarrer l’automatisation ». Autorisez la superposition d’écran et le service d’accessibilité PR TEAM lors de la première utilisation, puis relancez pour ouvrir l’OSD et démarrer la boucle sur Brave.<button className="tutorial-cta" onClick={start}><Play size={15} />Lancer maintenant</button></AccordionContent></AccordionItem>
        <AccordionItem value="osd"><AccordionTrigger>02 — Lire l’Overlay OSD</AccordionTrigger><AccordionContent>L’Overlay regroupe les gains estimés, le nombre de tâches vérifiées, les boucles et le taux de réussite. Son journal horodaté détaille chaque action effectuée en temps réel.</AccordionContent></AccordionItem>
        <AccordionItem value="pause"><AccordionTrigger>03 — Pause, arrêt et cycles</AccordionTrigger><AccordionContent>Pause conserve l’étape active ; Reprendre continue au même endroit. Arrêter remet la séquence à la première étape sans effacer les gains. Une pause automatique de 35 minutes intervient après 50 boucles, puis un nouveau cycle commence.</AccordionContent></AccordionItem>
        <AccordionItem value="metrics"><AccordionTrigger>04 — Comprendre les métriques</AccordionTrigger><AccordionContent>Une tâche validée ajoute une boucle. Le taux correspond aux tâches vérifiées divisées par les tentatives. Les gains sont une estimation basée sur les tâches validées.</AccordionContent></AccordionItem>
      </Accordion><div className="tutorial-warning"><ShieldCheck size={20} /><p>Configuration requise.<br /><span>Assurez-vous d’être connecté à votre compte pr.social sur Brave et Instagram.</span></p></div></section> : <>
      <div className="dashboard-grid"><section className="status-card"><div className="card-eyebrow"><span><span className="copper-marker" />TÂCHES RÉUSSIES & GAINS</span><span className="live-label"><Radio size={13} /> LIVE</span></div><div className="verified-row"><span>Vérifiées</span><span className="verified-value" data-testid="verified">{bot.verified}<span className="verified-check"><CheckCheck size={25} /></span></span></div><p className="estimated-line">Gains estimés : <strong>${m.gains}</strong><span>•</span> Réussite : <strong>{m.rate}%</strong></p><div className="live-status"><div><div className="status-line"><span className={`status-dot ${running ? 'pulsing' : ''}`} /><strong>{status}</strong></div><p>Cible : <span>pr.social/tasks</span></p>{running && <span className="active-step">{String(bot.step + 1).padStart(2, '0')} / 08 — {active.title}</span>}</div><div className="dpad" aria-hidden="true"><ChevronUp className="up" size={12} /><ChevronLeft className="left" size={12} /><Crosshair className="center" size={15} /><ChevronRight className="right" size={12} /><ChevronDown className="down" size={12} /></div></div><div className="progress-label"><span>Cycle en cours <span className="muted">avant pause 35 min</span></span><strong>{bot.cycle}<span> / 50</span></strong></div><div className="progress-track" role="progressbar" aria-label="Boucles du cycle" aria-valuenow={bot.cycle} aria-valuemin={0} aria-valuemax={50}><div style={{ width: `${bot.cycle / 50 * 100}%` }} /></div>{controls()}<div className="safety-note"><ShieldCheck size={12} /> Séquence calibrée · Pause automatique après 50 boucles</div></section>
      <section className="metric-grid" aria-label="Métriques"><Metric icon={<DollarSign size={20} />} value={`$${m.gains}`} label="Gains estimés" foot="ESTIMATION DU CYCLE" /><Metric icon={<CircleCheck size={20} />} value={`${m.rate}%`} label="Taux de réussite" foot="TÂCHES VÉRIFIÉES" success /><Metric icon={<Repeat2 size={20} />} value={<>{bot.cycle}<span>/50</span></>} label="Boucles cycle" foot="1 TÂCHE = 1 BOUCLE" /><Metric icon={<ArrowRight size={20} />} value={String(m.places)} label="Places prises" foot="TÂCHES NON VÉRIFIÉES" /></section></div>
      <section className="sequence-card"><div className="sequence-heading"><div><div className="section-title"><SlidersHorizontal size={18} /><h2>Séquence calibrée</h2></div><p>1 tâche vérifiée = 1 boucle</p></div><span className="small-tag">8 ÉTAPES</span></div><ol className="steps-list">{steps.map((step, index) => { const isActive = running && bot.step === index; const done = bot.status !== 'idle' && index < bot.step; return <li key={step.title} className={`${isActive ? 'step-active' : ''} ${done ? 'step-done' : ''}`}><span className="step-number">{done ? <Check size={15} /> : String(index + 1).padStart(2, '0')}</span><div className="step-text"><span>{step.title}</span><ArrowRight size={13} /><span className="step-detail">{step.detail}</span></div><span className="step-trailing">{isActive ? <span className="step-running">EN COURS <Activity size={13} /></span> : done ? <CircleCheck size={15} /> : index === 7 ? <span className="wait-label">5s <Repeat2 size={13} /></span> : <span className="step-tick" />}</span></li>; })}</ol><div className="sequence-footer"><Repeat2 size={13} /><span>La séquence se répète automatiquement à chaque boucle.</span><span className="calibrated"><span className="status-dot" /> CALIBRÉ</span></div></section>
      <div className="bottom-info"><div><Terminal size={15} /><span>Tout est sous contrôle.</span><span className="muted"> Le journal détaillé est disponible dans l’Overlay.</span></div><button onClick={() => setOsd(true)}>Ouvrir l’OSD<ArrowUpRight size={14} /></button></div>
      </>}
      <footer className="page-footer"><span>PR TEAM <span className="footer-divider">/</span> AUTOMATION CONSOLE</span><span>créé par <strong>crypto mg</strong><ArrowDownLeft size={12} /></span></footer>
    </main>
    <nav className="bottom-nav" aria-label="Navigation principale"><div><Link to="/" search={{}} className={!tutorials ? 'nav-active' : ''}><SlidersHorizontal size={18} />Contrôle{!tutorials && <span className="nav-indicator" />}</Link><Link to="/" search={{ tab: 'tutoriels' }} className={tutorials ? 'nav-active' : ''}><BookOpen size={18} />Tutoriels{tutorials && <span className="nav-indicator" />}</Link></div><span className="nav-system"><span className="status-dot" /> SYSTÈME PRÊT</span></nav>
    {osd && <aside className="osd" aria-label="PR TEAM OSD"><div className="osd-header"><div><img className="osd-logo" src={teamLogo.url} alt="Logo PR TEAM OSD" width={28} height={28} /><span className="status-dot" /><strong>PR TEAM <span>// OSD</span></strong></div><div>{controls(true)}<button className="icon-button" onClick={() => setOsd(false)} aria-label="Fermer l’OSD"><X size={18} /></button></div></div><div className="osd-metrics"><div>GAINS<strong>${m.gains}</strong></div><div>VÉRIF.<strong>{bot.verified}</strong></div><div>BOUCLE<strong>{bot.cycle}/50</strong></div><div>TAUX<strong>{m.rate}%</strong></div></div><div className="osd-step"><span>ÉTAPE : [{bot.step + 1}/8]</span> {active.title}<span className="osd-state">{status}</span></div><div className="osd-target"><Crosshair size={12} />CIBLE <span>pr.social/tasks</span><ExternalLink size={11} /></div><div className="terminal-title"><Terminal size={12} />JOURNAL TEMPS RÉEL<span>{isNative ? 'NATIF' : 'SIMULATION'}</span></div><div className="terminal-log" ref={journal} role="log" aria-label="Journal temps réel">{logs.map((log, i) => <div key={`${i}-${log.time}`}><time>{log.time}</time><span className={log.tag === 'OK' ? 'log-success' : 'log-tag'}>[{log.tag}]</span><span>{log.text}</span></div>)}</div><div className="osd-footer"><span className="tiny-dot" /> SESSION LOCALE <span>PR TEAM / v.1.0</span></div></aside>}
  </div>;
}

function Metric({ icon, value, label, foot, success = false }: { icon: React.ReactNode; value: React.ReactNode; label: string; foot: string; success?: boolean }) {
  return <article className={`metric-card ${success ? 'metric-success' : ''}`}><div className="metric-top"><span className="metric-icon">{icon}</span><ArrowUpRight size={13} /></div><strong className="metric-value">{value}</strong><p>{label}</p><span className="metric-foot">{foot}</span></article>;
}
