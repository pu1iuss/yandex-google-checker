package com.checker.yandexgoogle;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

public final class PatternBackgroundDrawable extends Drawable {

    private final Paint paint = new Paint(
            Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG
    );

    private final Path starPath = new Path();

    private final float density;
    private final int backgroundColor;
    private final int accentColor;
    private final boolean darkMode;

    private int drawableAlpha = 255;

    public PatternBackgroundDrawable(
            Context context,
            int backgroundColor,
            int accentColor,
            boolean darkMode
    ) {
        density = context.getResources()
                .getDisplayMetrics().density;
        this.backgroundColor = backgroundColor;
        this.accentColor = accentColor;
        this.darkMode = darkMode;

        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStyle(Paint.Style.STROKE);
    }

    private float dp(float value) {
        return value * density;
    }

    @Override
    public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        if (bounds.isEmpty()) {
            return;
        }

        int save = canvas.save();
        canvas.clipRect(bounds);
        canvas.translate(bounds.left, bounds.top);
        canvas.drawColor(backgroundColor);

        int alpha = Math.round(
                (darkMode ? 30 : 23) * drawableAlpha / 255f
        );

        paint.setColor(accentColor);
        paint.setAlpha(alpha);
        paint.setStrokeWidth(dp(1.25f));
        paint.setStyle(Paint.Style.STROKE);

        float width = bounds.width();
        float height = bounds.height();

        drawCircle(canvas, width * 0.12f, height * 0.13f, dp(6));
        drawStar(canvas, width * 0.84f, height * 0.19f, dp(7));

        drawSquare(canvas, width * 0.24f, height * 0.37f, dp(6));
        drawCircle(canvas, width * 0.91f, height * 0.49f, dp(7));
        drawCircle(canvas, width * 0.49f, height * 0.59f, dp(3.5f));

        drawStar(canvas, width * 0.10f, height * 0.73f, dp(6));
        drawSquare(canvas, width * 0.73f, height * 0.83f, dp(7));
        drawStar(canvas, width * 0.37f, height * 0.94f, dp(5));
        drawSquare(canvas, width * 0.89f, height * 0.92f, dp(4));

        canvas.restoreToCount(save);
    }

    private void drawCircle(
            Canvas canvas,
            float centerX,
            float centerY,
            float radius
    ) {
        canvas.drawCircle(centerX, centerY, radius, paint);
    }

    private void drawSquare(
            Canvas canvas,
            float centerX,
            float centerY,
            float radius
    ) {
        float corner = dp(2.5f);
        canvas.drawRoundRect(
                centerX - radius,
                centerY - radius,
                centerX + radius,
                centerY + radius,
                corner,
                corner,
                paint
        );
    }

    private void drawStar(
            Canvas canvas,
            float centerX,
            float centerY,
            float radius
    ) {
        starPath.reset();

        for (int i = 0; i < 10; i++) {
            double angle = -Math.PI / 2.0 + i * Math.PI / 5.0;
            float currentRadius = (i % 2 == 0)
                    ? radius
                    : radius * 0.42f;

            float x = centerX
                    + (float) Math.cos(angle) * currentRadius;
            float y = centerY
                    + (float) Math.sin(angle) * currentRadius;

            if (i == 0) {
                starPath.moveTo(x, y);
            } else {
                starPath.lineTo(x, y);
            }
        }

        starPath.close();
        canvas.drawPath(starPath, paint);
    }

    @Override
    public void setAlpha(int alpha) {
        drawableAlpha = Math.max(0, Math.min(255, alpha));
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        paint.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.OPAQUE;
    }
}
