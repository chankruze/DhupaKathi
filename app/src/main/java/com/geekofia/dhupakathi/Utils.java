package com.geekofia.dhupakathi;

import android.content.Context;
import android.util.Log;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.InputStreamReader;

import rikka.shizuku.Shizuku;

public class Utils {

    private static final String TAG = "DhupaKathi:Utils";

    /**
     * Dynamically handles Content/ContentBak folder and launches the app.
     *
     * @param context     The context used to launch the app.
     * @param parentPath  The parent folder where Content/ContentBak may exist.
     * @param packageName The package name of the app to launch.
     * @param statusView  The text view of the app to show status.
     */
    public static void handleContentFoldersAndLaunchWithStatus(Context context, String parentPath, String packageName, TextView statusView) {
        new Thread(() -> {
            try {
                updateStatus(statusView, "Checking folders...");

                // Step 1: Find first Content* folder
                // Find Content folder exactly first, then fallback to Content* if not found
                Process findContent = Shizuku.newProcess(
                        new String[]{"sh", "-c",
                                "if [ -d \"" + parentPath + "/Content\" ]; then " +
                                        "echo \"" + parentPath + "/Content\"; " +
                                        "else " +
                                        "ls -d \"" + parentPath + "/Content*\" 2>/dev/null | head -n 1; " +
                                        "fi"},
                        null, null
                );
                BufferedReader reader = new BufferedReader(new InputStreamReader(findContent.getInputStream()));
                String contentFolder = reader.readLine();
                findContent.waitFor();

                // Step 2: Check if ContentBak exists
                Process findBak = Shizuku.newProcess(
                        new String[]{"sh", "-c", "ls -d \"" + parentPath + "/ContentBak\" 2>/dev/null"},
                        null, null
                );
                BufferedReader readerBak = new BufferedReader(new InputStreamReader(findBak.getInputStream()));
                String bakFolder = readerBak.readLine();
                findBak.waitFor();

                if (bakFolder != null && !bakFolder.isEmpty()) {
                    // ContentBak exists → restore to Content and launch
                    updateStatus(statusView, "ContentBak found, restoring...");
                    Process restore = Shizuku.newProcess(
                            new String[]{"sh", "-c", "mv \"" + bakFolder + "\" \"" + parentPath + "/Content\""},
                            null, null
                    );
                    restore.waitFor();

                    updateStatus(statusView, "Launching app...");
                    launchApp(context, packageName);
                    updateStatus(statusView, "App launched and Content restored!");
                    return;
                }

                if (contentFolder != null && !contentFolder.isEmpty()) {
                    // Rename Content* to ContentBak
                    updateStatus(statusView, "Found folder: " + contentFolder + "\nRenaming to ContentBak...");
                    Process rename = Shizuku.newProcess(
                            new String[]{"sh", "-c", "mv \"" + contentFolder + "\" \"" + parentPath + "/ContentBak\""},
                            null, null
                    );
                    rename.waitFor();

                    updateStatus(statusView, "Launching app...");
                    launchApp(context, packageName);

                    // Wait a bit
                    Thread.sleep(1500);

                    updateStatus(statusView, "Restoring ContentBak to Content...");
                    Process restore = Shizuku.newProcess(
                            new String[]{"sh", "-c", "mv \"" + parentPath + "/ContentBak\" \"" + parentPath + "/Content\""},
                            null, null
                    );
                    restore.waitFor();

                    updateStatus(statusView, "Process completed successfully!");
                } else {
                    // No Content folder found → launch directly
                    updateStatus(statusView, "No Content folder found in " + parentPath);
                }

            } catch (Exception e) {
                Log.e(TAG, "Error handling Content folders", e);
                updateStatus(statusView, "Error: " + e.getMessage());
            }
        }).start();
    }

    private static void updateStatus(TextView tv, String text) {
        tv.post(() -> tv.setText(text));
    }

    /**
     * Launch an app by package name
     */
    public static void launchApp(Context context, String packageName) {
        try {
            context.startActivity(
                    context.getPackageManager().getLaunchIntentForPackage(packageName)
            );
        } catch (Exception e) {
            Log.e(TAG, "Failed to launch app: " + packageName, e);
        }
    }
}
