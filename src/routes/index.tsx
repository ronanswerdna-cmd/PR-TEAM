import { PrBotNative, isAndroidNative } from '@/lib/nativePrBot';
import { createFileRoute } from '@tanstack/react-router';
import { useEffect, useReducer, useRef, useState } from 'react';
import { Activity, ArrowDownLeft, ArrowRight, ArrowUpRight, BookOpen, Check, CheckCheck, ChevronDown, ChevronLeft, ChevronRight, ChevronUp, CircleCheck, Crosshair, DollarSign, ExternalLink, Globe, Instagram, Maximize2, Monitor, Pause, Play, Radio, RefreshCw, Repeat2, ShieldCheck, SlidersHorizontal, Square, Terminal, X } from 'lucide-react';
import { Accordion, AccordionContent, AccordionItem, AccordionTrigger } from '@/components/ui/accordion';
import { botReducer, initialBot, metrics, steps } from '@/lib/simulation';

export const Route = createFileRoute('/')({
  head: () => ({ meta: [
    { title: 'PR TEAM — Console Native' },
    { name: 'description', content: 'Console Android native de pilotage de micro-tâches PR TEAM.' },
  ] }),
  component: Dashboard,
});

interface LogLine { time: string; tag: string; text: string }
type ActiveTab = 'console' | 'prsocial' | 'instagram' | 'tutoriels';

