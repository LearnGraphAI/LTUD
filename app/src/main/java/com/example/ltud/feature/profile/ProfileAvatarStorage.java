package com.example.ltud.feature.profile;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.example.ltud.core.components.AppHeaderView;
import com.example.ltud.core.preferences.AppPreferences;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Stages, commits, and asynchronously binds downscaled avatar images in internal storage. */
public final class ProfileAvatarStorage {
    private static final int MAX_AVATAR_DIMENSION_PX = 512;
    private static final int JPEG_QUALITY = 88;

    private static final ExecutorService DISK_EXECUTOR = Executors.newSingleThreadExecutor();

    private static final class MainHandlerHolder {
        private static final Handler INSTANCE = new Handler(Looper.getMainLooper());
    }

    private static Handler mainHandler() {
        return MainHandlerHolder.INSTANCE;
    }

    public interface Callback {
        void onSuccess(@NonNull String savedPath);

        void onError();
    }

    private ProfileAvatarStorage() {
    }

    /**
     * Binds the persisted user avatar into {@code header} whenever {@code owner} resumes,
     * keeping the header synchronized without duplicate {@code onResume()} overrides.
     */
    public static void bindHeaderOnResume(
            @NonNull LifecycleOwner owner,
            @NonNull AppHeaderView header
    ) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(header, "header");
        AppPreferences preferences = new AppPreferences(header.getContext().getApplicationContext());
        owner.getLifecycle().addObserver(new DefaultLifecycleObserver() {
            @Override
            public void onResume(@NonNull LifecycleOwner lifecycleOwner) {
                header.bindAvatar((avatarView, fallbackResId) -> bindAvatarAsync(
                        avatarView,
                        preferences.getProfileAvatarPath(),
                        fallbackResId
                ));
            }

            @Override
            public void onDestroy(@NonNull LifecycleOwner lifecycleOwner) {
                lifecycleOwner.getLifecycle().removeObserver(this);
            }
        });
    }

    public static void bindAvatarAsync(
            @NonNull ImageView imageView,
            @Nullable String avatarPath,
            @DrawableRes int fallbackResId
    ) {
        Objects.requireNonNull(imageView, "imageView");
        if (avatarPath == null || avatarPath.trim().isEmpty()) {
            imageView.setTag(null);
            imageView.setImageResource(fallbackResId);
            return;
        }
        if (avatarPath.equals(imageView.getTag())) {
            return;
        }
        imageView.setTag(avatarPath);

        DISK_EXECUTOR.execute(() -> {
            Bitmap bitmap = decodeAvatarFile(avatarPath);
            mainHandler().post(() -> applyDecodedBitmap(imageView, avatarPath, bitmap, fallbackResId));
        });
    }

    public static void stageAvatarAsync(
            @NonNull Context context,
            @NonNull Uri sourceUri,
            @NonNull Callback callback
    ) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(sourceUri, "sourceUri");
        Objects.requireNonNull(callback, "callback");
        Context appContext = context.getApplicationContext();
        AvatarFileStore fileStore = createFileStore(appContext);
        DISK_EXECUTOR.execute(() -> {
            String stagedPath = copyAndDownscaleToStaging(appContext, fileStore, sourceUri);
            deliverPathResult(stagedPath, callback);
        });
    }

    public static void commitStagedAvatarAsync(
            @NonNull Context context,
            @NonNull String stagedPath,
            @Nullable String previousCommittedPath,
            @NonNull Callback callback
    ) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(stagedPath, "stagedPath");
        Objects.requireNonNull(callback, "callback");
        Context appContext = context.getApplicationContext();
        AvatarFileStore fileStore = createFileStore(appContext);
        DISK_EXECUTOR.execute(() -> {
            String committedPath = fileStore.promoteStagingToCommitted(
                    stagedPath, previousCommittedPath);
            deliverPathResult(committedPath, callback);
        });
    }

    public static void discardStagingFileAsync(@Nullable String stagedPath) {
        if (stagedPath == null || stagedPath.trim().isEmpty()) {
            return;
        }
        DISK_EXECUTOR.execute(() -> {
            File file = new File(stagedPath);
            if (file.exists()) {
                // Best-effort cleanup of stale avatar staging files.
                file.delete();
            }
        });
    }

    static int calculateInSampleSize(int width, int height) {
        if (width <= 0 || height <= 0) {
            return 1;
        }
        int inSampleSize = 1;
        int maxEdge = Math.max(width, height);
        while (maxEdge / inSampleSize > MAX_AVATAR_DIMENSION_PX) {
            inSampleSize *= 2;
        }
        return inSampleSize;
    }

    private static void applyDecodedBitmap(
            @NonNull ImageView imageView,
            @NonNull String avatarPath,
            @Nullable Bitmap bitmap,
            @DrawableRes int fallbackResId
    ) {
        if (!avatarPath.equals(imageView.getTag())) {
            if (bitmap != null) {
                bitmap.recycle();
            }
            return;
        }
        if (bitmap != null) {
            imageView.setImageBitmap(bitmap);
        } else {
            imageView.setTag(null);
            imageView.setImageResource(fallbackResId);
        }
    }

    private static void deliverPathResult(@Nullable String path, @NonNull Callback callback) {
        mainHandler().post(() -> {
            if (path != null) {
                callback.onSuccess(path);
            } else {
                callback.onError();
            }
        });
    }

    @NonNull
    private static AvatarFileStore createFileStore(@NonNull Context appContext) {
        return new AvatarFileStore(appContext.getCacheDir(), appContext.getFilesDir());
    }

    @Nullable
    private static Bitmap decodeAvatarFile(@NonNull String avatarPath) {
        File file = new File(avatarPath);
        if (!file.exists() || !file.isFile()) {
            return null;
        }
        return BitmapFactory.decodeFile(file.getAbsolutePath());
    }

    @Nullable
    private static String copyAndDownscaleToStaging(
            @NonNull Context context,
            @NonNull AvatarFileStore fileStore,
            @NonNull Uri sourceUri
    ) {
        BitmapFactory.Options bounds = decodeImageBounds(context, sourceUri);
        if (bounds == null) {
            return null;
        }
        int sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight);
        Bitmap decoded = decodeDownsampledBitmap(context, sourceUri, sampleSize);
        if (decoded == null) {
            return null;
        }
        try {
            return writeStagingJpeg(fileStore, decoded);
        } finally {
            decoded.recycle();
        }
    }

    @Nullable
    private static BitmapFactory.Options decodeImageBounds(
            @NonNull Context context,
            @NonNull Uri sourceUri
    ) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream boundsStream = context.getContentResolver().openInputStream(sourceUri)) {
            if (boundsStream == null) {
                return null;
            }
            BitmapFactory.decodeStream(boundsStream, null, bounds);
        } catch (IOException | SecurityException e) {
            return null;
        }
        return (bounds.outWidth > 0 && bounds.outHeight > 0) ? bounds : null;
    }

    @Nullable
    private static Bitmap decodeDownsampledBitmap(
            @NonNull Context context,
            @NonNull Uri sourceUri,
            int inSampleSize
    ) {
        BitmapFactory.Options decodeOptions = new BitmapFactory.Options();
        decodeOptions.inSampleSize = inSampleSize;
        try (InputStream imageStream = context.getContentResolver().openInputStream(sourceUri)) {
            if (imageStream == null) {
                return null;
            }
            return BitmapFactory.decodeStream(imageStream, null, decodeOptions);
        } catch (IOException | SecurityException e) {
            return null;
        }
    }

    @Nullable
    private static String writeStagingJpeg(
            @NonNull AvatarFileStore fileStore,
            @NonNull Bitmap bitmap
    ) {
        File stagingFile = fileStore.createStagingFile();
        if (stagingFile == null) {
            return null;
        }
        try (FileOutputStream outputStream = new FileOutputStream(stagingFile)) {
            boolean compressed = bitmap.compress(
                    Bitmap.CompressFormat.JPEG, JPEG_QUALITY, outputStream);
            outputStream.flush();
            if (!compressed) {
                fileStore.deleteIfExists(stagingFile);
                return null;
            }
            return stagingFile.getAbsolutePath();
        } catch (IOException e) {
            fileStore.deleteIfExists(stagingFile);
            return null;
        }
    }
}
