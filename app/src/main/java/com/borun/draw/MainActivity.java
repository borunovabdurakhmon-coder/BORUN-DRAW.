package com.borun.draw;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private DrawingView drawing;
    private int selectedColor = Color.WHITE;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(15, 17, 23));
        getWindow().setNavigationBarColor(Color.rgb(15, 17, 23));
        getWindow().getDecorView().setSystemUiVisibility(0);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(15, 17, 23));

        TextView title = new TextView(this);
        title.setText("BORUN DRAW   •   Studio");
        title.setTextColor(Color.WHITE);
        title.setTextSize(20);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setPadding(18, 14, 12, 14);
        title.setTypeface(null, 1);
        root.addView(title, new LinearLayout.LayoutParams(-1, dp(58)));

        LinearLayout tools = new LinearLayout(this);
        tools.setGravity(Gravity.CENTER);
        tools.setPadding(6, 4, 6, 8);
        addTool(tools, "Undo", v -> drawing.undo());
        addTool(tools, "Eraser", v -> drawing.setEraser());
        addTool(tools, "Clear", v -> drawing.clear());
        addTool(tools, "Save", v -> drawing.saveToGallery());
        root.addView(tools, new LinearLayout.LayoutParams(-1, dp(54)));

        drawing = new DrawingView(this);
        root.addView(drawing, new LinearLayout.LayoutParams(-1, 0, 1));

        TextView hint = new TextView(this);
        hint.setText("ЦВЕТ КИСТИ");
        hint.setTextColor(Color.rgb(155, 163, 180));
        hint.setTextSize(11);
        hint.setPadding(16, 8, 8, 2);
        root.addView(hint);

        LinearLayout palette = new LinearLayout(this);
        palette.setGravity(Gravity.CENTER);
        palette.setPadding(8, 6, 8, 14);
        int[] colors = {Color.WHITE, Color.BLACK, Color.RED, 0xffff9800, Color.YELLOW,
                Color.GREEN, Color.CYAN, 0xff2196f3, 0xff9c27b0, 0xffff4081};
        for (int color : colors) {
            View swatch = new View(this);
            swatch.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color));
            android.graphics.drawable.GradientDrawable shape = new android.graphics.drawable.GradientDrawable();
            shape.setColor(color);
            shape.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            shape.setStroke(dp(2), 0xff555b6b);
            swatch.setBackground(shape);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(29), dp(29));
            p.setMargins(dp(5), 0, dp(5), 0);
            swatch.setOnClickListener(v -> drawing.setColor(color));
            palette.addView(swatch, p);
        }
        root.addView(palette, new LinearLayout.LayoutParams(-1, dp(54)));
        setContentView(root);
    }

    private void addTool(LinearLayout row, String label, View.OnClickListener action) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(11);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff292e3b));
        b.setOnClickListener(action);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(44), 1);
        p.setMargins(dp(3), 0, dp(3), 0);
        row.addView(b, p);
    }

    private int dp(float value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }
}
