package com.prteam.bot;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.ByteArrayInputStream;
import java.util.Locale;

public class BotEngineService extends Service {
    public static BotEngineService instance;

    public WebView prSocialWebView;
    public WebView instagramWebView;

    private PowerManager.WakeLock wakeLock;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean isOpeningInstagram = false;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        acquireWakeLock();
        startForegroundNotification();
        initWebViews();
    }

    private void acquireWakeLock() {
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (pm != null) {
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PRTeam::BotWakeLock");
            wakeLock.acquire(12 * 60 * 60 * 1000L);
        }
    }

    private void startForegroundNotification() {
        String channelId = "pr_team_engine_channel";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                channelId, "PR TEAM Moteur Arrière-Plan", NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            ? new Notification.Builder(this, channelId)
            : new Notification.Builder(this);

        Notification notification = builder
            .setContentTitle("PR TEAM • Moteur Actif")
            .setContentText("Exécution automatique pr.social en arrière-plan")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .build();
        startForeground(102, notification);
    }

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    private void initWebViews() {
        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);

        // 1. WebView PR.Social
        prSocialWebView = new WebView(getApplicationContext());
        configureCommonSettings(prSocialWebView, false);
        cookieManager.setAcceptThirdPartyCookies(prSocialWebView, true);
        prSocialWebView.addJavascriptInterface(new AndroidBridge(), "AndroidBridge");
        prSocialWebView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if (url != null && url.contains("pr.social")) {
                    injectPrSocialScript();
                }
            }
        });
        prSocialWebView.loadUrl("https://pr.social");

        // 2. WebView Instagram (avec blocage médias 95% data saver)
        instagramWebView = new WebView(getApplicationContext());
        configureCommonSettings(instagramWebView, true);
        cookieManager.setAcceptThirdPartyCookies(instagramWebView, true);
        instagramWebView.addJavascriptInterface(new AndroidBridge(), "AndroidBridge");
        instagramWebView.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                if (BotState.dataSaverEnabled && request != null && request.getUrl() != null) {
                    String u = request.getUrl().toString().toLowerCase(Locale.ROOT);
                    if (u.matches(".*\\.(jpg|jpeg|png|gif|webp|avif|mp4|webm|m4v)(\\?.*)?$") || u.contains("/video/")) {
                        return new WebResourceResponse("text/plain", "UTF-8", new ByteArrayInputStream(new byte[0]));
                    }
                }
                return super.shouldInterceptRequest(view, request);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if (url != null && url.contains("instagram.com") && !url.equals("about:blank")) {
                    injectInstagramScript();
                }
            }
        });
        instagramWebView.loadUrl("https://instagram.com");
    }
    @SuppressLint("SetJavaScriptEnabled")
    private void configureCommonSettings(WebView wv, boolean blockImages) {
        WebSettings s = wv.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setUserAgentString("Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36");
        if (blockImages && BotState.dataSaverEnabled) {
            s.setLoadsImagesAutomatically(false);
            s.setBlockNetworkImage(true);
        }
    }

    public void startAutomation() {
        BotState.isRunning = true;
        BotState.isPaused = false;
        BotState.sessionStartTime = System.currentTimeMillis();
        BotState.addLog("[SYS] Moteur Double WebView démarré.");
        if (prSocialWebView != null) {
            prSocialWebView.evaluateJavascript("if(window.__prTeamStart) window.__prTeamStart();", null);
        }
    }

    public void pauseAutomation() {
        BotState.isPaused = !BotState.isPaused;
        BotState.addLog(BotState.isPaused ? "[SYS] Automatisation en pause." : "[SYS] Reprise.");
        if (prSocialWebView != null) {
            prSocialWebView.evaluateJavascript("if(window.__prTeamSetPause) window.__prTeamSetPause(" + BotState.isPaused + ");", null);
        }
    }

    public void stopAutomation() {
        BotState.reset();
        if (prSocialWebView != null) {
            prSocialWebView.evaluateJavascript("if(window.__prTeamStop) window.__prTeamStop();", null);
        }
        if (instagramWebView != null) {
            instagramWebView.loadUrl("about:blank");
        }
    }

    private void injectInstagramScript() {
        String js = "(function(){" +
            "if(window.__igInjected) return; window.__igInjected = true;" +
            "const st=document.createElement('style');" +
            "st.textContent='img,video,picture,canvas{display:none!important;width:0!important;height:0!important;}*{animation:none!important;transition:none!important;}';" +
            "(document.head||document.documentElement).appendChild(st);" +
            "if(!window.AndroidBridge || !window.AndroidBridge.isBotRunning()) return;" +
            "window.AndroidBridge.updateStep(5,'Abonnement IG (14s)','Instagram','Attente 14s sur le profil IG...');" +
            "setTimeout(function(){" +
            "  if(!window.AndroidBridge.isBotRunning()) return;" +
            "  const btns=document.querySelectorAll('button,div[role=\"button\"],a[role=\"button\"]');" +
            "  let clicked=false;" +
            "  for(const el of btns){" +
            "    const t=(el.innerText||el.textContent||'').trim();" +
            "    if(/^(suivre|follow|s'abonner|s’abonner)$/i.test(t)){" +
            "      const c=el.closest('button,[role=\"button\"]')||el;" +
            "      if(!c.disabled){ c.click(); clicked=true; break; }" +
            "    }" +
            "  }" +
            "  window.AndroidBridge.log(clicked ? '[IG] Clic sur Suivre effectué.' : '[IG] Bouton Suivre non trouvé.');" +
            "  setTimeout(function(){ window.AndroidBridge.onInstagramDone(clicked); }, 900);" +
            "}, 14000);" +
            "})();";
        instagramWebView.evaluateJavascript(js, null);
    }

    private void injectPrSocialScript() {
        String js = "(function(){" +
            "if(window.__prInjected) return; window.__prInjected = true;" +
            "const sleep = ms => new Promise(r => setTimeout(r, ms));" +
            "let running = false, paused = false, waitingIg = false, lastRefresh = Date.now();" +
            "window.__prTeamSetPause = p => { paused = p; };" +
            "window.__prTeamStop = () => { running = false; waitingIg = false; };" +
            "window.__onIgCompleted = ok => { waitingIg = false; };" +
            "function readBal(){" +
            "  const m = document.body.innerText.match(/Aujourd['’]hui\\s*\\$?([\\d.]+)/i) || document.body.innerText.match(/\\$([\\d.]+)/);" +
            "  if(m){ const v=parseFloat(m[1]); if(!isNaN(v)) window.AndroidBridge.updateBalance(v); }" +
            "}" +
            "function getModal(){" +
            "  const panels=[...document.querySelectorAll('.tk-m,[role=\"dialog\"],div[class*=\"modal\"],div[class*=\"sheet\"]')];" +
            "  for(let i=panels.length-1;i>=0;i--){" +
            "    const txt=(panels[i].innerText||'').toLowerCase();" +
            "    if(/abonnement sur|toutes les places|commencer|vérifier mon abonnement|en vérification/i.test(txt)) return panels[i];" +
            "  }" +
            "  return null;" +
            "}" +
            "function closeModal(){" +
            "  const sc=getModal()||document;" +
            "  const b=sc.querySelector('button[data-action=\"close\"]')||[...sc.querySelectorAll('button')].find(x=>/^(×|✕|x)$/i.test((x.innerText||'').trim()));" +
            "  if(b) b.click();" +
            "}" +
            "async function loop(){" +
            "  while(running){" +
            "    readBal();" +
            "    if(paused){ window.AndroidBridge.updateStep(1,'En pause','pr.social/tasks','Automatisation en pause'); await sleep(800); continue; }" +
            "    const bodyTxt=(document.body.innerText||'').toLowerCase();" +
            "    if(/limite horaire atteinte|une pause pour protéger vos comptes/i.test(bodyTxt)){" +
            "      window.AndroidBridge.updateStep(1,'Limite horaire','pr.social','Pause protection compte (60s)...');" +
            "      await sleep(15000); continue;" +
            "    }" +
            "    const sc=getModal();" +
            "    if(sc){" +
            "      const mTxt=(sc.innerText||'').toLowerCase();" +
            "      if(/toutes les places sont prises|en vérification/i.test(mTxt) && !/vérifier mon abonnement/i.test(mTxt)){" +
            "        if(/toutes les places sont prises/i.test(mTxt)) window.AndroidBridge.incFailed();" +
            "        closeModal(); await sleep(1000); continue;" +
            "      }" +
            "    }" +
            "    if(Date.now()-lastRefresh > 30000){ lastRefresh=Date.now(); location.reload(); return; }" +
            "    window.AndroidBridge.updateStep(2,'Sélection tâche','pr.social/tasks','Recherche Abonnement sur Instagram...');" +
            "    const rows=[...document.querySelectorAll('button,div[role=\"button\"],.row,a')];" +
            "    let targetRow=null, isResume=false, bestPlaces=-1;" +
            "    for(const r of rows){" +
            "      const t=(r.innerText||'').toLowerCase();" +
            "      if(t.length<10 || (t.match(/abonnement sur instagram/g)||[]).length>1) continue;" +
            "      if(/abonnement sur instagram/i.test(t) && !/j['’]aime|commentaire|telegram|tiktok|youtube|facebook/i.test(t)){" +
            "        if(t.includes('en cours') || t.includes('continuer')){ targetRow=r; isResume=true; break; }" +
            "        const pm=t.match(/places?\\s*:\\s*(\\d+)/i); const pl=pm?parseInt(pm[1],10):0;" +
            "        if(pl>bestPlaces){ bestPlaces=pl; targetRow=r; }" +
            "      }" +
            "    }" +
            "    if(!targetRow){ await sleep(2500); continue; }" +
            "    lastRefresh=Date.now();" +
            "    if(isResume){" +
            "      const cb=[...targetRow.querySelectorAll('button,a,[role=\"button\"]')].find(x=>/continuer/i.test((x.innerText||'').trim()));" +
            "      (cb||targetRow).click();" +
            "    } else { targetRow.click(); }" +
            "    await sleep(900);" +
            "    if(!isResume){" +
            "      const startBtn=document.querySelector('button[data-go=\"start\"]');" +
            "      if(startBtn && !startBtn.disabled){" +
            "        window.AndroidBridge.updateStep(3,'Lancement tâche','pr.social/tasks','Clic sur Commencer...');" +
            "        startBtn.click(); await sleep(1800);" +
            "      }" +
            "    }" +
            "    const mAfter=getModal();" +
            "    if(mAfter && /toutes les places sont prises/i.test(mAfter.innerText||'')){" +
            "      window.AndroidBridge.incFailed(); closeModal(); await sleep(900); continue;" +
            "    }" +
            "    if(!isResume){" +
            "      const link=document.querySelector('a[data-go=\"do-open\"]')||document.querySelector('a[href*=\"instagram.com\"]');" +
            "      if(link && link.href){" +
            "        window.AndroidBridge.updateStep(4,'Ouverture profil IG',link.href,'Chargement Instagram en arrière-plan...');" +
            "        waitingIg=true; window.AndroidBridge.openInstagramUrl(link.href);" +
            "        let guard=0; while(waitingIg && running && guard<45){ await sleep(1000); guard++; }" +
            "        if(!running) return;" +
            "        window.AndroidBridge.updateStep(6,'Attente validation (5s)','pr.social/tasks','Attente 5s avant vérification...');" +
            "        await sleep(5000);" +
            "      }" +
            "    }" +
            "    const verBtn=document.querySelector('button[data-go=\"apicheck\"]');" +
            "    if(verBtn && !verBtn.disabled){" +
            "      window.AndroidBridge.updateStep(7,'Validation tâche','pr.social/tasks','Clic Vérifier mon abonnement...');" +
            "      verBtn.click(); await sleep(2200);" +
            "      if(/un peu trop vite/i.test(document.body.innerText||'')){" +
            "        await sleep(8500); const v2=document.querySelector('button[data-go=\"apicheck\"]'); if(v2) v2.click(); await sleep(2000);" +
            "      }" +
            "      window.AndroidBridge.incVerified();" +
            "    }" +
            "    readBal(); closeModal();" +
            "    window.AndroidBridge.updateStep(8,'Tâche suivante (5s)','pr.social/tasks','Pause 5s avant la prochaine tâche...');" +
            "    await sleep(5000);" +
            "  }" +
            "}" +
            "window.__prTeamStart = () => { if(!running){ running=true; paused=false; loop(); } };" +
            "if(window.AndroidBridge && window.AndroidBridge.isBotRunning()) window.__prTeamStart();" +
            "})();";
        prSocialWebView.evaluateJavascript(js, null);
    }

    public class AndroidBridge {
        @JavascriptInterface
        public boolean isBotRunning() {
            return BotState.isRunning && !BotState.isPaused;
        }

        @JavascriptInterface
        public void log(String msg) {
            BotState.addLog(msg);
        }

        @JavascriptInterface
        public void updateStep(int step, String title, String target, String flow) {
            BotState.step = step;
            BotState.stepTitle = title;
            BotState.target = target;
            BotState.statusFlow = flow;
        }

        @JavascriptInterface
        public void updateBalance(double bal) {
            if (BotState.sessionStartBalance == 0.0 && bal > 0) {
                BotState.sessionStartBalance = bal;
            }
            BotState.currentBalance = bal;
        }

        @JavascriptInterface
        public void incVerified() {
            BotState.verifiedCount++;
            BotState.addLog("[OK] Tâche validée ! Total : " + BotState.verifiedCount);
        }

        @JavascriptInterface
        public void incFailed() {
            BotState.failedCount++;
            BotState.addLog("[SAUT] Places prises / Échec.");
        }

        @JavascriptInterface
        public void openInstagramUrl(String url) {
            handler.post(() -> {
                if (instagramWebView != null) {
                    isOpeningInstagram = true;
                    instagramWebView.loadUrl(url);
                }
            });
        }

        @JavascriptInterface
        public void onInstagramDone(boolean followed) {
            handler.post(() -> {
                isOpeningInstagram = false;
                if (instagramWebView != null) {
                    instagramWebView.loadUrl("about:blank");
                }
                if (prSocialWebView != null) {
                    prSocialWebView.evaluateJavascript("if(window.__onIgCompleted) window.__onIgCompleted(" + followed + ");", null);
                }
            });
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        if (prSocialWebView != null) prSocialWebView.destroy();
        if (instagramWebView != null) instagramWebView.destroy();
        instance = null;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
