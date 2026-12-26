package com.akhil.cubemaster;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.Chronometer;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.os.SystemClock;

import cs.min2phase.Search;
import cs.min2phase.Tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class MainActivity extends Activity {
    // Facelet order required by min2phase: U, R, F, D, L, B.
    private static final String[] FACE_NAMES = {"U · TOP", "R · RIGHT", "F · FRONT", "D · BOTTOM", "L · LEFT", "B · BACK"};
    private static final char[] FACE_LETTERS = {'U','R','F','D','L','B'};
    private static final int[] PALETTE = {
        Color.WHITE, Color.RED, Color.GREEN, Color.YELLOW, 0xffff8800, Color.BLUE
    };
    private static final String[] COLOR_NAMES = {"White","Red","Green","Yellow","Orange","Blue"};

    private final int[][] stickers = new int[6][9];
    private int face = 0, selectedColor = 0;
    private LinearLayout root, grid;
    private TextView faceTitle, status, colorTitle, solutionText, stepText;
    private Chronometer timer;
    private List<String> moves = new ArrayList<>();
    private int moveIndex = 0;
    private boolean solving = false;

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        resetCube(false);
        showHome();
    }

    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density); }

    private TextView label(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(Color.rgb(25,32,45));
        t.setGravity(Gravity.CENTER); t.setPadding(dp(8),dp(8),dp(8),dp(8));
        return t;
    }

    private Button button(String s, Runnable action) {
        Button b = new Button(this); b.setText(s);
        b.setOnClickListener(v -> action.run());
        return b;
    }

    private LinearLayout vertical() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(16),dp(12),dp(16),dp(18));
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        return l;
    }

    private void base(String subtitle) {
        root = vertical();
        root.setBackgroundColor(Color.rgb(246,248,252));
        TextView title = label("CUBE MASTER 3×3",25);
        title.setTypeface(null,Typeface.BOLD);
        root.addView(title);
        root.addView(label(subtitle,14));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
    }

    private void resetCube(boolean toast) {
        for (int f=0; f<6; f++) for (int i=0; i<9; i++) stickers[f][i]=f;
        face=0; selectedColor=0; moves.clear(); moveIndex=0;
        if (toast) Toast.makeText(this,"Cube reset",Toast.LENGTH_SHORT).show();
    }

    private void showHome() {
        base("Offline 3×3 solver · Kociemba two-phase");
        root.addView(label("Solve your cube step by step",18));
        root.addView(button("ENTER / EDIT CUBE COLOURS",this::showEditor));
        root.addView(button("GENERATE RANDOM SCRAMBLE",this::makeScramble));
        root.addView(button("SOLVE MY CUBE",this::solveCube));
        root.addView(button("CUBE TIMER",this::showTimer));
        root.addView(label("How to enter: select a face, choose a colour, then tap its 3×3 stickers. Centre stickers are fixed.",13));
        status=label("Ready. Enter all six faces in U, R, F, D, L, B order.",13);
        root.addView(status);
    }

    private void showEditor() {
        base("Tap a colour, then tap the squares to paint each face");
        faceTitle=label(FACE_NAMES[face],21); faceTitle.setTypeface(null,Typeface.BOLD);
        root.addView(faceTitle);
        grid=new LinearLayout(this); grid.setOrientation(LinearLayout.VERTICAL);
        renderGrid(); root.addView(grid);
        colorTitle=label("Selected: "+COLOR_NAMES[selectedColor],14);
        root.addView(colorTitle);
        LinearLayout palette=new LinearLayout(this); palette.setGravity(Gravity.CENTER);
        for(int c=0;c<6;c++){
            final int chosen=c;
            Button p=new Button(this); p.setText(String.valueOf(COLOR_NAMES[c].charAt(0)));
            p.setTextColor(c==0||c==3?Color.BLACK:Color.WHITE);
            p.setBackgroundTintList(android.content.res.ColorStateList.valueOf(PALETTE[c]));
            p.setOnClickListener(v->{selectedColor=chosen;colorTitle.setText("Selected: "+COLOR_NAMES[chosen]);});
            palette.addView(p,new LinearLayout.LayoutParams(0,dp(54),1));
        }
        root.addView(palette);
        LinearLayout nav=new LinearLayout(this); nav.setGravity(Gravity.CENTER);
        nav.addView(button("← PREVIOUS",()->changeFace(-1)));
        nav.addView(button("NEXT →",()->changeFace(1)));
        root.addView(nav);
        root.addView(button("SOLVE THIS CUBE",this::solveCube));
        root.addView(button("RANDOM SCRAMBLE",this::makeScramble));
        root.addView(button("RESET",()->{resetCube(true);showEditor();}));
        root.addView(button("HOME",this::showHome));
    }

    private void renderGrid() {
        grid.removeAllViews();
        for(int row=0;row<3;row++){
            LinearLayout line=new LinearLayout(this); line.setGravity(Gravity.CENTER);
            for(int col=0;col<3;col++){
                final int index=row*3+col;
                Button cell=new Button(this);
                cell.setText(index==4?"●":" ");
                cell.setTextColor(Color.BLACK);
                cell.setBackgroundTintList(android.content.res.ColorStateList.valueOf(PALETTE[stickers[face][index]]));
                cell.setOnClickListener(v->{
                    if(index==4) return;
                    stickers[face][index]=selectedColor;
                    renderGrid();
                });
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(76),dp(66));
                p.setMargins(dp(2),dp(2),dp(2),dp(2)); line.addView(cell,p);
            }
            grid.addView(line);
        }
    }

    private void changeFace(int delta) {
        face=(face+delta+6)%6;
        faceTitle.setText(FACE_NAMES[face]); renderGrid();
    }

    private String toFacelets() throws Exception {
        int[] centers=new int[6];
        boolean[] seen=new boolean[6];
        for(int f=0;f<6;f++){
            centers[f]=stickers[f][4];
            if(centers[f]<0||centers[f]>=6||seen[centers[f]]) throw new Exception("Each face must have a different centre colour.");
            seen[centers[f]]=true;
        }
        int[] counts=new int[6];
        StringBuilder cube=new StringBuilder(54);
        for(int f=0;f<6;f++) for(int i=0;i<9;i++){
            int color=stickers[f][i];
            if(color<0||color>=6) throw new Exception("Unknown sticker colour.");
            counts[color]++;
            int mapped=-1;
            for(int k=0;k<6;k++) if(centers[k]==color) mapped=k;
            if(mapped<0) throw new Exception("A sticker colour does not match any centre.");
            cube.append(FACE_LETTERS[mapped]);
        }
        for(int c=0;c<6;c++) if(counts[c]!=9)
            throw new Exception("Each colour must appear exactly 9 times. "+COLOR_NAMES[c]+" has "+counts[c]+".");
        return cube.toString();
    }

    private void solveCube() {
        final String facelets;
        try { facelets=toFacelets(); }
        catch(Exception e){Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show();return;}
        Toast.makeText(this,"Solving cube…",Toast.LENGTH_SHORT).show();
        new Thread(()->{
            try {
                Search.init();
                String answer=new Search().solution(facelets,24,100000000,0,Search.APPEND_LENGTH);
                runOnUiThread(()->{
                    if(answer==null||answer.startsWith("Error")){
                        Toast.makeText(this,"Invalid or impossible cube: "+answer,Toast.LENGTH_LONG).show();
                    } else {
                        String clean=answer.replaceAll("\\s*\\([^)]*\\)\\s*$","").trim();
                        moves=new ArrayList<>();
                        for(String m:clean.split("\\s+")) if(!m.isEmpty()) moves.add(m);
                        moveIndex=0; showSolution(answer);
                    }
                });
            } catch(Exception ex){
                runOnUiThread(()->Toast.makeText(this,"Solver error: "+ex.getMessage(),Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void showSolution(String full) {
        base("Your cube solution");
        root.addView(label("Solution found · "+moves.size()+" moves",20));
        solutionText=label(full,17); root.addView(solutionText);
        stepText=label("",20); stepText.setTypeface(null,Typeface.BOLD); root.addView(stepText);
        updateStep();
        LinearLayout controls=new LinearLayout(this); controls.setGravity(Gravity.CENTER);
        controls.addView(button("← BACK",()->{if(moveIndex>0)moveIndex--;updateStep();}));
        controls.addView(button("NEXT MOVE →",()->{if(moveIndex<moves.size())moveIndex++;updateStep();}));
        root.addView(controls);
        root.addView(button("START OVER",()->{moveIndex=0;updateStep();}));
        root.addView(button("EDIT CUBE",this::showEditor));
        root.addView(button("HOME",this::showHome));
        root.addView(label("Notation: R = right clockwise, R' = counter-clockwise, R2 = half turn. Hold the cube with the same face orientation while following the moves.",13));
    }

    private void updateStep() {
        if(moves.isEmpty()||moveIndex>=moves.size()) stepText.setText("🎉 Solved! All moves completed.");
        else stepText.setText("Move "+(moveIndex+1)+" of "+moves.size()+"\n"+moves.get(moveIndex));
    }

    private String createScramble() {
        String[] faces = {"U","D","L","R","F","B"};
        String[] suffix = {"","'","2"};
        Random random = new Random();
        StringBuilder out = new StringBuilder();
        String previous = "";
        for (int i=0;i<25;i++) {
            String next;
            do { next=faces[random.nextInt(faces.length)]; } while(next.equals(previous));
            if (i>0) out.append(' ');
            out.append(next).append(suffix[random.nextInt(suffix.length)]);
            previous=next;
        }
        return out.toString();
    }

    private void makeScramble() {
        new Thread(()->{
            try {
                String scramble=createScramble();
                String facelets=Tools.fromScramble(scramble);
                runOnUiThread(()->{
                    try {
                        applyFacelets(facelets);
                        showEditor();
                        Toast.makeText(this,"Scramble generated. Cube colours updated.",Toast.LENGTH_LONG).show();
                    } catch(Exception e){Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show();}
                });
            } catch(Exception e){runOnUiThread(()->Toast.makeText(this,"Scramble error: "+e.getMessage(),Toast.LENGTH_LONG).show());}
        }).start();
    }

    private void applyFacelets(String facelets) {
        if(facelets==null||facelets.length()!=54) throw new IllegalArgumentException("Scramble generator returned an invalid cube.");
        for(int f=0;f<6;f++) for(int i=0;i<9;i++){
            char ch=facelets.charAt(f*9+i);
            int target=-1;
            for(int k=0;k<6;k++) if(FACE_LETTERS[k]==ch) target=k;
            if(target<0) throw new IllegalArgumentException("Unexpected facelet character: "+ch);
            stickers[f][i]=target;
        }
        face=0;
    }

    private void showTimer() {
        base("Practice your solve time");
        timer=new Chronometer(this);
        timer.setTextSize(38); timer.setGravity(Gravity.CENTER);
        timer.setFormat("%s"); root.addView(timer);
        root.addView(button("START",()->timer.start()));
        root.addView(button("STOP",()->timer.stop()));
        root.addView(button("RESET",()->{timer.stop();timer.setBase(SystemClock.elapsedRealtime());}));
        timer.setBase(SystemClock.elapsedRealtime());
        root.addView(button("HOME",this::showHome));
    }
}
