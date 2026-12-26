package com.akhil.cubemaster;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private final String[] faces = {"U (Top)", "R (Right)", "F (Front)", "D (Bottom)", "L (Left)", "B (Back)"};
    private final int[] colors = {
        Color.WHITE, Color.RED, Color.GREEN, Color.YELLOW, Color.rgb(255, 140, 0), Color.BLUE
    };
    private final String[] colorNames = {"White", "Red", "Green", "Yellow", "Orange", "Blue"};
    private final int[][] state = new int[6][9];
    private final Button[] squares = new Button[9];
    private int selectedFace = 0;
    private int selectedColor = 0;
    private TextView faceLabel;
    private TextView colorLabel;

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        for (int f = 0; f < 6; f++) for (int i = 0; i < 9; i++) state[f][i] = f;
        render();
    }

    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density); }
    private TextView text(String value, int size) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(Color.rgb(28, 35, 48));
        t.setGravity(Gravity.CENTER); t.setPadding(dp(8), dp(8), dp(8), dp(8));
        return t;
    }
    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_HORIZONTAL); l.setPadding(dp(16), dp(12), dp(16), dp(12));
        return l;
    }
    private void render() {
        LinearLayout root = column();
        root.setBackgroundColor(Color.rgb(246, 248, 252));
        TextView title = text("CUBE MASTER 3×3", 25); title.setTypeface(null, Typeface.BOLD);
        root.addView(title);
        root.addView(text("Enter the six faces of your cube", 15));
        faceLabel = text(faces[selectedFace], 20); faceLabel.setTypeface(null, Typeface.BOLD);
        root.addView(faceLabel);
        LinearLayout grid = new LinearLayout(this); grid.setOrientation(LinearLayout.VERTICAL);
        for (int row = 0; row < 3; row++) {
            LinearLayout line = new LinearLayout(this); line.setGravity(Gravity.CENTER);
            for (int col = 0; col < 3; col++) {
                final int index = row * 3 + col;
                Button b = new Button(this); squares[index] = b;
                b.setText(index == 4 ? "●" : " ");
                b.setTextColor(Color.BLACK);
                b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(colors[state[selectedFace][index]]));
                b.setOnClickListener(v -> {
                    if (index == 4) return;
                    state[selectedFace][index] = selectedColor;
                    render();
                });
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(68), dp(62));
                p.setMargins(dp(3), dp(3), dp(3), dp(3)); line.addView(b, p);
            }
            grid.addView(line);
        }
        root.addView(grid);
        colorLabel = text("Selected colour: " + colorNames[selectedColor], 15);
        root.addView(colorLabel);
        LinearLayout palette = new LinearLayout(this); palette.setGravity(Gravity.CENTER);
        for (int i = 0; i < 6; i++) {
            final int c = i; Button b = new Button(this); b.setText(colorNames[i].substring(0,1));
            b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(colors[i]));
            b.setOnClickListener(v -> { selectedColor = c; colorLabel.setText("Selected colour: " + colorNames[c]); });
            palette.addView(b, new LinearLayout.LayoutParams(0, dp(52), 1));
        }
        root.addView(palette);
        LinearLayout nav = new LinearLayout(this); nav.setGravity(Gravity.CENTER);
        Button prev = new Button(this); prev.setText("PREVIOUS");
        prev.setOnClickListener(v -> { selectedFace = (selectedFace + 5) % 6; render(); });
        Button next = new Button(this); next.setText("NEXT FACE");
        next.setOnClickListener(v -> { selectedFace = (selectedFace + 1) % 6; render(); });
        nav.addView(prev); nav.addView(next); root.addView(nav);
        Button solve = new Button(this); solve.setText("SOLVE MY CUBE");
        solve.setOnClickListener(v -> Toast.makeText(this,
            "Solver engine is being added. This preview only collects cube colours.",
            Toast.LENGTH_LONG).show());
        root.addView(solve);
        Button reset = new Button(this); reset.setText("RESET COLOURS");
        reset.setOnClickListener(v -> {
            for (int f = 0; f < 6; f++) for (int i = 0; i < 9; i++) state[f][i] = f;
            selectedFace = 0; selectedColor = 0; render();
        });
        root.addView(reset);
        setContentView(root);
    }
}
