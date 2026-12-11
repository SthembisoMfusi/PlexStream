package com.plexstream.youtube;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.GeckoView;
import org.mozilla.geckoview.WebExtensionController;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static GeckoRuntime sRuntime;

    private GeckoView geckoView;
    private GeckoSession session;
    private boolean youtubeLoaded = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        geckoView = findViewById(R.id.geckoview);

        // Initialize GeckoRuntime once per process using ApplicationContext
        if (sRuntime == null) {
            sRuntime = GeckoRuntime.create(getApplicationContext());
        }

        session = new GeckoSession();
        session.setContentDelegate(new GeckoSession.ContentDelegate() {});

        session.open(sRuntime);
        geckoView.setSession(session);

        // Install/load uBlock Origin from assets/ublock/, then load YouTube
        installUBlockOrigin();
    }

    @Override
    protected void onDestroy() {
        if (geckoView != null) {
            geckoView.releaseSession();
        }
        if (session != null) {
            session.close();
        }
        super.onDestroy();
    }

    private void installUBlockOrigin() {
        WebExtensionController controller = sRuntime.getWebExtensionController();

        controller.ensureBuiltIn(
                "resource://android/assets/ublock/",
                "uBlock0@raymondhill.net"
        ).accept(
                extension -> {
                    Log.d(TAG, "uBlock Origin ready: " + (extension != null ? extension.id : "null"));
                    runOnUiThread(() -> {
                        Toast.makeText(MainActivity.this, "uBlock Origin ready", Toast.LENGTH_SHORT).show();
                        loadYouTube();
                    });
                },
                error -> {
                    Log.e(TAG, "uBlock Origin install failed", error);
                    String msg = (error != null && error.getMessage() != null) ? error.getMessage() : "Unknown error";
                    runOnUiThread(() -> {
                        Toast.makeText(MainActivity.this, "uBlock failed: " + msg, Toast.LENGTH_LONG).show();
                        loadYouTube();
                    });
                }
        );
    }

    private void loadYouTube() {
        new Handler(Looper.getMainLooper()).post(() -> {
            if (!youtubeLoaded && session != null) {
                youtubeLoaded = true;
                session.loadUri(getString(R.string.youtube_url));
            }
        });
    }
}
