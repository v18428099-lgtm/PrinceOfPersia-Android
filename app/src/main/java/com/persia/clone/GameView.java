package com.persia.clone;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

public class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {
    private Thread gameThread;
    private volatile boolean running = false;
    private final SurfaceHolder holder;
    private final SoundManager soundManager;
    private final GameEngine engine;
    private final Renderer renderer;
    private final Paint uiPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    // Touch button rectangles (computed dynamically in screen coordinates)
    private final RectF btnLeft = new RectF();
    private final RectF btnRight = new RectF();
    private final RectF btnUp = new RectF();
    private final RectF btnDown = new RectF();
    private final RectF btnJump = new RectF();
    private final RectF btnAttack = new RectF();
    private final RectF btnAction = new RectF();
    private final RectF btnWalk = new RectF();
    private final RectF btnMute = new RectF();
    private final RectF btnSave = new RectF();
    private final RectF btnLoad = new RectF();

    public GameView(Context context) {
        super(context);
        holder = getHolder();
        holder.addCallback(this);
        setFocusable(true);
        setFocusableInTouchMode(true);
        soundManager = new SoundManager();
        engine = new GameEngine(soundManager);
        renderer = new Renderer();
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        running = true;
        gameThread = new Thread(this);
        gameThread.start();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        layoutTouchControls(width, height);
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        running = false;
        if (gameThread != null) {
            try {
                gameThread.join(500);
            } catch (InterruptedException ignored) {
            }
        }
    }

    public void pause() {
        running = false;
        if (gameThread != null) {
            try {
                gameThread.join(500);
            } catch (InterruptedException ignored) {
            }
        }
    }

    public void resume() {
        if (!running && holder.getSurface().isValid()) {
            running = true;
            gameThread = new Thread(this);
            gameThread.start();
        }
    }

    public void release() {
        soundManager.release();
    }

    private void layoutTouchControls(int w, int h) {
        float unit = Math.min(w, h) * 0.14f;
        float pad = unit * 0.25f;

        // Left side D-pad
        btnLeft.set(pad, h - unit * 1.4f - pad, pad + unit, h - unit * 0.4f - pad);
        btnRight.set(pad + unit * 1.95f, h - unit * 1.4f - pad, pad + unit * 2.95f, h - unit * 0.4f - pad);
        btnUp.set(pad + unit * 0.98f, h - unit * 2.35f - pad, pad + unit * 1.98f, h - unit * 1.35f - pad);
        btnDown.set(pad + unit * 0.98f, h - unit * 0.95f - pad * 0.4f, pad + unit * 1.98f, h - pad * 0.4f);

        // Right side action buttons
        btnJump.set(w - pad - unit * 1.1f, h - unit * 2.25f - pad, w - pad, h - unit * 1.15f - pad);
        btnAttack.set(w - pad - unit * 2.4f, h - unit * 1.25f - pad, w - pad - unit * 1.3f, h - unit * 0.15f - pad);
        btnAction.set(w - pad - unit * 1.1f, h - unit * 1.1f - pad * 0.4f, w - pad, h - pad * 0.4f);
        btnWalk.set(w - pad - unit * 2.4f, h - unit * 2.35f - pad, w - pad - unit * 1.3f, h - unit * 1.35f - pad);

        // Top-right utility buttons: Save, Load, Mute
        float topY = pad * 0.7f;
        float topH = unit * 0.65f;
        btnMute.set(w - pad - unit * 0.85f, topY, w - pad * 0.7f, topY + topH);
        btnLoad.set(w - pad - unit * 1.85f, topY, w - pad - unit * 1.0f, topY + topH);
        btnSave.set(w - pad - unit * 2.85f, topY, w - pad - unit * 2.0f, topY + topH);
    }

    @Override
    public void run() {
        long lastTime = System.nanoTime();
        while (running) {
            long now = System.nanoTime();
            float dt = (now - lastTime) / 1_000_000_000f;
            lastTime = now;

            engine.update(dt);

            Canvas canvas = holder.lockCanvas();
            if (canvas != null) {
                try {
                    synchronized (holder) {
                        drawFrame(canvas);
                    }
                } finally {
                    holder.unlockCanvasAndPost(canvas);
                }
            }

            try {
                Thread.sleep(16);
            } catch (InterruptedException ignored) {
            }
        }
    }

    private void drawFrame(Canvas canvas) {
        int sw = canvas.getWidth();
        int sh = canvas.getHeight();
        canvas.drawColor(Color.BLACK);

        // Fit 320x200 preserving aspect ratio
        float scale = Math.min(sw / GameEngine.VIRTUAL_W, sh / GameEngine.VIRTUAL_H);
        float offsetX = (sw - GameEngine.VIRTUAL_W * scale) * 0.5f;
        float offsetY = (sh - GameEngine.VIRTUAL_H * scale) * 0.5f;

        canvas.save();
        canvas.translate(offsetX, offsetY);
        canvas.scale(scale, scale);
        renderer.render(canvas, engine);
        canvas.restore();

        drawTouchControls(canvas);
    }

