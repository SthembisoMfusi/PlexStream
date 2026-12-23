package com.plexstream.youtube;

import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.GeckoView;
import org.mozilla.geckoview.GeckoResult;
import org.mozilla.geckoview.WebExtension;
import org.mozilla.geckoview.WebExtensionController;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final String UBLOCK_EXTENSION_ID = "uBlock0@raymondhill.net";
    private static final String UBLOCK_XPI_URL =
            "https://addons.mozilla.org/firefox/downloads/latest/ublock-origin/latest.xpi";
    private static final String UBLOCK_INSTALL_PAGE =
            "https://addons.mozilla.org/en-US/firefox/addon/ublock-origin/";
    private static GeckoRuntime sRuntime;
    private GeckoView geckoView;
    private GeckoSession session;
    private boolean youtubeLoaded = false;
    private boolean addOnPageOpen = false;
    private boolean videoFullscreen = false;
    private boolean actionBarWasVisible = false;
    private int requestedOrientationBeforeFullscreen =
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;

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
        session.setContentDelegate(new GeckoSession.ContentDelegate() {
            @Override
            public void onFullScreen(GeckoSession session, boolean fullScreen) {
                if (fullScreen && !videoFullscreen) {
                    requestedOrientationBeforeFullscreen = getRequestedOrientation();
                    videoFullscreen = true;
                    if (getSupportActionBar() != null) {
                        actionBarWasVisible = getSupportActionBar().isShowing();
                        getSupportActionBar().hide();
                    }
                    WindowInsetsControllerCompat insetsController =
                            WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
                    insetsController.setSystemBarsBehavior(
                            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                    insetsController.hide(WindowInsetsCompat.Type.systemBars());
                    setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
                } else if (!fullScreen && videoFullscreen) {
                    videoFullscreen = false;
                    setRequestedOrientation(requestedOrientationBeforeFullscreen);
                    WindowInsetsControllerCompat insetsController =
                            WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
                    insetsController.show(WindowInsetsCompat.Type.systemBars());
                    if (actionBarWasVisible && getSupportActionBar() != null) {
                        getSupportActionBar().show();
                    }
                }
            }
        });

        session.open(sRuntime);
        geckoView.setSession(session);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (addOnPageOpen && session != null) {
                    addOnPageOpen = false;
                    youtubeLoaded = true;
                    session.loadUri(getString(R.string.youtube_url));
                    return;
                }
                setEnabled(false);
                getOnBackPressedDispatcher().onBackPressed();
            }
        });

        checkForUBlockOrigin();
    }

    @Override
    protected void onDestroy() {
        if (geckoView != null) {
            geckoView.releaseSession();
        }
        if (sRuntime != null) {
            sRuntime.getWebExtensionController().setPromptDelegate(null);
        }
        if (session != null) {
            session.close();
        }
        super.onDestroy();
    }

    private void checkForUBlockOrigin() {
        WebExtensionController controller = sRuntime.getWebExtensionController();
        controller.enableExtensionProcessSpawning();
        controller.setPromptDelegate(new WebExtensionController.PromptDelegate() {
            @Override
            public GeckoResult<WebExtension.PermissionPromptResponse> onInstallPromptRequest(
                    WebExtension extension,
                    String[] permissions,
                    String[] origins,
                    String[] dataCollectionPermissions) {
                GeckoResult<WebExtension.PermissionPromptResponse> result = new GeckoResult<>();
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("Allow uBlock Origin")
                        .setMessage("uBlock Origin needs permission to access website data so it can block ads.")
                        .setPositiveButton("Allow", (dialog, which) -> result.complete(
                                new WebExtension.PermissionPromptResponse(true, false, false)))
                        .setNegativeButton("Deny", (dialog, which) -> result.complete(
                                new WebExtension.PermissionPromptResponse(false, false, false)))
                        .setOnCancelListener(dialog -> result.complete(
                                new WebExtension.PermissionPromptResponse(false, false, false)))
                        .show();
                return result;
            }
        });

        controller.list().accept(
                extensions -> {
                    boolean installed = false;
                    for (WebExtension extension : extensions) {
                        if (UBLOCK_EXTENSION_ID.equals(extension.id)) {
                            installed = true;
                            break;
                        }
                    }
                    boolean uBlockInstalled = installed;
                    runOnUiThread(() -> {
                        if (uBlockInstalled) {
                            loadYouTube();
                        } else {
                            promptToInstallUBlock(controller);
                        }
                    });
                },
                error -> {
                    Log.e(TAG, "Failed to check installed extensions", error);
                    runOnUiThread(this::showExtensionCheckFailure);
                });
    }

    private void promptToInstallUBlock(WebExtensionController controller) {
        new AlertDialog.Builder(this)
                .setTitle("uBlock Origin isn't installed")
                .setMessage("Install uBlock Origin in PlexStream to block ads on YouTube. Add-ons installed in the separate Firefox app aren't shared.")
                .setPositiveButton("Install in PlexStream", (dialog, which) -> installUBlockOrigin(controller))
                .setNeutralButton("View AMO page", (dialog, which) -> openUBlockInstallPage())
                .setNegativeButton("Continue without it", (dialog, which) -> loadYouTube())
                .setOnCancelListener(dialog -> loadYouTube())
                .show();
    }

    private void installUBlockOrigin(WebExtensionController controller) {
        try {
            controller.install(UBLOCK_XPI_URL).accept(
                    extension -> runOnUiThread(() -> {
                        if (!UBLOCK_EXTENSION_ID.equals(extension.id)) {
                            showInstallFailure(controller, new IllegalStateException(
                                    "Mozilla returned an unexpected extension ID."));
                            return;
                        }
                        Toast.makeText(MainActivity.this,
                                "uBlock Origin installed successfully",
                                Toast.LENGTH_SHORT).show();
                        loadYouTube();
                    }),
                    error -> runOnUiThread(() -> showInstallFailure(controller, error)));
        } catch (RuntimeException error) {
            showInstallFailure(controller, error);
        }
    }

    private void showInstallFailure(WebExtensionController controller, Throwable error) {
        Log.e(TAG, "Failed to install uBlock Origin", error);
        String message = error.getMessage() == null ? "Unknown error" : error.getMessage();
        new AlertDialog.Builder(this)
                .setTitle("Couldn't install uBlock Origin")
                .setMessage(message + "\n\nRetry the install in PlexStream, or view the Firefox add-on listing.")
                .setPositiveButton("Retry", (dialog, which) -> installUBlockOrigin(controller))
                .setNeutralButton("View AMO page", (dialog, which) -> openUBlockInstallPage())
                .setNegativeButton("Continue to YouTube", (dialog, which) -> loadYouTube())
                .setOnCancelListener(dialog -> loadYouTube())
                .show();
    }

    private void showExtensionCheckFailure() {
        Toast.makeText(this, "Couldn't check whether uBlock Origin is installed.",
                Toast.LENGTH_LONG).show();
        new AlertDialog.Builder(this)
                .setTitle("Couldn't check extensions")
                .setMessage("You can view the Firefox add-on listing or continue to YouTube.")
                .setPositiveButton("View AMO page", (dialog, which) -> openUBlockInstallPage())
                .setNegativeButton("Continue to YouTube", (dialog, which) -> loadYouTube())
                .setOnCancelListener(dialog -> loadYouTube())
                .show();
    }

    private void openUBlockInstallPage() {
        if (session != null) {
            addOnPageOpen = true;
            session.loadUri(UBLOCK_INSTALL_PAGE);
        }
    }

    /**
     * Opens Firefox's about:addons page in the GeckoView so the user can install
     * or update extensions like uBlock Origin.
     */
    private void openAddonsManager() {
        if (session != null) {
            addOnPageOpen = true;
            session.loadUri("about:addons");
        }
    }

    /**
     * Called when the user presses the menu button to show uBlock management.
     */
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu, menu);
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
