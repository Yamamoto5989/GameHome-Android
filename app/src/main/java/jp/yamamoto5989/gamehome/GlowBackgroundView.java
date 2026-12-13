package jp.yamamoto5989.gamehome;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import java.util.Random;

/**
 * 黒地に4色の光が漂う背景。{@link #LOOP_MS} で継ぎ目なくループする。
 * 光の画像は最初に一度だけ作り、毎フレームは位置を変えて描くだけ。
 */
public class GlowBackgroundView extends View {
    private static final int BASE = 0xFF030305;
    private static final long FRAME_MS = 33; // 約30fps
    private static final long LOOP_MS = 24000;
    private static final int SPRITE = 512;
    private static final int GRAIN = 128;

    private static final int[] COLORS = {0x9B30FF, 0x1E5BFF, 0xFF1F4B, 0x39FF14};
    /** 中心の不透明度。 */
    private static final int[] ALPHA = {155, 165, 145, 135};
    // 1行が1つの光: 中心x, 中心y, 振れ幅x, 振れ幅y, x周回数, y周回数, 半径, 位相
    // 位置は画面の幅・高さに対する割合、半径は長辺に対する割合。
    // 周回数(1ループあたり)は整数にすること。整数でないと継ぎ目ができる。
    private static final float[][] ORBS = {
            {0.20f, 0.18f, 0.30f, 0.14f, 1f, 1f, 0.40f, 0.0f},
            {0.85f, 0.42f, 0.28f, 0.22f, 1f, 2f, 0.38f, 1.7f},
            {0.18f, 0.72f, 0.32f, 0.16f, 2f, 1f, 0.34f, 3.1f},
            {0.78f, 0.90f, 0.34f, 0.14f, 1f, 1f, 0.31f, 4.4f},
    };

    /** 画面を作り直しても再利用する。 */
    private static final Bitmap[] SPRITES = new Bitmap[COLORS.length];

    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
    private final Paint grain = new Paint();
    private final RectF target = new RectF();
    private boolean animating;
    private long startedAt;
    private long elapsed;

    public GlowBackgroundView(Context context, AttributeSet attrs) {
        super(context, attrs);
        grain.setShader(new BitmapShader(createGrain(),
                Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
    }

    /** 画面が前面にある間だけ true にする。false の間は静止画になる。 */
    void setAnimating(boolean value) {
        if (animating == value) {
            return;
        }
        long now = SystemClock.uptimeMillis();
        if (value) {
            startedAt = now - elapsed; // 止めた位置から再開する
        } else {
            elapsed = (now - startedAt) % LOOP_MS;
        }
        animating = value;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawColor(BASE);
        int width = getWidth();
        int height = getHeight();
        float side = Math.max(width, height);
        long time = animating ? (SystemClock.uptimeMillis() - startedAt) % LOOP_MS : elapsed;
        double turn = 2 * Math.PI * time / LOOP_MS;
        for (int i = 0; i < ORBS.length; i++) {
            float[] o = ORBS[i];
            double px = turn * o[4] + o[7];
            double py = turn * o[5] + o[7];
            float x = width * (o[0] + o[2] * (float) Math.sin(px));
            float y = height * (o[1] + o[3] * (float) Math.cos(py));
            float r = side * o[6] * (1f + 0.10f * (float) Math.sin(turn * 2 + o[7]));
            target.set(x - r, y - r, x + r, y + r);
            canvas.drawBitmap(sprite(i), null, target, paint);
        }
        // ごく薄い粒状ノイズで、暗い部分のグラデーションの縞を目立たなくする
        canvas.drawRect(0, 0, width, height, grain);
        if (animating) {
            postInvalidateDelayed(FRAME_MS);
        }
    }

    /**
     * 中心から外へガウス曲線でなめらかに消える光。
     * 1画素ごとに不透明度の端数を乱数で丸めて、段差(バンディング)を防ぐ。
     */
    private static Bitmap sprite(int index) {
        if (SPRITES[index] == null) {
            int[] pixels = new int[SPRITE * SPRITE];
            Random random = new Random(index);
            float half = SPRITE / 2f;
            float edge = (float) Math.exp(-4.0);
            for (int y = 0; y < SPRITE; y++) {
                float dy = (y + 0.5f - half) / half;
                for (int x = 0; x < SPRITE; x++) {
                    float dx = (x + 0.5f - half) / half;
                    float d2 = dx * dx + dy * dy;
                    if (d2 >= 1f) {
                        continue;
                    }
                    float falloff = ((float) Math.exp(-4f * d2) - edge) / (1f - edge);
                    int a = (int) (ALPHA[index] * falloff + random.nextFloat());
                    pixels[y * SPRITE + x] = (a << 24) | COLORS[index];
                }
            }
            SPRITES[index] = Bitmap.createBitmap(pixels, SPRITE, SPRITE, Bitmap.Config.ARGB_8888);
        }
        return SPRITES[index];
    }

    private static Bitmap createGrain() {
        int[] pixels = new int[GRAIN * GRAIN];
        Random random = new Random(1);
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = (random.nextInt(4) << 24) | 0xFFFFFF;
        }
        return Bitmap.createBitmap(pixels, GRAIN, GRAIN, Bitmap.Config.ARGB_8888);
    }
}