function Dashboard() {
  const [activeTab, setActiveTab] = useState<ActiveTab>('console');
  const [bot, dispatch] = useReducer(botReducer, initialBot);
  const [nativeStats, setNativeStats] = useState({
    isRunning: false,
    isPaused: false,
    step: 1,
    stepTitle: 'En attente',
    statusFlow: 'Prêt au démarrage',
    currentBalance: 0,
    gainPerHour: 0,
    verifiedCount: 0,
    failedCount: 0,
    successRate: 0,
  });
  const [osd, setOsd] = useState(false);
  const [ready, setReady] = useState(false);
  const [booting, setBooting] = useState(true);
  const [logs, setLogs] = useState<LogLine[]>([{ time: '— — : — — : — —', tag: 'SYS', text: 'PR TEAM prêt. Connectez vos comptes dans PR.Social et Instagram.' }]);
  const journal = useRef<HTMLDivElement>(null);
  const isNative = isAndroidNative();

  const m = metrics(bot);
  const running = isNative ? (nativeStats.isRunning && !nativeStats.isPaused) : bot.status === 'running';
  const paused = isNative ? (nativeStats.isRunning && nativeStats.isPaused) : bot.status === 'paused';
  const cooldown = !isNative && bot.status === 'cooldown';
  const currentStepIdx = isNative ? Math.max(0, Math.min(7, nativeStats.step - 1)) : bot.step;
  const active = steps[currentStepIdx] ?? steps[0];
  const status = isNative
    ? nativeStats.statusFlow
    : (running ? 'Automatisation en cours' : paused ? 'Séquence en pause' : cooldown ? 'Pause automatique' : 'En attente');

  const displayVerified = isNative ? nativeStats.verifiedCount : bot.verified;
  const displayBalance = isNative ? nativeStats.currentBalance.toFixed(4) : m.gains;
  const displayRate = isNative ? nativeStats.successRate : m.rate;
  const displayPlaces = isNative ? nativeStats.failedCount : m.places;
  const displayCycle = isNative ? (nativeStats.verifiedCount % 50) : bot.cycle;

  function addLog(tag: string, text: string) {
    const time = new Date().toLocaleTimeString('fr-FR', { hour12: false });
    setLogs(old => [...old.slice(-49), { time, tag, text }]);
  }
  useEffect(() => {
    setReady(true);
    const timer = window.setTimeout(() => setBooting(false), 4000);
    return () => window.clearTimeout(timer);
  }, []);

  useEffect(() => {
    if (!isNative || booting) return;
    if (activeTab === 'prsocial' || activeTab === 'instagram') {
      PrBotNative.showBrowser({ target: activeTab }).catch(() => {});
    } else {
      PrBotNative.hideBrowser().catch(() => {});
    }
  }, [activeTab, isNative, booting]);

  useEffect(() => {
    if (!isNative) return;
    const interval = window.setInterval(async () => {
      try {
        const s = await PrBotNative.getStatus();
        setNativeStats(s);
      } catch {}
    }, 1000);
    return () => window.clearInterval(interval);
  }, [isNative]);

  useEffect(() => {
    if (isNative) return;
    if (running) addLog(active.tag, active.log);
    if (cooldown && bot.cooldown === 2100) addLog('SYS', '50 boucles atteintes • pause automatique de 35 min');
  }, [bot.step, bot.status, isNative]);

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
        addLog('SYS', 'Démarrage du moteur Double WebView en arrière-plan...');
        await PrBotNative.startBot();
        addLog('OK', 'Moteur actif • Fenêtre flottante OSD lancée');
      } catch (err: any) {
        const msg = err?.message || '';
        if (msg.includes('PERMISSION_OVERLAY_REQUIRED')) {
          addLog('SYS', 'Activez « Superposition sur d’autres applis » pour PR TEAM, puis relancez.');
        } else {
          addLog('SYS', `Info démarrage : ${msg}`);
        }
      }
      return;
    }
    setOsd(true);
    dispatch({ type: 'start' });
  }

  async function pause() {
    if (isNative) {
      await PrBotNative.pauseBot().catch(() => {});
      addLog('SYS', 'Bascule Pause / Reprise envoyée au moteur');
      return;
    }
    dispatch({ type: 'pause' });
    addLog('SYS', 'Séquence suspendue • progression conservée');
  }

  async function stop() {
    if (isNative) {
      await PrBotNative.stopBot().catch(() => {});
      addLog('SYS', 'Moteur arrêté • sessions conservées');
      return;
    }
    dispatch({ type: 'stop' });
    addLog('SYS', 'Séquence arrêtée • gains conservés');
  }

  function controls(compact = false) {
    return <div className={compact ? 'osd-controls' : 'action-controls'}>
      {(!running && !cooldown) ? <button className={compact ? 'icon-button primary-icon' : 'start-button'} onClick={start} disabled={!ready}><Play size={compact ? 16 : 18} fill="currentColor" />{!compact && (paused ? 'Reprendre le moteur' : 'Démarrer le moteur')}</button> : <button className={compact ? 'icon-button' : 'pause-button'} onClick={pause} disabled={cooldown}><Pause size={compact ? 16 : 18} />{!compact && (cooldown ? `Pause ${Math.floor(bot.cooldown / 60)}:${String(bot.cooldown % 60).padStart(2, '0')}` : 'Pause')}</button>}
      {(compact || running || paused) && <button className={compact ? 'icon-button stop-icon' : 'stop-button'} onClick={stop}><Square size={compact ? 14 : 16} fill="currentColor" />{!compact && 'Arrêter'}</button>}
    </div>;
  }
  if (booting) {
    return (
      <div className="boot-screen">
        <img className="boot-logo" src="/pr-team-logo.png" alt="Logo PR TEAM" />
        <div className="boot-title">PR TEAM<span>.</span></div>
        <div className="boot-sub">INITIALISATION DU DOUBLE NAVIGATEUR</div>
        <div className="boot-bar-track">
          <div className="boot-bar-fill" />
        </div>
        <div className="boot-status">CHARGEMENT DU MOTEUR NATIF...</div>
      </div>
    );
  }

  const isBrowserTab = activeTab === 'prsocial' || activeTab === 'instagram';

  return <div className="app-shell">
    <header className="topbar">
      <div className="topbar-inner">
        <div className="brand" onClick={() => setActiveTab('console')}>
          <img className="brand-symbol" src="/pr-team-logo.png" alt="Logo PR TEAM" width={42} height={42} />
          <span>PR TEAM<span className="brand-dot">.</span></span>
        </div>
        <div className="topbar-right">
          {isBrowserTab ? (
            <button
              className="overlay-button"
              onClick={() => isNative && PrBotNative.reloadBrowser({ target: activeTab })}
            >
              <RefreshCw size={15} />
              <span>Actualiser</span>
            </button>
          ) : (
            <>
              <span className="topbar-note">MOTEUR ARRIÈRE-PLAN</span>
              <span className="version">v.2.0</span>
            </>
          )}
        </div>
      </div>
    </header>

    {isBrowserTab ? (
      <div className="browser-viewport-bar">
        <span className="status-dot" />
        <span>
          {activeTab === 'prsocial'
            ? 'NAVIGATEUR INTERNE • https://pr.social'
            : 'NAVIGATEUR INTERNE • INSTAGRAM (ÉCONOMIE DATA 95%)'}
        </span>
      </div>
    ) : (
      <main className="workspace">
        <div className="breadcrumb">
          <span>ESPACE DE TRAVAIL</span>
          <ChevronRight size={12} />
          <span>{activeTab === 'tutoriels' ? 'GUIDE D’UTILISATION' : 'CONSOLE DE CONTRÔLE'}</span>
          <span className="simulation-label"><span className="tiny-dot" /> {isNative ? 'DOUBLE WEBVIEW' : 'APERÇU WEB'}</span>
        </div>

        <div className="page-heading">
          <div className="heading-left">
            <img className="team-icon" src="/pr-team-logo.png" alt="Emblème PR TEAM" width={64} height={64} />
            <div>
              <h1>PR TEAM</h1>
              <p>Double WebView <span>•</span> Arrière-plan actif</p>
            </div>
          </div>
          <div className="heading-actions">
            <span className="brave-badge"><span className="status-dot" />{running ? 'Actif' : 'Prêt'}</span>
            <button className={`overlay-button ${osd ? 'selected' : ''}`} onClick={() => setOsd(!osd)} aria-label="Afficher l’Overlay OSD">
              <Monitor size={17} />
              <span>OSD</span>
              <Maximize2 size={12} />
            </button>
          </div>
        </div>

        {activeTab === 'tutoriels' ? (
          <section className="tutorial-page">
            <div className="section-title"><BookOpen size={19} /><h2>Guide de démarrage rapide</h2><span className="small-tag">PR TEAM</span></div>
            <p className="tutorial-intro">Configurez vos deux navigateurs intégrés en moins d’une minute.</p>
            <Accordion type="single" collapsible defaultValue="step1">
              <AccordionItem value="step1">
                <AccordionTrigger>01 — Connecter votre compte PR.Social</AccordionTrigger>
                <AccordionContent>Ouvrez l’onglet <strong>PR.Social</strong> en bas de l’écran et connectez-vous à votre compte sur <code>pr.social/tasks</code>. Votre session reste enregistrée automatiquement.</AccordionContent>
              </AccordionItem>
              <AccordionItem value="step2">
                <AccordionTrigger>02 — Connecter votre compte Instagram</AccordionTrigger>
                <AccordionContent>Ouvrez l’onglet <strong>Instagram</strong> en bas et connectez le compte Instagram qui effectuera les abonnements. Les images et vidéos sont bloquées automatiquement pour économiser vos données mobiles.</AccordionContent>
              </AccordionItem>
              <AccordionItem value="step3">
                <AccordionTrigger>03 — Lancer le moteur en arrière-plan</AccordionTrigger>
                <AccordionContent>Revenez dans <strong>Console</strong> et appuyez sur <strong>Démarrer le moteur</strong>. Autorisez la superposition d’écran et l’exemption de batterie pour que le bot continue même écran verrouillé.</AccordionContent>
              </AccordionItem>
            </Accordion>
            <div className="tutorial-warning">
              <ShieldCheck size={20} />
              <p>Économie de données activée.<br /><span>Le navigateur Instagram bloque les médias lourds (images/vidéos) pour accélérer les tâches.</span></p>
            </div>
          </section>
        ) : (
          <>
            <div className="dashboard-grid">
              <section className="status-card">
                <div className="card-eyebrow">
                  <span><span className="copper-marker" />TÂCHES RÉUSSIES & SOLDE</span>
                  <span className="live-label"><Radio size={13} /> LIVE</span>
                </div>
                <div className="verified-row">
                  <span>Vérifiées</span>
                  <span className="verified-value">{displayVerified}<span className="verified-check"><CheckCheck size={25} /></span></span>
                </div>
                <p className="estimated-line">
                  Solde : <strong>${displayBalance}</strong><span>•</span> Réussite : <strong>{displayRate}%</strong>
                </p>
                <div className="live-status">
                  <div>
                    <div className="status-line">
                      <span className={`status-dot ${running ? 'pulsing' : ''}`} />
                      <strong>{status}</strong>
                    </div>
                    <p>Cible : <span>pr.social/tasks + Instagram</span></p>
                    {running && <span className="active-step">{String(currentStepIdx + 1).padStart(2, '0')} / 08 — {isNative ? nativeStats.stepTitle : active.title}</span>}
                  </div>
                  <div className="dpad" aria-hidden="true">
                    <ChevronUp className="up" size={12} /><ChevronLeft className="left" size={12} /><Crosshair className="center" size={15} /><ChevronRight className="right" size={12} /><ChevronDown className="down" size={12} />
                  </div>
                </div>
                <div className="progress-label">
                  <span>Cycle en cours <span className="muted">avant pause sécurité</span></span>
                  <strong>{displayCycle}<span> / 50</span></strong>
                </div>
                <div className="progress-track">
                  <div style={{ width: `${(displayCycle / 50) * 100}%` }} />
                </div>
                {controls()}
                <div className="safety-note"><ShieldCheck size={12} /> Double WebView • Exécution en arrière-plan activée</div>
              </section>

              <section className="metric-grid" aria-label="Métriques">
                <Metric icon={<DollarSign size={20} />} value={`$${displayBalance}`} label="Solde PR.Social" foot="LECTURE EN DIRECT" />
                <Metric icon={<CircleCheck size={20} />} value={`${displayRate}%`} label="Taux de réussite" foot="TÂCHES VÉRIFIÉES" success />
                <Metric icon={<Repeat2 size={20} />} value={<>{displayCycle}<span>/50</span></>} label="Boucles cycle" foot="1 TÂCHE = 1 BOUCLE" />
                <Metric icon={<ArrowRight size={20} />} value={String(displayPlaces)} label="Places prises" foot="TÂCHES IGNORÉES" />
              </section>
            </div>

            <section className="sequence-card">
              <div className="sequence-heading">
                <div>
                  <div className="section-title"><SlidersHorizontal size={18} /><h2>Séquence calibrée</h2></div>
                  <p>14s profil IG • 5s attente • Vérification auto</p>
                </div>
                <span className="small-tag">8 ÉTAPES</span>
              </div>
              <ol className="steps-list">
                {steps.map((step, index) => {
                  const isActive = running && currentStepIdx === index;
                  const done = (running || paused) && index < currentStepIdx;
                  return (
                    <li key={step.title} className={`${isActive ? 'step-active' : ''} ${done ? 'step-done' : ''}`}>
                      <span className="step-number">{done ? <Check size={15} /> : String(index + 1).padStart(2, '0')}</span>
                      <div className="step-text">
                        <span>{step.title}</span>
                        <ArrowRight size={13} />
                        <span className="step-detail">{step.detail}</span>
                      </div>
                      <span className="step-trailing">
                        {isActive ? <span className="step-running">EN COURS <Activity size={13} /></span> : done ? <CircleCheck size={15} /> : <span className="step-tick" />}
                      </span>
                    </li>
                  );
                })}
              </ol>
              <div className="sequence-footer">
                <Repeat2 size={13} />
                <span>Boucle autonome en arrière-plan avec reprise automatique.</span>
                <span className="calibrated"><span className="status-dot" /> CALIBRÉ</span>
              </div>
            </section>
          </>
        )}
        <footer className="page-footer">
          <span>PR TEAM <span className="footer-divider">/</span> NATIVE ENGINE</span>
          <span>créé par <strong>crypto mg</strong><ArrowDownLeft size={12} /></span>
        </footer>
      </main>
    )}

    <nav className="bottom-nav bottom-nav-4" aria-label="Navigation principale">
      <div>
        <button className={activeTab === 'console' ? 'nav-active' : ''} onClick={() => setActiveTab('console')}>
          <SlidersHorizontal size={18} />
          <span>Console</span>
          {activeTab === 'console' && <span className="nav-indicator" />}
        </button>
        <button className={activeTab === 'prsocial' ? 'nav-active' : ''} onClick={() => setActiveTab('prsocial')}>
          <Globe size={18} />
          <span>PR.Social</span>
          {activeTab === 'prsocial' && <span className="nav-indicator" />}
        </button>
        <button className={activeTab === 'instagram' ? 'nav-active' : ''} onClick={() => setActiveTab('instagram')}>
          <Instagram size={18} />
          <span>Instagram</span>
          {activeTab === 'instagram' && <span className="nav-indicator" />}
        </button>
        <button className={activeTab === 'tutoriels' ? 'nav-active' : ''} onClick={() => setActiveTab('tutoriels')}>
          <BookOpen size={18} />
          <span>Guide</span>
          {activeTab === 'tutoriels' && <span className="nav-indicator" />}
        </button>
      </div>
    </nav>

    {osd && (
      <aside className="osd" aria-label="PR TEAM OSD">
        <div className="osd-header">
          <div>
            <img className="osd-logo" src="/pr-team-logo.png" alt="Logo PR TEAM OSD" width={28} height={28} />
            <span className="status-dot" />
            <strong>PR TEAM <span>// OSD</span></strong>
          </div>
          <div>
            {controls(true)}
            <button className="icon-button" onClick={() => setOsd(false)} aria-label="Fermer l’OSD">
              <X size={18} />
            </button>
          </div>
        </div>
        <div className="osd-metrics">
          <div>SOLDE<strong>${displayBalance}</strong></div>
          <div>VÉRIF.<strong>{displayVerified}</strong></div>
          <div>BOUCLE<strong>{displayCycle}/50</strong></div>
          <div>TAUX<strong>{displayRate}%</strong></div>
        </div>
        <div className="osd-step">
          <span>ÉTAPE : [{currentStepIdx + 1}/8]</span> {isNative ? nativeStats.stepTitle : active.title}
          <span className="osd-state">{status}</span>
        </div>
        <div className="osd-target">
          <Crosshair size={12} />CIBLE <span>pr.social/tasks</span><ExternalLink size={11} />
        </div>
        <div className="terminal-title">
          <Terminal size={12} />JOURNAL TEMPS RÉEL<span>{isNative ? 'NATIF' : 'APERÇU'}</span>
        </div>
        <div className="terminal-log" ref={journal} role="log" aria-label="Journal temps réel">
          {logs.map((log, i) => (
            <div key={`${i}-${log.time}`}>
              <time>{log.time}</time>
              <span className={log.tag === 'OK' ? 'log-success' : 'log-tag'}>[{log.tag}]</span>
              <span>{log.text}</span>
            </div>
          ))}
        </div>
        <div className="osd-footer">
          <span className="tiny-dot" /> SESSION LOCALE <span>PR TEAM / v.2.0</span>
        </div>
      </aside>
    )}
  </div>;
}

function Metric({ icon, value, label, foot, success = false }: { icon: React.ReactNode; value: React.ReactNode; label: string; foot: string; success?: boolean }) {
  return (
    <article className={`metric-card ${success ? 'metric-success' : ''}`}>
      <div className="metric-top">
        <span className="metric-icon">{icon}</span>
        <ArrowUpRight size={13} />
      </div>
      <strong className="metric-value">{value}</strong>
      <p>{label}</p>
      <span className="metric-foot">{foot}</span>
    </article>
  );
}
