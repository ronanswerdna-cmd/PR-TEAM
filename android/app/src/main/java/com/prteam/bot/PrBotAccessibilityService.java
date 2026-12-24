package com.prteam.bot;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.graphics.Path;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.List;

public class PrBotAccessibilityService extends AccessibilityService {
    public static PrBotAccessibilityService instance;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long lastActionTime = 0;

    private final Runnable loopRunnable = new Runnable() {
        @Override
        public void run() {
            if (BotState.isRunning && !BotState.isPaused) {
                executeAutomationTick();
            }
            handler.postDelayed(this, 1400);
        }
    };

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
        BotState.addLog("[SYS] Service d'accessibilité connecté.");
        handler.post(loopRunnable);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Les événements maintiennent la fenêtre active à jour
    }

    @Override
    public void onInterrupt() {
        BotState.isRunning = false;
    }

    public void launchBraveTasks() {
        BotState.step = 1;
        BotState.stepTitle = "Ouverture navigateur";
        BotState.target = "Brave • pr.social/tasks";
        BotState.statusFlow = "Ouverture de Brave -> pr.social/tasks";
        BotState.addLog("[1/8] Ouverture de Brave -> pr.social/tasks");

        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://pr.social"));
        intent.setPackage("com.brave.browser");
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(intent);
        } catch (Exception e) {
            Intent fallback = new Intent(Intent.ACTION_VIEW, Uri.parse("https://pr.social"));
            fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(fallback);
        }
    }

    private void executeAutomationTick() {
        long now = System.currentTimeMillis();
        if (now - lastActionTime < 1500) return;

        if (BotState.verifiedCount >= BotState.maxLoops) {
            BotState.isPaused = true;
            BotState.statusFlow = "Cycle 50/50 atteint • Pause 35 min";
            BotState.addLog("[CYCLE] 50 tâches atteintes, pause automatique.");
            return;
        }

        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;

        String pkg = root.getPackageName() != null ? root.getPackageName().toString() : "";

        // CAS A : Nous sommes dans l'application Instagram (Étape 5)
        if (pkg.contains("instagram")) {
            BotState.step = 5;
            BotState.stepTitle = "Abonnement IG";
            BotState.target = "Instagram";

            if (hasText(root, "Suivi(e)") || hasText(root, "Following") || hasText(root, "Demandé")) {
                BotState.step = 6;
                BotState.stepTitle = "Retour tâches";
                BotState.statusFlow = "Statut vérifié -> Retour Brave";
                BotState.addLog("[5/8] Abonnement confirmé -> Retour Brave");
                performGlobalAction(GLOBAL_ACTION_BACK);
                lastActionTime = now;
                return;
            }

            if (clickNodeByExactText(root, "Suivre") || clickNodeByExactText(root, "Follow")) {
                BotState.addLog("[5/8] Clic calibré « Suivre »");
                lastActionTime = now + 1500;
                return;
            }
            return;
        }

        // CAS B : Nous sommes dans Brave sur pr.social/tasks
        if (pkg.contains("brave") || pkg.contains("chrome")) {
            // Vérifier si toutes les places sont prises -> Tâche suivante
            if (hasText(root, "Toutes les places sont prises")) {
                BotState.placesTaken++;
                BotState.stepTitle = "Places prises (Saut)";
                BotState.statusFlow = "Places prises -> Tâche suivante";
                BotState.addLog("[SAUT] « Toutes les places sont prises »");
                if (clickNodeByPartialText(root, "Tâche suivante")) {
                    lastActionTime = now;
                }
                return;
            }

            // Étape 7 & 8 : Validation terminée ("En vérification" ou bouton "Tâche suivante" après vérification)
            if (hasText(root, "En vérification") || hasText(root, "Envoyée pour vérification")) {
                BotState.step = 8;
                BotState.stepTitle = "Tâche suivante (Attente 5s)";
                BotState.verifiedCount++;
                BotState.earnings += 0.0020;
                BotState.statusFlow = "Vérification OK -> Attente 5s + boucle";
                BotState.addLog("[8/8] Tâche validée (+$0.002) -> Tâche suivante");
                if (clickNodeByPartialText(root, "Tâche suivante")) {
                    lastActionTime = now + 4500; // Pause 5s avant boucle suivante
                }
                return;
            }

            // Étape 6 -> 7 : Bouton "Vérifier mon abonnement"
            if (clickNodeByPartialText(root, "Vérifier mon abonnement")) {
                BotState.step = 7;
                BotState.stepTitle = "Validation tâche";
                BotState.statusFlow = "Clic « Vérifier mon abonnement »";
                BotState.addLog("[7/8] Clic « Vérifier mon abonnement »");
                lastActionTime = now + 1500;
                return;
            }

            // Étape 4 : Ouvrir le lien instagram.com une fois la tâche commencée
            if (hasText(root, "Tâche commencée") || hasText(root, "Ouvrez le profil")) {
                if (clickNodeByPartialText(root, "instagram.com")) {
                    BotState.step = 4;
                    BotState.stepTitle = "Ouverture profil";
                    BotState.statusFlow = "Lien Instagram tapé -> attente IG";
                    BotState.addLog("[4/8] Clic lien instagram.com");
                    lastActionTime = now + 2000;
                    return;
                }
            }

            // Étape 3 : Bouton orange "Commencer"
            if (clickNodeByPartialText(root, "Commencer")) {
                BotState.step = 3;
                BotState.stepTitle = "Lancement tâche";
                BotState.attemptCount++;
                BotState.statusFlow = "Clic « Commencer »";
                BotState.addLog("[3/8] Clic « Commencer »");
                lastActionTime = now + 1000;
                return;
            }

            // Étape 2 : Sélectionner une tâche "Abonnement sur Instagram" dans la liste
            if (clickNodeByPartialText(root, "Abonnement sur Instagram")) {
                BotState.step = 2;
                BotState.stepTitle = "Sélection tâche";
                BotState.statusFlow = "Tâche Instagram sélectionnée";
                BotState.addLog("[2/8] Tâche « Abonnement sur Instagram » sélectionnée");
                lastActionTime = now + 800;
            }
        }
    }

    private boolean hasText(AccessibilityNodeInfo root, String query) {
        List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByText(query);
        return nodes != null && !nodes.isEmpty();
    }

    private boolean clickNodeByPartialText(AccessibilityNodeInfo root, String query) {
        List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByText(query);
        if (nodes == null) return false;
        for (AccessibilityNodeInfo node : nodes) {
            if (clickNodeOrParent(node)) return true;
        }
        return false;
    }

    private boolean clickNodeByExactText(AccessibilityNodeInfo root, String exact) {
        List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByText(exact);
        if (nodes == null) return false;
        for (AccessibilityNodeInfo node : nodes) {
            CharSequence txt = node.getText();
            if (txt != null && txt.toString().trim().equalsIgnoreCase(exact)) {
                if (clickNodeOrParent(node)) return true;
            }
        }
        return false;
    }

    private boolean clickNodeOrParent(AccessibilityNodeInfo node) {
        AccessibilityNodeInfo current = node;
        while (current != null) {
            if (current.isClickable()) {
                return current.performAction(AccessibilityNodeInfo.ACTION_CLICK);
            }
            current = current.getParent();
        }
        // Si aucun parent n'est marqué cliquable (cas fréquent dans WebView), simuler un appui tactile au centre
        Rect bounds = new Rect();
        node.getBoundsInScreen(bounds);
        if (!bounds.isEmpty()) {
            dispatchTap(bounds.centerX(), bounds.centerY());
            return true;
        }
        return false;
    }

    private void dispatchTap(float x, float y) {
        Path path = new Path();
        path.moveTo(x, y);
        GestureDescription.StrokeDescription stroke = new GestureDescription.StrokeDescription(path, 0, 80);
        GestureDescription gesture = new GestureDescription.Builder().addStroke(stroke).build();
        dispatchGesture(gesture, null, null);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(loopRunnable);
        instance = null;
    }
}
