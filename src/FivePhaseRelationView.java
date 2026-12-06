package com.jianyi.yixue.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Shows only the selected relation so that each arrow's direction remains easy to follow. */
public final class FivePhaseRelationView extends View {
    private static final String[] NAMES = {"火", "土", "金", "水", "木"};
    private static final int[] COLORS = {0xffa13b32, 0xff825728, 0xff6e6446, 0xff3d5c78, 0xff38664e};
    private static final String GENERATION = "木生火，火生土，土生金，金生水，水生木。";
    private static final String CONTROL = "木克土，土克水，水克火，火克金，金克木。";
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path tip = new Path();
    private final float[] xs = new float[5], ys = new float[5];
    private boolean controlling;

    private FivePhaseRelationView(Context context) {
        super(context);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    static View interactive(Context context) {
        LinearLayout panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        FivePhaseRelationView diagram = new FivePhaseRelationView(context);
        panel.addView(diagram, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout tabs = new LinearLayout(context);
        tabs.setGravity(Gravity.CENTER_VERTICAL);
        Button generates = new Button(context);
        Button controls = new Button(context);
        generates.setText("相生");
        controls.setText("相克");
        LinearLayout.LayoutParams left = new LinearLayout.LayoutParams(0, -2, 1f);
        left.rightMargin = JianYiUi.dp(context, 8);
        tabs.addView(generates, left);
        tabs.addView(controls, new LinearLayout.LayoutParams(0, -2, 1f));
        panel.addView(tabs, new LinearLayout.LayoutParams(-1, -2));

        TextView description = new TextView(context);
        JianYiUi.textStyle(description, 15, false);
        description.setTextColor(JianYiUi.BOOK_INK);
        description.setPadding(0, JianYiUi.dp(context, 9), 0, 0);
        description.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        panel.addView(description, new LinearLayout.LayoutParams(-1, -2));
        Runnable refresh = () -> {
            JianYiUi.skinButton(generates, !diagram.controlling);
            JianYiUi.skinButton(controls, diagram.controlling);
            generates.setSelected(!diagram.controlling);
            controls.setSelected(diagram.controlling);
            description.setText(diagram.controlling ? CONTROL : GENERATION);
            diagram.invalidate();
        };
        generates.setOnClickListener(view -> { diagram.controlling = false; refresh.run(); });
        controls.setOnClickListener(view -> { diagram.controlling = true; refresh.run(); });
        refresh.run();
        return panel;
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int width = resolveSize(dp(280), widthSpec);
        int height = Math.min(dp(235), Math.round(width * .88f));
        setMeasuredDimension(width, resolveSize(height, heightSpec));
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f, cy = getHeight() * .52f;
        float radius = Math.min(getWidth() * .29f, getHeight() * .34f);
        float node = Math.min(dp(21), radius * .28f);
        for (int i = 0; i < NAMES.length; i++) {
            double angle = Math.toRadians(-90 + i * 72);
            xs[i] = cx + (float) Math.cos(angle) * radius;
            ys[i] = cy + (float) Math.sin(angle) * radius;
        }
        for (int index = 0; index < NAMES.length; index++) {
            int target = (index + (controlling ? 2 : 1)) % NAMES.length;
            arrow(canvas, index, target, node);
        }
        for (int i = 0; i < NAMES.length; i++) {
            paint.setColor(COLORS[i]);
            canvas.drawCircle(xs[i], ys[i], node, paint);
            paint.setColor(0xfffff9ef);
            paint.setTextSize(Math.min(node * 1.52f, dp(24) * getResources().getConfiguration().fontScale));
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(Typeface.create("serif", Typeface.BOLD));
            Paint.FontMetrics metrics = paint.getFontMetrics();
            canvas.drawText(NAMES[i], xs[i], ys[i] - (metrics.ascent + metrics.descent) / 2f, paint);
        }
    }

    private void arrow(Canvas canvas, int start, int end, float node) {
        float dx = xs[end] - xs[start], dy = ys[end] - ys[start];
        float length = (float) Math.hypot(dx, dy);
        if (length <= 2 * node) return;
        float ux = dx / length, uy = dy / length;
        float inset = node + dp(4);
        float x = xs[end] - ux * inset, y = ys[end] - uy * inset;
        float size = dp(7);
        paint.setColor(COLORS[start]);
        paint.setStrokeWidth(dp(2));
        canvas.drawLine(xs[start] + ux * inset, ys[start] + uy * inset, x, y, paint);
        tip.reset();
        tip.moveTo(x, y);
        tip.lineTo(x - ux * size - uy * size * .55f, y - uy * size + ux * size * .55f);
        tip.lineTo(x - ux * size + uy * size * .55f, y - uy * size - ux * size * .55f);
        tip.close();
        canvas.drawPath(tip, paint);
    }

    private int dp(float value) { return JianYiUi.dp(getContext(), value); }
}
