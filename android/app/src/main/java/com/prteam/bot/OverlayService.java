package com.prteam.bot;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;

public class OverlayService extends Service {
    private WindowManager windowManager;
    private LinearLayout rootView;
    private WindowManager.LayoutParams params;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private TextView tvGains, tvVerif, tvBoucle, tvTaux, tvStep, tvTarget, tvFlow, tvLogs, btnPauseResume;

    private final Runnable refreshTask = new Runnable() {
        @Override
        public void run() {
            updateUI();
            handler.postDelayed(this, 500);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        startForegroundNotification();
        createOverlayWindow();
        handler.post(refreshTask);
    }

    private void startForegroundNotification() {
        String channelId = "pr_bot_osd_channel";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                channelId, "PR TEAM OSD", NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            ? new Notification.Builder(this, channelId)
            : new Notification.Builder(this);

        Notification notification = builder
            .setContentTitle("PR TEAM // OSD Actif")
            .setContentText("Superposition de télémétrie active")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .build();
        startForeground(101, notification);
    }

    private void createOverlayWindow() {
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        int layoutFlag = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;

        params = new WindowManager.LayoutParams(
            (int) (getResources().getDisplayMetrics().widthPixels * 0.88),
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.TOP | Gravity.END;
        params.x = 24;
        params.y = 80;

        rootView = new LinearLayout(this);
        rootView.setOrientation(LinearLayout.VERTICAL);
        rootView.setPadding(24, 20, 24, 20);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#F20D0E11"));
        bg.setCornerRadius(24f);
        bg.setStroke(2, Color.parseColor("#F25C05"));
        rootView.setBackground(bg);

        // Barre de titre + contrôles rapides
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = makeText("PR TEAM // OSD", 11, "#F25C05", true);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        header.addView(title, titleLp);

        btnPauseResume = makeActionBtn("PAUSE", "#D97706");
        btnPauseResume.setOnClickListener(v -> {
            if (BotEngineService.instance != null) {
                BotEngineService.instance.pauseAutomation();
            } else {
                BotState.isPaused = !BotState.isPaused;
            }
            updateUI();
        });
        header.addView(btnPauseResume);

        TextView btnStop = makeActionBtn("STOP", "#DC2626");
        btnStop.setOnClickListener(v -> {
            if (BotEngineService.instance != null) {
                BotEngineService.instance.stopAutomation();
            } else {
                BotState.reset();
            }
            stopSelf();
        });
        header.addView(btnStop);

        rootView.addView(header);

        // Ligne des 4 compteurs
        LinearLayout statsRow = new LinearLayout(this);
        statsRow.setOrientation(LinearLayout.HORIZONTAL);
        statsRow.setPadding(0, 12, 0, 12);

        tvGains = makeText("SOLDE\n$0.00", 10, "#10B981", true);
        tvVerif = makeText("VÉRIF.\n0", 10, "#F3F4F6", true);
        tvBoucle = makeText("BOUCLE\n0/50", 10, "#F25C05", true);
        tvTaux = makeText("TAUX\n0%", 10, "#F3F4F6", true);

        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        statsRow.addView(tvGains, colLp);
        statsRow.addView(tvVerif, colLp);
        statsRow.addView(tvBoucle, colLp);
        statsRow.addView(tvTaux, colLp);
        rootView.addView(statsRow);

        // Étape & Cible
        tvStep = makeText("ÉTAPE : [1/8] En attente", 11, "#F3F4F6", true);
        tvTarget = makeText("CIBLE : pr.social/tasks", 10, "#8B92A5", false);
        tvFlow = makeText("FLUX : Prêt", 10, "#F25C05", false);
        rootView.addView(tvStep);
        rootView.addView(tvTarget);
        rootView.addView(tvFlow);

        // Terminal Journal Temps Réel
        TextView logHeader = makeText("\nJOURNAL TEMPS RÉEL", 9, "#8B92A5", true);
        rootView.addView(logHeader);

        tvLogs = makeText("En attente de démarrage...", 9, "#D1D5DB", false);
        tvLogs.setBackgroundColor(Color.parseColor("#08090B"));
        tvLogs.setPadding(12, 10, 12, 10);
        rootView.addView(tvLogs);

        // Rendre la fenêtre déplaçable au doigt
        rootView.setOnTouchListener(new View.OnTouchListener() {
            private int initialX, initialY;
            private float initialTouchX, initialTouchY;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = params.x;
                        initialY = params.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        params.x = initialX - (int) (event.getRawX() - initialTouchX);
                        params.y = initialY + (int) (event.getRawY() - initialTouchY);
                        windowManager.updateViewLayout(rootView, params);
                        return true;
                }
                return false;
            }
        });

        windowManager.addView(rootView, params);
    }

    private TextView makeText(String text, int sizeSp, String hexColor, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(sizeSp);
        tv.setTextColor(Color.parseColor(hexColor));
        tv.setTypeface(Typeface.MONOSPACE, bold ? Typeface.BOLD : Typeface.NORMAL);
        return tv;
    }

    private TextView makeActionBtn(String label, String hexBg) {
        TextView btn = makeText(label, 9, "#FFFFFF", true);
        btn.setPadding(14, 6, 14, 6);
        GradientDrawable d = new GradientDrawable();
        d.setColor(Color.parseColor(hexBg));
        d.setCornerRadius(10f);
        btn.setBackground(d);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.setMargins(8, 0, 0, 0);
        btn.setLayoutParams(lp);
        return btn;
    }

    private void updateUI() {
        if (tvGains == null) return;
        tvGains.setText(String.format(Locale.US, "SOLDE\n$%.4f", BotState.currentBalance));
        tvVerif.setText("VÉRIF.\n" + BotState.verifiedCount);
        tvBoucle.setText("BOUCLE\n" + (BotState.verifiedCount % BotState.maxLoops) + "/" + BotState.maxLoops);
        tvTaux.setText("TAUX\n" + BotState.getSuccessRate() + "%");

        tvStep.setText(BotState.isPaused
            ? "ÉTAPE : EN PAUSE"
            : "ÉTAPE : [" + BotState.step + "/8] " + BotState.stepTitle);
        tvTarget.setText("CIBLE : " + BotState.target);
        tvFlow.setText("FLUX : " + BotState.statusFlow);
        btnPauseResume.setText(BotState.isPaused ? "PLAY" : "PAUSE");

        StringBuilder sb = new StringBuilder();
        synchronized (BotState.logs) {
            int limit = Math.min(4, BotState.logs.size());
            for (int i = 0; i < limit; i++) {
                sb.append(BotState.logs.get(i));
                if (i < limit - 1) sb.append("\n");
            }
        }
        if (sb.length() > 0) tvLogs.setText(sb.toString());
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(refreshTask);
        if (rootView != null && windowManager != null) {
            windowManager.removeView(rootView);
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
