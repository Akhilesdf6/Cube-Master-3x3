package com.akhil.cubemaster;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.content.Intent;
import android.provider.MediaStore;
import android.animation.ObjectAnimator;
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
    private static final int REQUEST_FACE_PHOTO = 7301;
    private CubePreview cubePreview;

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
        cubePreview = new CubePreview();
        root.addView(cubePreview, new LinearLayout.LayoutParams(dp(280), dp(190)));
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
        root.addView(button("SCAN FACE WITH CAMERA",this::scanFace));
        root.addView(button("ROTATE 3D CUBE",this::animateCube));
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
                    renderGrid(); if(cubePreview!=null) cubePreview.invalidate();
                });
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(76),dp(66));
                p.setMargins(dp(2),dp(2),dp(2),dp(2)); line.addView(cell,p);
            }
            grid.addView(line);
        }
    }

    private void changeFace(int delta) {
        face=(face+delta+6)%6;
        faceTitle.setText(FACE_NAMES[face]); renderGrid(); if(cubePreview!=null) cubePreview.invalidate();
    }


    private void scanFace() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (intent.resolveActivity(getPackageManager()) != null) startActivityForResult(intent, REQUEST_FACE_PHOTO);
        else Toast.makeText(this, "No camera app found.", Toast.LENGTH_LONG).show();
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_FACE_PHOTO || resultCode != RESULT_OK || data == null || data.getExtras() == null) return;
        Object value = data.getExtras().get("data");
        if (!(value instanceof Bitmap)) { Toast.makeText(this, "No photo returned. Try again.", Toast.LENGTH_LONG).show(); return; }
        Bitmap photo = (Bitmap)value;
        for (int row=0; row<3; row++) for (int col=0; col<3; col++) {
            int x=Math.max(0,Math.min(photo.getWidth()-1,(int)(photo.getWidth()*(0.22f+col*0.28f))));
            int y=Math.max(0,Math.min(photo.getHeight()-1,(int)(photo.getHeight()*(0.22f+row*0.28f))));
            stickers[face][row*3+col]=classifyColor(photo.getPixel(x,y));
        }
        renderGrid();
        if (cubePreview!=null) cubePreview.invalidate();
        Toast.makeText(this, "Face scanned. Check the colours and correct any mistakes.", Toast.LENGTH_LONG).show();
    }

    private int classifyColor(int rgb) {
        int[][] refs={{245,245,245},{205,35,45},{20,145,65},{245,215,20},{245,115,20},{35,75,190}};
        double best=Double.MAX_VALUE; int winner=0;
        for(int i=0;i<refs.length;i++) {
            double dr=Color.red(rgb)-refs[i][0], dg=Color.green(rgb)-refs[i][1], db=Color.blue(rgb)-refs[i][2];
            double score=dr*dr+dg*dg+db*db;
            if(score<best){best=score;winner=i;}
        }
        return winner;
    }

    private void animateCube() {
        if(cubePreview==null) return;
        ObjectAnimator animator=ObjectAnimator.ofFloat(cubePreview,"rotationY",0f,360f);
        animator.setDuration(1100); animator.start();
    }

    private class CubePreview extends View {
        private final android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        CubePreview(){super(MainActivity.this);}
        private void tile(Canvas c,float[][] pts,int color) {
            android.graphics.Path path=new android.graphics.Path(); path.moveTo(pts[0][0],pts[0][1]);
            for(int i=1;i<pts.length;i++) path.lineTo(pts[i][0],pts[i][1]);
            path.close(); paint.setColor(color); paint.setStyle(android.graphics.Paint.Style.FILL); c.drawPath(path,paint);
            paint.setColor(Color.DKGRAY); paint.setStyle(android.graphics.Paint.Style.STROKE); paint.setStrokeWidth(2); c.drawPath(path,paint);
        }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas); canvas.save();
            float scale=Math.min(getWidth()/280f,getHeight()/190f); canvas.scale(scale,scale);
            float ox=58,oy=35,cell=32,d=16;
            for(int row=0;row<3;row++) for(int col=0;col<3;col++) {
                int i=row*3+col; float x=ox+col*cell,y=oy+row*cell;
                tile(canvas,new float[][]{{x,y},{x+cell,y},{x+cell+d,y-d},{x+d,y-d}},PALETTE[stickers[0][i]]);
                tile(canvas,new float[][]{{x,y},{x+cell,y},{x+cell,y+cell},{x,y+cell}},PALETTE[stickers[2][i]]);
                tile(canvas,new float[][]{{x+cell,y},{x+cell+d,y-d},{x+cell+d,y+cell-d},{x+cell,y+cell}},PALETTE[stickers[1][i]]);
            }
            canvas.restore();
        }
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
