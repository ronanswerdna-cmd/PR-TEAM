package com.prteam.bot;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.widget.FrameLayout;
import androidx.activity.EdgeToEdge;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    public static MainActivity instance;
    private FrameLayout browserContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        instance = this;
        registerPlugin(PrBotPlugin.class);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        // Démarrer le service moteur Double WebView dès l'ouverture
        Intent engineIntent = new Intent(this, BotEngineService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(engineIntent);
        } else {
            startService(engineIntent);
        }

        // Conteneur natif pour afficher prSocialWebView ou instagramWebView entre le haut et le bas
        browserContainer = new FrameLayout(this);
        browserContainer.setVisibility(View.GONE);
        float density = getResources().getDisplayMetrics().density;
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
            Gravity.CENTER
        );
        lp.topMargin = (int) (115 * density);
        lp.bottomMargin = (int) (68 * density);
        addContentView(browserContainer, lp);
    }

    public void showEmbeddedBrowser(String target) {
        runOnUiThread(() -> {
            if (BotEngineService.instance == null || browserContainer == null) return;
            browserContainer.removeAllViews();
            WebView wv = "instagram".equals(target)
                ? BotEngineService.instance.instagramWebView
                : BotEngineService.instance.prSocialWebView;

            if (wv != null) {
                if (wv.getParent() instanceof ViewGroup) {
                    ((ViewGroup) wv.getParent()).removeView(wv);
                }
                browserContainer.addView(wv, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                ));
                browserContainer.setVisibility(View.VISIBLE);
            }
        });
    }

    public void hideEmbeddedBrowser() {
        runOnUiThread(() -> {
            if (browserContainer != null) {
                browserContainer.removeAllViews();
                browserContainer.setVisibility(View.GONE);
            }
        });
    }
}
