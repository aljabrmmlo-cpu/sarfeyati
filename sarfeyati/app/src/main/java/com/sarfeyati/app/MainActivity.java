package com.sarfeyati.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.Random;

public class MainActivity extends Activity {
    static final int GREEN = 0xFF2FC48A, RED = 0xFFFF6F87, DARK = 0xFF12544C, BG = 0xFF0C1917, CARD = 0xFF1B302C, TEXT = 0xFFE8F4F0, MUTED = 0xFF8FADA6;
    final Random random = new Random();
    SharedPreferences prefs;
    SharedPreferences accountPrefs;
    String profile = "الحساب الأساسي";
    TextView profileLabel;
    JSONArray items;
    double start;
    FrameLayout root;
    LinearLayout list, recordings;
    TextView face, balance, message, totals;
    EditText amount, note;
    Button recordButton;
    android.media.MediaRecorder recorder;
    android.media.MediaPlayer player;
    java.io.File voiceFile;
    android.media.audiofx.LoudnessEnhancer booster;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        accountPrefs = getSharedPreferences("profiles", MODE_PRIVATE);
        profile = accountPrefs.getString("current", "الحساب الأساسي");
        if (!accountPrefs.contains("names")) accountPrefs.edit().putString("names", "[\"الحساب الأساسي\"]").putString("current", profile).apply();
        prefs = getSharedPreferences("wallet_" + profile, MODE_PRIVATE);
        start = Double.parseDouble(prefs.getString("start", "3000"));
        try { items = new JSONArray(prefs.getString("items", "[]")); }
        catch (JSONException e) { items = new JSONArray(); }

        setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC);
        root = new FrameLayout(this);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(BG);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = column();
        page.setPadding(dp(16), dp(16), dp(16), dp(16));

        LinearLayout hero = column();
        hero.setBackground(round(DARK));
        hero.setPadding(dp(16), dp(16), dp(16), dp(16));
        ImageView appLogo = new ImageView(this);
        appLogo.setImageResource(R.drawable.logo);
        LinearLayout.LayoutParams logoSize = new LinearLayout.LayoutParams(dp(76), dp(76));
        logoSize.gravity = Gravity.CENTER;
        hero.addView(appLogo, logoSize);
        appLogo.setScaleX(0.55f); appLogo.setScaleY(0.55f); appLogo.setRotation(-25f);
        appLogo.animate().scaleX(1f).scaleY(1f).rotation(0f).setDuration(900).start();
        ImageView photo = new ImageView(this);
        photo.setImageResource(R.drawable.photo);
        GradientDrawable circle = round(Color.WHITE);
        circle.setShape(GradientDrawable.OVAL);
        photo.setBackground(circle);
        photo.setClipToOutline(true);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(dp(120), dp(120));
        size.gravity = Gravity.CENTER;
        hero.addView(photo, size);
        face = text(hero, "😎", 64, Color.WHITE);
        balance = text(hero, "", 48, Color.WHITE);
        message = text(hero, "أهلاً بيك في صرفياتي", 20, 0xFFFFD66B);
        profileLabel = text(hero, "👤 " + profile + "  ·  تغيير الحساب", 14, 0xFFB7D9CF);
        profileLabel.setBackground(round(CARD));
        profileLabel.setOnClickListener(v -> chooseProfile());
        balance.setOnClickListener(v -> editStart());
        page.addView(hero);

        LinearLayout home = column(), ops = column(), records = column();
        page.addView(home);
        page.addView(ops);
        page.addView(records);
        totals = text(home, "", 20, TEXT);
        amount = input(home, "المبلغ بالجنيه");
        amount.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        note = input(home, "على إيه؟ (أكل، مواصلات، مرتب…)");

        LinearLayout voice = new LinearLayout(this);
        button(voice, "اكتب بصوتك 🗣️", DARK, 0).setOnClickListener(v -> dictate());
        recordButton = button(voice, "سجّل صوت 🎙️", DARK, 0);
        recordButton.setOnClickListener(v -> { if (recorder == null) startRecording(); else stopRecording(); });
        home.addView(voice);

        LinearLayout buttons = new LinearLayout(this);
        button(buttons, "دخل فلوس 💰", GREEN, 1);
        button(buttons, "خرج فلوس 💸", RED, -1);
        home.addView(buttons);
        text(ops, "سجل العمليات (اضغط مطولاً للمسح)", 18, MUTED);
        list = column();
        ops.addView(list);
        text(records, "تسجيلاتك (دوس للاستماع)", 18, MUTED);
        recordings = column();
        records.addView(recordings);

        scroll.addView(page);
        LinearLayout screen = column();
        screen.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout tabs = new LinearLayout(this);
        LinearLayout[] sections = {home, ops, records};
        String[] names = {"🏠 الرئيسية", "📒 العمليات", "🎙️ التسجيلات"};
        Button[] tab = new Button[3];
        for (int i = 0; i < 3; i++) {
            final int chosen = i;
            tab[i] = button(tabs, names[i], CARD, 0);
            tab[i].setTextSize(16);
            tab[i].setOnClickListener(v -> {
                for (int j = 0; j < 3; j++) {
                    sections[j].setVisibility(j == chosen ? View.VISIBLE : View.GONE);
                    tab[j].setBackground(round(j == chosen ? DARK : CARD));
                }
                scroll.scrollTo(0, 0);
            });
        }
        tab[0].performClick();
        screen.addView(tabs);
        root.addView(screen);
        setContentView(root);
        render();
        // دخول ناعم للتطبيق مع حركة الشعار والواجهة.
        screen.setAlpha(0f);
        screen.setTranslationY(dp(28));
        screen.animate().alpha(1f).translationY(0f).setDuration(650).start();
        face.setScaleX(0.65f); face.setScaleY(0.65f); face.setRotation(-18f);
        face.animate().scaleX(1f).scaleY(1f).rotation(0f).setDuration(850).start();
    }

    void chooseProfile() {
        try {
            JSONArray saved = new JSONArray(accountPrefs.getString("names", "[\"الحساب الأساسي\"]"));
            java.util.ArrayList<String> names = new java.util.ArrayList<>();
            for (int i = 0; i < saved.length(); i++) names.add(saved.optString(i));
            names.add("＋ إضافة حساب جديد");
            names.add("إدارة الحسابات");
            new AlertDialog.Builder(this).setTitle("اختار حسابك")
                .setItems(names.toArray(new String[0]), (dialog, which) -> {
                    if (which == names.size() - 2) addProfile();
                    else if (which == names.size() - 1) manageProfiles();
                    else switchProfile(names.get(which));
                }).show();
        } catch (JSONException e) { addProfile(); }
    }

    void addProfile() {
        EditText field = new EditText(this);
        field.setSingleLine(true); field.setHint("اسم الحساب"); style(field);
        new AlertDialog.Builder(this).setTitle("حساب جديد").setView(field)
            .setPositiveButton("إنشاء", (d, w) -> {
                String name = field.getText().toString().trim();
                if (name.isEmpty()) return;
                try {
                    JSONArray names = new JSONArray(accountPrefs.getString("names", "[\"الحساب الأساسي\"]"));
                    for (int i = 0; i < names.length(); i++) if (name.equalsIgnoreCase(names.optString(i))) {
                        Toast.makeText(this, "الاسم موجود بالفعل", Toast.LENGTH_SHORT).show(); return;
                    }
                    names.put(name); accountPrefs.edit().putString("names", names.toString()).apply();
                    switchProfile(name);
                } catch (JSONException ignored) {}
            }).setNegativeButton("إلغاء", null).show();
    }

    void manageProfiles() {
        try {
            JSONArray names = new JSONArray(accountPrefs.getString("names", "[\"الحساب الأساسي\"]"));
            java.util.ArrayList<String> options = new java.util.ArrayList<>();
            for (int i = 0; i < names.length(); i++) if (!names.optString(i).equals("الحساب الأساسي")) options.add("حذف: " + names.optString(i));
            if (options.isEmpty()) { Toast.makeText(this, "مفيش حسابات إضافية", Toast.LENGTH_SHORT).show(); return; }
            new AlertDialog.Builder(this).setTitle("إدارة الحسابات").setItems(options.toArray(new String[0]), (d, which) -> {
                String name = options.get(which).substring(5);
                new AlertDialog.Builder(this).setMessage("حذف حساب " + name + " وبياناته من الجهاز؟")
                    .setPositiveButton("حذف", (x, y) -> {
                        try {
                            JSONArray old = new JSONArray(accountPrefs.getString("names", "[]")), kept = new JSONArray();
                            for (int i = 0; i < old.length(); i++) if (!old.optString(i).equals(name)) kept.put(old.optString(i));
                            accountPrefs.edit().putString("names", kept.toString()).apply();
                            getSharedPreferences("wallet_" + name, MODE_PRIVATE).edit().clear().apply();
                            if (profile.equals(name)) switchProfile("الحساب الأساسي");
                        } catch (JSONException ignored) {}
                    }).setNegativeButton("إلغاء", null).show();
            }).show();
        } catch (JSONException ignored) {}
    }

    void switchProfile(String name) {
        profile = name;
        accountPrefs.edit().putString("current", name).apply();
        prefs = getSharedPreferences("wallet_" + name, MODE_PRIVATE);
        start = Double.parseDouble(prefs.getString("start", "3000"));
        try { items = new JSONArray(prefs.getString("items", "[]")); } catch (JSONException e) { items = new JSONArray(); }
        profileLabel.setText("👤 " + profile + "  ·  تغيير الحساب");
        render();
        face.setText("✨");
        face.setScaleX(0.6f); face.setScaleY(0.6f);
        face.animate().scaleX(1f).scaleY(1f).rotationBy(360f).setDuration(600).start();
        message.setText("أهلاً بيك في حساب " + profile);
    }

    void add(int sign) {
        double value = parse(amount.getText().toString());
        if (value <= 0) { react("🤨", "اكتب مبلغ صح الأول", null); return; }
        String title = note.getText().toString().trim();
        if (title.isEmpty()) title = sign > 0 ? "دخل" : "مصروف";
        try { items.put(new JSONObject().put("v", value * sign).put("n", title).put("t", System.currentTimeMillis())); }
        catch (JSONException e) { return; }
        amount.setText("");
        note.setText("");
        save();
        if (sign > 0) react("🤑", pick("الله ينور يا كبير!", "الرزق وصل 🎉", "أيوه كده، زوّد!"), "💵");
        else if (total() < 0) react("💀", "إحنا بقينا بالسالب!", "😭");
        else react("🥲", pick("راحت فين يا فلوس؟", "ماشي، بس خلي بالك", "محفظتك حسّت بيها"), "💸");
    }

    double total() {
        double sum = start;
        for (int i = 0; i < items.length(); i++) sum += items.optJSONObject(i).optDouble("v");
        return sum;
    }

    void render() {
        double in = 0, out = 0;
        list.removeAllViews();
        recordings.removeAllViews();
        java.util.Locale arabic = new java.util.Locale("ar", "EG");
        java.text.SimpleDateFormat dayFormat = new java.text.SimpleDateFormat("EEEE d MMMM yyyy", arabic);
        java.text.SimpleDateFormat hourFormat = new java.text.SimpleDateFormat("h:mm a", arabic);
        String opDay = "", recordDay = "";
        for (int i = items.length() - 1; i >= 0; i--) {
            JSONObject item = items.optJSONObject(i);
            double v = item.optDouble("v");
            if (v > 0) in += v; else out -= v;
            String audio = item.optString("a");
            boolean voice = !audio.isEmpty();
            LinearLayout target = voice ? recordings : list;
            long time = item.optLong("t");
            String day = time == 0 ? "بدون تاريخ" : dayFormat.format(new java.util.Date(time));
            if (!day.equals(voice ? recordDay : opDay)) {
                text(target, "📅 " + day, 18, 0xFFFFD66B);
                if (voice) recordDay = day; else opDay = day;
            }
            String hour = time == 0 ? "" : "\n🕒 " + hourFormat.format(new java.util.Date(time));
            String details = voice ? "▶️ اضغط للاستماع" : "\u200E" + (v > 0 ? "+" : "") + money(v);
            TextView row = text(target, item.optString("n") + "\n" + details + hour, 20, voice ? TEXT : v > 0 ? GREEN : RED);
            row.setBackground(round(CARD));
            row.setPadding(dp(16), dp(16), dp(16), dp(16));
            if (voice) row.setOnClickListener(view -> play(audio));
            final int index = i;
            row.setOnLongClickListener(view -> {
                show(new AlertDialog.Builder(this).setMessage("تمسحها؟")
                    .setPositiveButton("امسح", (d, w) -> {
                        if (player != null) { player.release(); player = null; }
                        if (voice) new java.io.File(audio).delete();
                        items.remove(index);
                        save();
                    })
                    .setNegativeButton("لا", null));
                return true;
            });
        }
        if (list.getChildCount() == 0) text(list, "لسه مفيش عمليات", 20, MUTED);
        if (recordings.getChildCount() == 0) text(recordings, "لسه مفيش تسجيلات", 20, MUTED);
        balance.setText(money(total()) + " ج");
        totals.setText("داخل: " + money(in) + "   |   خارج: " + money(out));
    }

    void save() {
        prefs.edit().putString("items", items.toString()).putString("start", String.valueOf(start)).apply();
        render();
    }

    void editStart() {
        EditText field = new EditText(this);
        field.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        style(field);
        show(new AlertDialog.Builder(this).setTitle("رصيد البداية").setView(field)
            .setPositiveButton("حفظ", (d, w) -> {
                double v = parse(field.getText().toString());
                if (v >= 0) { start = v; save(); }
            }));
    }

    void dictate() {
        if (recorder != null) { react("🎙️", "وقّف التسجيل الأول", null); return; }
        android.content.Intent intent = new android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, "ar-EG");
        try { startActivityForResult(intent, 1); }
        catch (android.content.ActivityNotFoundException e) { react("😕", "الموبايل مفيهوش خدمة كتابة بالصوت", null); }
    }

    @Override
    protected void onActivityResult(int request, int result, android.content.Intent data) {
        super.onActivityResult(request, result, data);
        if (request != 1 || result != RESULT_OK || data == null) return;
        java.util.ArrayList<String> words = data.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS);
        if (words == null || words.isEmpty()) return;
        note.setText(words.get(0));
        java.util.regex.Matcher number = java.util.regex.Pattern.compile("\\p{Nd}+([.٫]\\p{Nd}+)?").matcher(words.get(0));
        if (amount.getText().length() == 0 && number.find()) amount.setText(String.valueOf(parse(number.group())));
    }

    void startRecording() {
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, 2);
            return;
        }
        if (player != null) { player.release(); player = null; }
        voiceFile = new java.io.File(getFilesDir(), "voice_" + System.currentTimeMillis() + ".m4a");
        recorder = new android.media.MediaRecorder();
        try {
            recorder.setAudioSource(android.media.MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC);
            recorder.setAudioSamplingRate(44100);
            recorder.setAudioEncodingBitRate(128000);
            recorder.setAudioChannels(1);
            recorder.setOutputFile(voiceFile.getAbsolutePath());
            recorder.prepare();
            recorder.start();
            recordButton.setText("إيقاف وحفظ ⏹️");
            react("🎙️", "بسجّل…", null);
        } catch (Exception e) {
            recorder.release();
            recorder = null;
            react("😵", "التسجيل مشتغلش", null);
        }
    }

    @Override
    public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        if (request != 2) return;
        if (results.length > 0 && results[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) startRecording();
        else react("🔇", "محتاج إذن المايك عشان أسجّل", null);
    }

    void stopRecording() {
        try {
            recorder.stop();
            String title = note.getText().toString().trim();
            items.put(new JSONObject().put("v", 0).put("n", "🎙️ " + (title.isEmpty() ? "تسجيل صوتي" : title)).put("a", voiceFile.getAbsolutePath()).put("t", System.currentTimeMillis()));
            note.setText("");
            save();
            react("✅", "التسجيل اتحفظ", null);
        } catch (Exception e) {
            voiceFile.delete();
            react("🤨", "التسجيل قصير أوي", null);
        }
        recorder.release();
        recorder = null;
        recordButton.setText("سجّل صوت 🎙️");
    }

    void play(String path) {
        if (recorder != null) return;
        if (player != null) player.release();
        player = new android.media.MediaPlayer();
        try {
            player.setDataSource(path);
            player.prepare();
            if (booster != null) { booster.release(); booster = null; }
            try {
                booster = new android.media.audiofx.LoudnessEnhancer(player.getAudioSessionId());
                booster.setTargetGain(1500);
                booster.setEnabled(true);
            } catch (RuntimeException unsupported) { booster = null; }
            player.start();
        } catch (Exception e) { react("😵", "مقدرتش أشغّل التسجيل", null); }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (recorder != null) stopRecording();
        if (player != null) { player.release(); player = null; }
    }

    void style(EditText field) {
        field.setTextSize(20);
        field.setTextColor(TEXT);
        field.setHintTextColor(MUTED);
        field.setBackground(round(CARD));
        field.setPadding(dp(20), dp(12), dp(20), dp(12));
    }

    void show(AlertDialog.Builder builder) {
        AlertDialog dialog = builder.create();
        dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.InsetDrawable(round(BG), dp(16)));
        dialog.show();
    }

    void react(String emoji, String words, String rain) {
        face.setText(emoji);
        message.setText(words);
        face.setScaleX(0.2f);
        face.setScaleY(0.2f);
        face.setRotation(-180);
        face.animate().scaleX(1).scaleY(1).rotation(0).setDuration(600).start();
        if (rain == null) return;
        for (int i = 0; i < 24; i++) {
            TextView drop = new TextView(this);
            drop.setText(rain);
            drop.setTextSize(28);
            root.addView(drop, new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.LEFT));
            drop.setX(random.nextInt(Math.max(1, root.getWidth() - dp(40))));
            drop.setY(-dp(60));
            drop.animate().translationY(root.getHeight()).rotation(360).setStartDelay(random.nextInt(600))
                .setDuration(1500).withEndAction(() -> root.removeView(drop)).start();
        }
    }

    static double parse(String s) {
        StringBuilder out = new StringBuilder();
        for (char c : s.trim().toCharArray()) {
            if (Character.isDigit(c)) out.append(Character.digit(c, 10));
            else out.append(c == '٫' || c == ',' ? '.' : c);
        }
        try { return Double.parseDouble(out.toString()); }
        catch (NumberFormatException e) { return -1; }
    }

    String money(double v) { return new java.text.DecimalFormat("#,##0.##").format(v); }
    String pick(String... options) { return options[random.nextInt(options.length)]; }
    int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    GradientDrawable round(int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(28));
        return shape;
    }

    LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    TextView text(LinearLayout parent, String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(8), dp(6), dp(8), dp(6));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(6);
        parent.addView(view, params);
        return view;
    }

    EditText input(LinearLayout parent, String hint) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setSingleLine();
        style(field);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(64));
        params.topMargin = dp(10);
        parent.addView(field, params);
        return field;
    }

    Button button(LinearLayout parent, String label, int color, int sign) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(20);
        b.setStateListAnimator(null);
        b.setOnTouchListener((v, e) -> {
            float scale = e.getAction() == android.view.MotionEvent.ACTION_DOWN || e.getAction() == android.view.MotionEvent.ACTION_MOVE ? 0.94f : 1f;
            v.animate().scaleX(scale).scaleY(scale).setDuration(120).start();
            return false;
        });
        b.setTextColor(Color.WHITE);
        b.setBackground(round(color));
        b.setOnClickListener(v -> add(sign));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(72), 1);
        params.setMargins(dp(4), dp(8), dp(4), dp(8));
        parent.addView(b, params);
        return b;
    }
}
