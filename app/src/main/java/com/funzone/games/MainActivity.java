package com.funzone.games;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.webkit.WebView;
import android.webkit.JavascriptInterface;
import android.widget.LinearLayout;
import android.widget.Toast;
import android.view.WindowInsets;

import com.google.android.gms.ads.*;
import com.google.android.gms.ads.interstitial.*;
import com.google.android.gms.ads.rewarded.*;

public class MainActivity extends Activity {

    private WebView web;
    private AdView banner;
    private InterstitialAd interstitial;
    private RewardedAd rewarded;
    private int gamesPlayed = 0;

    // Google test advertisements
    private static final String BANNER =
        "ca-app-pub-3940256099942544/6300978111";

    private static final String INTERSTITIAL =
        "ca-app-pub-3940256099942544/1033173712";

    private static final String REWARDED =
        "ca-app-pub-3940256099942544/5224354917";

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(17, 21, 46));

        root.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(
                insets.getSystemWindowInsetLeft(),
                insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(),
                insets.getSystemWindowInsetBottom()
            );
            return insets;
        });

        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(17, 21, 46));
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowContentAccess(false);
        web.getSettings().setAllowFileAccess(false);
        web.addJavascriptInterface(new GameBridge(), "Android");

        root.addView(web, new LinearLayout.LayoutParams(
            -1, 0, 1
        ));

        banner = new AdView(this);
        banner.setAdSize(AdSize.BANNER);
        banner.setAdUnitId(BANNER);

        root.addView(banner, new LinearLayout.LayoutParams(
            -1, -2
        ));

        setContentView(root);

        web.loadUrl("file:///android_asset/index.html");

        MobileAds.initialize(this, status -> {
            runOnUiThread(() -> {
                banner.loadAd(new AdRequest.Builder().build());
                loadInterstitial();
                loadRewarded();
            });
        });
    }

    private void loadInterstitial() {
        InterstitialAd.load(
            this,
            INTERSTITIAL,
            new AdRequest.Builder().build(),
            new InterstitialAdLoadCallback() {
                @Override
                public void onAdLoaded(InterstitialAd ad) {
                    interstitial = ad;
                }

                @Override
                public void onAdFailedToLoad(LoadAdError error) {
                    interstitial = null;
                }
            }
        );
    }

    private void loadRewarded() {
        RewardedAd.load(
            this,
            REWARDED,
            new AdRequest.Builder().build(),
            new RewardedAdLoadCallback() {
                @Override
                public void onAdLoaded(RewardedAd ad) {
                    rewarded = ad;
                }

                @Override
                public void onAdFailedToLoad(LoadAdError error) {
                    rewarded = null;
                }
            }
        );
    }

    public class GameBridge {

        @JavascriptInterface
        public void gameFinished() {
            runOnUiThread(() -> {
                gamesPlayed++;

                if (gamesPlayed % 3 == 0
                        && interstitial != null) {

                    InterstitialAd ad = interstitial;
                    interstitial = null;

                    ad.setFullScreenContentCallback(
                        new FullScreenContentCallback() {
                            @Override
                            public void onAdDismissedFullScreenContent() {
                                loadInterstitial();
                            }

                            @Override
                            public void onAdFailedToShowFullScreenContent(
                                    AdError error) {
                                loadInterstitial();
                            }
                        }
                    );

                    ad.show(MainActivity.this);
                }
            });
        }

        @JavascriptInterface
        public void watchReward() {
            runOnUiThread(() -> {
                if (rewarded == null) {
                    Toast.makeText(
                        MainActivity.this,
                        "Video not ready. Try again later.",
                        Toast.LENGTH_SHORT
                    ).show();

                    loadRewarded();
                    return;
                }

                RewardedAd ad = rewarded;
                rewarded = null;

                ad.setFullScreenContentCallback(
                    new FullScreenContentCallback() {
                        @Override
                        public void onAdDismissedFullScreenContent() {
                            loadRewarded();
                        }

                        @Override
                        public void onAdFailedToShowFullScreenContent(
                                AdError error) {
                            loadRewarded();
                        }
                    }
                );

                ad.show(MainActivity.this, reward -> {
                    web.evaluateJavascript(
                        "addRewardCoins(50)", null
                    );
                });
            });
        }
    }

    @Override
    protected void onPause() {
        if (banner != null) banner.pause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (banner != null) banner.resume();
    }

    @Override
    protected void onDestroy() {
        if (banner != null) banner.destroy();
        if (web != null) web.destroy();
        super.onDestroy();
    }
}