    private void drawTouchControls(Canvas canvas) {
        drawControlButton(canvas, btnLeft, "◄", engine.inputLeft);
        drawControlButton(canvas, btnRight, "►", engine.inputRight);
        drawControlButton(canvas, btnUp, "▲", engine.inputUp);
        drawControlButton(canvas, btnDown, "▼", engine.inputDown);
        drawControlButton(canvas, btnJump, "JMP", engine.inputJump);
        drawControlButton(canvas, btnAttack, "ATK", engine.inputAttack);
        drawControlButton(canvas, btnAction, "ACT", engine.inputAction);
        drawControlButton(canvas, btnWalk, "WLK", engine.inputWalk);
        drawControlButton(canvas, btnSave, "SAV", false);
        drawControlButton(canvas, btnLoad, "LOD", false);
        drawControlButton(canvas, btnMute, soundManager.isMuted() ? "🔇" : "🔊", false);
    }

    private void drawControlButton(Canvas canvas, RectF r, String label, boolean pressed) {
        uiPaint.setStyle(Paint.Style.FILL);
        uiPaint.setColor(pressed ? Color.argb(145, 245, 195, 80) : Color.argb(75, 220, 220, 230));
        canvas.drawRoundRect(r, 18f, 18f, uiPaint);

        uiPaint.setStyle(Paint.Style.STROKE);
        uiPaint.setStrokeWidth(2.5f);
        uiPaint.setColor(Color.argb(120, 255, 255, 255));
        canvas.drawRoundRect(r, 18f, 18f, uiPaint);

        uiPaint.setStyle(Paint.Style.FILL);
        uiPaint.setColor(Color.argb(210, 255, 255, 255));
        uiPaint.setTextSize(r.height() * 0.34f);
        uiPaint.setTextAlign(Paint.Align.CENTER);
        Paint.FontMetrics fm = uiPaint.getFontMetrics();
        float textY = r.centerY() - (fm.ascent + fm.descent) * 0.5f;
        canvas.drawText(label, r.centerX(), textY, uiPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            int idx = event.getActionIndex();
            float tx = event.getX(idx);
            float ty = event.getY(idx);
            if (btnMute.contains(tx, ty)) {
                soundManager.setMuted(!soundManager.isMuted());
                return true;
            }
            if (btnSave.contains(tx, ty)) {
                getContext().getSharedPreferences("pop_save", Context.MODE_PRIVATE)
                        .edit()
                        .putInt("level", engine.currentLevelNumber)
                        .putInt("maxHp", engine.prince.maxHp)
                        .putFloat("timeLeft", engine.timeRemaining)
                        .apply();
                engine.showBanner("GAME SAVED (LVL " + engine.currentLevelNumber + ")", 1.6f);
                return true;
            }
            if (btnLoad.contains(tx, ty)) {
                android.content.SharedPreferences prefs =
                        getContext().getSharedPreferences("pop_save", Context.MODE_PRIVATE);
                int lvl = prefs.getInt("level", -1);
                if (lvl > 0) {
                    int maxHp = prefs.getInt("maxHp", 3);
                    float timeLeft = prefs.getFloat("timeLeft", 3600f);
                    engine.restoreFromSave(lvl, maxHp, timeLeft);
                } else {
                    engine.showBanner("NO SAVE FOUND", 1.5f);
                }
                return true;
            }
        }

        // Recompute all active pointers
        boolean left = false, right = false, up = false, down = false;
        boolean jump = false, attack = false, act = false, walk = false;

        if (action != MotionEvent.ACTION_UP && action != MotionEvent.ACTION_CANCEL) {
            int count = event.getPointerCount();
            for (int i = 0; i < count; i++) {
                if (action == MotionEvent.ACTION_POINTER_UP && i == event.getActionIndex()) {
                    continue;
                }
                float px = event.getX(i);
                float py = event.getY(i);
                if (btnLeft.contains(px, py)) left = true;
                if (btnRight.contains(px, py)) right = true;
                if (btnUp.contains(px, py)) up = true;
                if (btnDown.contains(px, py)) down = true;
                if (btnJump.contains(px, py)) jump = true;
                if (btnAttack.contains(px, py)) attack = true;
                if (btnAction.contains(px, py)) act = true;
                if (btnWalk.contains(px, py)) walk = true;
            }
        }

        engine.inputLeft = left;
        engine.inputRight = right;
        engine.inputUp = up;
        engine.inputDown = down;
        engine.inputJump = jump;
        engine.inputAttack = attack;
        engine.inputAction = act;
        engine.inputWalk = walk;
        return true;
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        return handleKey(keyCode, true) || super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        return handleKey(keyCode, false) || super.onKeyUp(keyCode, event);
    }

    private boolean handleKey(int keyCode, boolean pressed) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_A:
                engine.inputLeft = pressed;
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_D:
                engine.inputRight = pressed;
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_W:
                engine.inputUp = pressed;
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_S:
                engine.inputDown = pressed;
                return true;
            case KeyEvent.KEYCODE_SPACE:
            case KeyEvent.KEYCODE_Z:
                engine.inputJump = pressed;
                return true;
            case KeyEvent.KEYCODE_SHIFT_LEFT:
            case KeyEvent.KEYCODE_X:
            case KeyEvent.KEYCODE_ENTER:
                engine.inputAttack = pressed;
                return true;
            case KeyEvent.KEYCODE_E:
            case KeyEvent.KEYCODE_C:
                engine.inputAction = pressed;
                return true;
            default:
                return false;
        }
    }
}
