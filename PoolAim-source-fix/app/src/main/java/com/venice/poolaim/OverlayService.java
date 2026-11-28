package com.venice.poolaim;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;

public final class OverlayService extends Service {
    private static final String CHANNEL = "pool_overlay";
    private WindowManager windows;
    private Guide guide;
    private Button toggle;
    private WindowManager.LayoutParams guideParams;
    private boolean editing;

    @Override public IBinder onBind(Intent intent) {
        return null;
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && "stop".equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        NotificationManager notifications = getSystemService(NotificationManager.class);
        notifications.createNotificationChannel(new NotificationChannel(
                CHANNEL, "Aiming overlay", NotificationManager.IMPORTANCE_LOW));
        PendingIntent stop = PendingIntent.getService(this, 0,
                new Intent(this, OverlayService.class).setAction("stop"),
                PendingIntent.FLAG_IMMUTABLE);
        startForeground(1, new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("Pool Aim overlay")
                .setOngoing(true)
                .addAction(new Notification.Action.Builder(null, "Stop", stop).build())
                .build());

        if (!Settings.canDrawOverlays(this)) {
            stopSelf();
        } else if (guide == null) {
            try {
                showOverlay();
            } catch (WindowManager.BadTokenException | SecurityException error) {
                stopSelf();
            }
        }
        return START_NOT_STICKY;
    }

    private void showOverlay() {
        windows = getSystemService(WindowManager.class);
        guide = new Guide();
        guideParams = params(-1, -1);
        guideParams.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        guideParams.alpha = 0.7f;
        windows.addView(guide, guideParams);

        toggle = new Button(this);
        toggle.setText("Edit");
        WindowManager.LayoutParams buttonParams = params(-2, -2);
        buttonParams.gravity = Gravity.TOP | Gravity.END;
        toggle.setOnClickListener(view -> {
            editing = !editing;
            if (editing) {
                guideParams.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
            } else {
                guideParams.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
            }
            windows.updateViewLayout(guide, guideParams);
            toggle.setText(editing ? "Lock" : "Edit");
        });
        windows.addView(toggle, buttonParams);
    }

    private WindowManager.LayoutParams params(int width, int height) {
        return new WindowManager.LayoutParams(width, height,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
    }

    @Override public void onDestroy() {
        if (toggle != null && toggle.isAttachedToWindow()) {
            windows.removeViewImmediate(toggle);
        }
        if (guide != null && guide.isAttachedToWindow()) {
            windows.removeViewImmediate(guide);
        }
        super.onDestroy();
    }

    private final class Guide extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float radius = 14 * getResources().getDisplayMetrics().density;
        private final float[] x = {0.3f, 0.65f};
        private final float[] y = {0.55f, 0.45f};
        private int handle = -1;

        Guide() {
            super(OverlayService.this);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(radius / 5);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float x0 = x[0] * getWidth();
            float y0 = y[0] * getHeight();
            float x1 = x[1] * getWidth();
            float y1 = y[1] * getHeight();
            paint.setColor(0xff35c7e8);
            canvas.drawLine(x0, y0, x1, y1, paint);
            paint.setColor(0xffffffff);
            canvas.drawCircle(x0, y0, radius, paint);
            paint.setColor(0xffffdf55);
            canvas.drawCircle(x1, y1, radius, paint);
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    double first = distance(event, 0);
                    double second = distance(event, 1);
                    if (Math.min(first, second) > radius * 2) return false;
                    handle = first <= second ? 0 : 1;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (handle == -1) return false;
                    x[handle] = Math.max(0, Math.min(1, event.getX() / getWidth()));
                    y[handle] = Math.max(0, Math.min(1, event.getY() / getHeight()));
                    invalidate();
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    handle = -1;
                    return true;
                default:
                    return super.onTouchEvent(event);
            }
        }

        private double distance(MotionEvent event, int index) {
            return Math.hypot(event.getX() - x[index] * getWidth(),
                    event.getY() - y[index] * getHeight());
        }
    }
}
