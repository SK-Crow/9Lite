package net.ninelite.android;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;

/**
 * Shows the embedded JVM's virtual screen scaled to fit (letterboxed if needed) and maps
 * touches to virtual screen coordinates. Tap = left click, drag = camera (middle-button
 * drag), long press = right click, two-finger pinch = camera zoom.
 */
final class FrameView extends View {
    interface InputSink {
        void move(int x, int y);

        void button(int mask, boolean down);

        void scroll(int notches);

        void zoom(double factor);
    }

    private static final int LONG_PRESS_MS = 500;
    private static final int TAP_PRESS_DELAY_MS = 80;
    private static final float MOVE_SLOP_PX = 12f;

    private Bitmap bitmap;
    private int vw;
    private int vh;
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Rect src = new Rect();
    private final RectF dst = new RectF();
    private InputSink sink;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean down;
    private boolean longPressed;
    private boolean dragging;
    private boolean pinching;
    private boolean twoFinger;
    private int twoFingerMode; // 0 undecided, 1 zoom, 2 scroll
    private float pinchLastDist;
    private float twoFingerLastY;
    private float scrollAccum;
    private float scrollStep;
    private int downVx;
    private int downVy;
    private float downRawX;
    private float downRawY;
    private final int[] tmpPoint = new int[2];

    private final Runnable tapClick = new Runnable() {
        @Override
        public void run() {
            if (sink == null) {
                return;
            }
            sink.move(downVx, downVy);
            sink.button(InputClient.LEFT, true);
            sink.button(InputClient.LEFT, false);
        }
    };

    private final Runnable longPress = () -> {
        if (!down || longPressed || dragging || sink == null) {
            return;
        }
        longPressed = true;
        sink.move(downVx, downVy);
        sink.button(InputClient.RIGHT, true);
        sink.button(InputClient.RIGHT, false);
    };

    FrameView(Context context) {
        super(context);
        setBackgroundColor(0xFF000000);
        setFocusable(true);
        setFocusableInTouchMode(true);
        scrollStep = 24f * getResources().getDisplayMetrics().density;
    }

    void setInputSink(InputSink sink) {
        this.sink = sink;
    }

    /** Must be called on the UI thread. Takes ownership of pixels only until it returns. */
    void setFrame(int w, int h, int[] pixels) {
        if (bitmap == null || bitmap.getWidth() != w || bitmap.getHeight() != h) {
            bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            vw = w;
            vh = h;
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h);
        invalidate();
    }

    boolean hasFrame() {
        return bitmap != null;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (bitmap == null) {
            return;
        }
        float viewW = getWidth();
        float viewH = getHeight();
        float scale = Math.min(viewW / vw, viewH / vh);
        float dw = vw * scale;
        float dh = vh * scale;
        float ox = (viewW - dw) / 2f;
        float oy = (viewH - dh) / 2f;
        dst.set(ox, oy, ox + dw, oy + dh);
        src.set(0, 0, vw, vh);
        canvas.drawBitmap(bitmap, src, dst, paint);
    }

    private static float touchDistance(MotionEvent event) {
        if (event.getPointerCount() < 2) {
            return 0f;
        }
        float dx = event.getX(0) - event.getX(1);
        float dy = event.getY(0) - event.getY(1);
        return (float) Math.hypot(dx, dy);
    }

