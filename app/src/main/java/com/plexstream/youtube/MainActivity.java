package com.plexstream.youtube;

import android.net.Uri;
import android.os.Bundle;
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

    private static GeckoRuntime sRuntime;
    private GeckoView geckoView;
    private GeckoSession session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        geckoView = findViewById(R.id.geckoview);

        // Initialize GeckoRuntime (can only be done once per process)
        if (sRuntime == null) {
            sRuntime = GeckoRuntime.create(this);
        }

        session = new GeckoSession();
        session.setContentDelegate(new GeckoSession.ContentDelegate() {});
        session.open(sRuntime);
        geckoView.setSession(session);

        // Install uBlock Origin from assets, then load YouTube
        installUBlockOrigin();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }

    /**
     * Copies the uBlock Origin XPI from assets and installs it via WebExtensionController.
     */
    private void installUBlockOrigin() {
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
            e.printStackTrace();
            Toast.makeText(this, "Failed to prepare uBlock Origin extension.", Toast.LENGTH_LONG).show();
            loadYouTube();
            return;
        }

        WebExtensionController controller = sRuntime.getWebExtensionController();
        controller.install(xpiFile.getAbsolutePath()).accept(
            extension -> {
                runOnUiThread(() ->
                    Toast.makeText(MainActivity.this, "uBlock Origin installed successfully", Toast.LENGTH_SHORT).show()
                );
                loadYouTube();
            },
            error -> {
                error.printStackTrace();
                runOnUiThread(() ->
                    Toast.makeText(MainActivity.this, "Failed to install uBlock Origin extension.", Toast.LENGTH_LONG).show()
                );
                loadYouTube();
            }
        );
    }

    private void loadYouTube() {
        session.loadUri(getString(R.string.youtube_url));
    }
}