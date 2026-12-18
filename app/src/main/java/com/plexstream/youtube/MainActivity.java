package com.plexstream.youtube;

import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.GeckoView;
import org.mozilla.geckoview.GeckoResult;
import org.mozilla.geckoview.WebExtension;
import org.mozilla.geckoview.WebExtensionController;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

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

        // Required: PermissionDelegate handles extension/content permission requests
        session.setPermissionDelegate(new GeckoSession.PermissionDelegate() {
            @Override
            public GeckoSession.PermissionPromptResult onPermissionPrompt(
                    GeckoSession session, int promptType, String origin) {
                // Auto-grant permissions needed by extensions (uBlock Origin)
                return GeckoSession.PermissionPromptResult.ALLOW_AND_REMEMBER;
            }
        });

        // Required: StateDelegate handles session state updates
        session.setStateDelegate(new GeckoSession.StateDelegate() {
            @Override
            public void onStateChanged(GeckoSession session, int state) {
                // Handle session state changes
            }
        });

        session.open(sRuntime);
        geckoView.setSession(session);

        // Install/load uBlock Origin from assets, then load YouTube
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

    /**
     * Copies the uBlock Origin XPI from assets and attempts to install it via WebExtensionController.
     * Runs on a background thread. Falls back to loading YouTube and showing the user
     * how to manually install uBlock if installation fails.
     */
    private void installUBlockOrigin() {
        new Thread(() -> {
            File xpiFile = new File(getCacheDir(), "ublock_origin-1.77.4.xpi");
            try (InputStream in = getAssets().open("ublock_origin-1.77.4.xpi");
                 OutputStream out = new FileOutputStream(xpiFile)) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                }
                out.flush();
            } catch (IOException e) {
                Log.e(TAG, "Failed to prepare uBlock Origin extension", e);
                showToast("Failed to prepare uBlock Origin extension.");
                loadYouTube();
                return;
            }

            try {
                WebExtensionController controller = sRuntime.getWebExtensionController();
                // Enable extension process spawning (required for WebExtensions to work)
                controller.enableExtensionProcessSpawning();

                String xpiUri = Uri.fromFile(xpiFile).toString();
                controller.install(xpiUri).accept(
                    extension -> {
                        new Handler(Looper.getMainLooper()).post(() ->
                            Toast.makeText(MainActivity.this, "uBlock Origin installed successfully", Toast.LENGTH_SHORT).show()
                        );
                        loadYouTube();
                    },
                    error -> {
                        Log.e(TAG, "uBlock install failed", error);
                        String msg = (error != null && error.getMessage() != null) ? error.getMessage() : "Unknown error";
                        runOnUiThread(() -> {
                            Toast.makeText(MainActivity.this, "uBlock install failed: " + msg, Toast.LENGTH_LONG).show();
                            // Open add-ons manager so user can install uBlock manually
                            openAddonsManager();
                        });
                        loadYouTube();
                    }
                );
            } catch (Exception e) {
                Log.e(TAG, "uBlock install error", e);
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "Extension API error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    openAddonsManager();
                });
                loadYouTube();
            }
        }).start();
    }

    /**
     * Opens Firefox's about:addons page in the GeckoView so the user can install
     * or update extensions like uBlock Origin.
     */
    private void openAddonsManager() {
        session.loadUri("about:addons");
    }

    /**
     * Shows a toast message on the UI thread.
     */
    private void showToast(String message) {
        new Handler(Looper.getMainLooper()).post(() ->
            Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show()
        );
    }

    /**
     * Long-press back button to open uBlock install page if uBlock not installed.
     */
    @Override
    public boolean onKeyLongPress(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            openAddonsManager();
            return true;
        }
        return super.onKeyLongPress(keyCode, event);
    }

    /**
     * Called when the user presses the menu button to show uBlock management.
     */
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    /**
     * Handles menu item clicks, specifically for uBlock Origin management.
     */
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_ublock) {
            openAddonsManager();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /**
     * Loads YouTube URL in the GeckoView session.
     */
    private void loadYouTube() {
        new Handler(Looper.getMainLooper()).post(() -> {
            if (!youtubeLoaded && session != null) {
                youtubeLoaded = true;
                session.loadUri(getString(R.string.youtube_url));
            }
        });
    }
}