    private void mapTouch(MotionEvent event) {
        float scale = Math.min(getWidth() / (float) vw, getHeight() / (float) vh);
        float ox = (getWidth() - vw * scale) / 2f;
        float oy = (getHeight() - vh * scale) / 2f;
        int x = Math.round((event.getX() - ox) / scale);
        int y = Math.round((event.getY() - oy) / scale);
        tmpPoint[0] = Math.max(0, Math.min(vw - 1, x));
        tmpPoint[1] = Math.max(0, Math.min(vh - 1, y));
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (bitmap == null || sink == null) {
            return true;
        }
        int action = event.getActionMasked();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                handler.removeCallbacks(tapClick);
                handler.removeCallbacks(longPress);
                pinching = false;
                pinchLastDist = 0f;
                twoFinger = false;
                twoFingerMode = 0;
                scrollAccum = 0f;
                mapTouch(event);
                downVx = tmpPoint[0];
                downVy = tmpPoint[1];
                downRawX = event.getX();
                downRawY = event.getY();
                down = true;
                longPressed = false;
                dragging = false;
                sink.move(downVx, downVy);
                handler.postDelayed(longPress, LONG_PRESS_MS);
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
                // Second finger: cancel tap, long press and camera drag, start pinch.
                handler.removeCallbacks(tapClick);
                handler.removeCallbacks(longPress);
                if (dragging) {
                    sink.button(InputClient.MIDDLE, false);
                }
                down = false;
                longPressed = false;
                dragging = false;
                pinching = true;
                twoFinger = true;
                twoFingerMode = 0;
                scrollAccum = 0f;
                pinchLastDist = touchDistance(event);
                twoFingerLastY = (event.getY(0) + event.getY(1)) / 2f;
                return true;
            case MotionEvent.ACTION_POINTER_UP:
                if (pinching) {
                    pinchLastDist = 0f;
                    twoFingerMode = 0;
                }
                return true;
            case MotionEvent.ACTION_MOVE:
                if (pinching && event.getPointerCount() >= 2) {
                    float dist = touchDistance(event);
                    float midY = (event.getY(0) + event.getY(1)) / 2f;
                    if (twoFingerMode == 0) {
                        // First movement decides: a change in finger distance is a pinch
                        // zoom, a change in midpoint height is a two-finger drag scroll.
                        if (pinchLastDist > 1f && Math.abs(dist - pinchLastDist) > pinchLastDist * 0.05f) {
                            twoFingerMode = 1;
                        } else if (Math.abs(midY - twoFingerLastY) > scrollStep * 0.4f) {
                            twoFingerMode = 2;
                            twoFingerLastY = midY;
                            scrollAccum = 0f;
                        }
                        return true;
                    }
                    if (twoFingerMode == 1) {
                        if (pinchLastDist > 1f && dist > 1f) {
                            double factor = pinchLastDist / (double) dist;
                            if (factor < 0.5d) {
                                factor = 0.5d;
                            } else if (factor > 2.0d) {
                                factor = 2.0d;
                            }
                            if (Math.abs(factor - 1.0d) > 0.001d) {
                                sink.zoom(factor);
                            }
                        }
                        pinchLastDist = dist;
                    } else {
                        // Drag up scrolls the list down (content follows the fingers).
                        scrollAccum += twoFingerLastY - midY;
                        twoFingerLastY = midY;
                        while (scrollAccum >= scrollStep) {
                            sink.scroll(-1);
                            scrollAccum -= scrollStep;
                        }
                        while (scrollAccum <= -scrollStep) {
                            sink.scroll(1);
                            scrollAccum += scrollStep;
                        }
                    }
                    return true;
                }
                if (pinching) {
                    return true;
                }
                if (down && !longPressed) {
                    float dx = event.getX() - downRawX;
                    float dy = event.getY() - downRawY;
                    if (!dragging && dx * dx + dy * dy > MOVE_SLOP_PX * MOVE_SLOP_PX) {
                        handler.removeCallbacks(longPress);
                        dragging = true;
                        sink.move(downVx, downVy);
                        sink.button(InputClient.MIDDLE, true);
                    }
                    if (dragging) {
                        mapTouch(event);
                        sink.move(tmpPoint[0], tmpPoint[1]);
                    }
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                handler.removeCallbacks(longPress);
                if (action == MotionEvent.ACTION_CANCEL) {
                    handler.removeCallbacks(tapClick);
                }
                if (pinching) {
                    // The last finger of a pinch or two-finger scroll never counts as a tap or drag.
                    handler.removeCallbacks(tapClick);
                    pinching = false;
                    twoFinger = false;
                    twoFingerMode = 0;
                    pinchLastDist = 0f;
                    down = false;
                    longPressed = false;
                    dragging = false;
                    return true;
                }
                if (down && !longPressed) {
                    if (dragging) {
                        mapTouch(event);
                        sink.move(tmpPoint[0], tmpPoint[1]);
                        sink.button(InputClient.MIDDLE, false);
                    } else if (action == MotionEvent.ACTION_UP) {
                        // Let the client draw a frame with the pointer at the tap
                        // point first, so the click acts on the menu for that spot
                        // instead of the menu left from the previous touch.
                        handler.removeCallbacks(tapClick);
                        handler.postDelayed(tapClick, TAP_PRESS_DELAY_MS);
                    }
                }
                down = false;
                longPressed = false;
                dragging = false;
                return true;
            default:
                return true;
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
