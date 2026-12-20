package com.laporsampah.app.util;

import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import com.laporsampah.app.R;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Pemuat gambar sederhana dengan cache memori dan thread latar belakang. */
public final class ImageLoader {
    private static final int CACHE_KB = (int) (Runtime.getRuntime().maxMemory() / 1024 / 8);
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(CACHE_KB) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount() / 1024;
        }
    };
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private ImageLoader() {}

    public static void load(final ImageView view, final String path, final int maxSize) {
        if (path == null || path.isEmpty()) {
            view.setTag(null);
            view.setImageResource(R.drawable.placeholder_foto);
            return;
        }
        final String key = path + "#" + maxSize;
        view.setTag(key);
        Bitmap cached = CACHE.get(key);
        if (cached != null) {
            view.setImageBitmap(cached);
            return;
        }
        view.setImageResource(R.drawable.placeholder_foto);
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                final Bitmap bmp = ImageUtils.decodeFile(path, maxSize);
                if (bmp == null) return;
                CACHE.put(key, bmp);
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        if (key.equals(view.getTag())) {
                            view.setImageBitmap(bmp);
                        }
                    }
                });
            }
        });
    }
}
