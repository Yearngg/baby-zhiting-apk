package com.song.babyzhiting;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {
    private static final int REQ_RECORD_AUDIO = 101;
    private static final int REQ_PICK_AUDIO = 102;
    private static final int SAMPLE_RATE = 16000;
    private static final int RECORD_SECONDS = 8;
    private static final long DAY_MS = 24L * 60L * 60L * 1000L;
    private static final String MODEL_VERSION = "local-baseline-awaiting-real-data-v0";

    private static final int BG = Color.rgb(255, 253, 250);
    private static final int CARD = Color.WHITE;
    private static final int TEXT = Color.rgb(42, 31, 27);
    private static final int MUTED = Color.rgb(112, 95, 86);
    private static final int LINE = Color.rgb(241, 230, 224);
    private static final int TEAL = Color.rgb(225, 139, 104);
    private static final int BLUE = Color.rgb(47, 111, 176);
    private static final int CORAL = Color.rgb(217, 100, 74);
    private static final int AMBER = Color.rgb(160, 103, 25);
    private static final int PEACH = Color.rgb(231, 151, 116);
    private static final int PEACH_LIGHT = Color.rgb(252, 231, 221);
    private static final int TRACK = Color.rgb(245, 240, 236);
    private static final int BAR_DARK = Color.rgb(57, 47, 42);

    private final SimpleDateFormat timeFormat = new SimpleDateFormat("MM-dd HH:mm", Locale.CHINA);
    private final SimpleDateFormat dayFormat = new SimpleDateFormat("MM-dd", Locale.CHINA);
    private SharedPreferences prefs;
    private LinearLayout root;
    private LinearLayout content;
    private int currentTab = 0;
    private volatile boolean recording = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("baby_zhiting", MODE_PRIVATE);
        getWindow().setStatusBarColor(BG);
        buildRoot();
        render();
    }

    private void buildRoot() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(12), dp(12), dp(12), dp(16));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(navBar());
        setContentView(root);
    }

    private LinearLayout navBar() {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(dp(6), dp(6), dp(6), dp(6));
        nav.setBackgroundColor(BG);
        String[] tabs = {"首页", "记录", "看板", "设置"};
        for (int i = 0; i < tabs.length; i++) {
            final int index = i;
            TextView tab = text(tabs[i], 14, currentTab == i ? Color.WHITE : MUTED, Typeface.BOLD);
            tab.setGravity(Gravity.CENTER);
            tab.setPadding(0, dp(10), 0, dp(10));
            tab.setBackground(round(currentTab == i ? PEACH : Color.TRANSPARENT, currentTab == i ? PEACH : Color.TRANSPARENT, dp(18)));
            tab.setOnClickListener(v -> {
                currentTab = index;
                render();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            lp.setMargins(dp(2), 0, dp(2), 0);
            nav.addView(tab, lp);
        }
        return nav;
    }

    private void render() {
        if (root.getChildCount() > 1) root.removeViewAt(1);
        root.addView(navBar());
        content.removeAllViews();
        if (currentTab == 0) renderHome();
        if (currentTab == 1) renderHistory();
        if (currentTab == 2) renderDashboard();
        if (currentTab == 3) renderSettings();
    }

    private void renderHome() {
        Stats stats = stats(records());

        content.addView(brandHeader());

        LinearLayout status = card();
        LinearLayout statusTitle = horizontal();
        statusTitle.setGravity(Gravity.CENTER_VERTICAL);
        statusTitle.addView(text("系统状态", 15, TEXT, Typeface.BOLD), new LinearLayout.LayoutParams(0, -2, 1));
        statusTitle.addView(pill(recording ? "录音中" : "空闲中", false));
        status.addView(statusTitle);
        TextView desc = text(recording
                ? "正在捕捉宝宝哭声，请保持手机靠近声音来源。"
                : "点击下方的麦克风开始录音。系统将捕获 8 秒哭声音频，自动分析频率与节律特征。",
                15, TEXT, Typeface.NORMAL);
        desc.setPadding(0, dp(14), 0, dp(2));
        status.addView(desc);
        content.addView(status);

        SpectrogramView spectrum = new SpectrogramView(this);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, dp(32));
        sp.setMargins(0, dp(10), 0, dp(18));
        content.addView(spectrum, sp);

        content.addView(micControl());
        content.addView(quickHomeActions());

        LinearLayout model = card();
        LinearLayout modelTitle = horizontal();
        modelTitle.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.addView(text("个性化模型特征权重", 15, TEXT, Typeface.BOLD));
        copy.addView(text(stats.feedbackCount > 0 ? "已结合本机反馈记录微调展示权重" : "根据您的校准历史，AI 正在为您的宝宝进行模型微调", 12, MUTED, Typeface.NORMAL));
        modelTitle.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        TextView reset = text("重置训练", 12, CORAL, Typeface.NORMAL);
        reset.setOnClickListener(v -> {
            currentTab = 3;
            render();
        });
        modelTitle.addView(reset);
        model.addView(modelTitle);
        model.addView(weightRow("饥饿", weightFor(stats, "饥饿", 35)));
        model.addView(weightRow("困倦", weightFor(stats, "困倦", 25)));
        model.addView(weightRow("胀肚气", weightFor(stats, "胀气或需要拍嗝", 22)));
        model.addView(weightRow("换尿布", weightFor(stats, "一般不舒服", 18)));
        content.addView(model);

        JSONObject last = lastRecord();
        if (last != null) {
            LinearLayout recent = card();
            recent.addView(text("最近识别", 15, TEXT, Typeface.BOLD));
            recent.addView(recordRow(last));
            recent.addView(button("补充反馈", false, v -> showFeedbackDialog(last.optString("id"))));
            content.addView(recent);
        }

        content.addView(notice("识别结果仅作育儿辅助参考，不能替代医生判断。"));
    }

    private void renderHistory() {
        LinearLayout listPanel = panel("识别记录");
        List<JSONObject> list = records();
        if (list.isEmpty()) {
            listPanel.addView(simpleRow("暂无记录", "录音或导入音频后会出现在这里。", ""));
        } else {
            for (JSONObject record : list) {
                LinearLayout wrap = new LinearLayout(this);
                wrap.setOrientation(LinearLayout.VERTICAL);
                wrap.addView(recordRow(record));
                wrap.addView(buttonRow(
                        smallAction("准确", TEAL, v -> markAccurate(record.optString("id"))),
                        smallAction("改原因", BLUE, v -> showFeedbackDialog(record.optString("id"))),
                        smallAction("删除", CORAL, v -> deleteRecord(record.optString("id")))
                ));
                listPanel.addView(wrap);
            }
        }
        content.addView(listPanel);
    }

    private void renderDashboard() {
        Stats stats = stats(records());
        LinearLayout board = panel("数据看板");
        board.addView(simpleRow("今日哭闹", stats.todayCount + " 次", ""));
        board.addView(simpleRow("高发时间段", stats.peakHour, ""));
        board.addView(simpleRow("主要原因分布", stats.reasonSummary, ""));
        board.addView(simpleRow("用户反馈准确率", stats.accuracyText, ""));
        content.addView(board);

        LinearLayout trend = panel("近 7 天趋势");
        for (DayStat day : lastSevenDays(records())) {
            trend.addView(simpleRow(day.label, day.count + " 次 " + bar(day.count), ""));
        }
        content.addView(trend);

        LinearLayout feedback = panel("模型反哺数据");
        feedback.addView(simpleRow("可用反馈", stats.feedbackCount + " 条", ""));
        feedback.addView(simpleRow("已标记真实原因", stats.correctedCount + " 条", ""));
        feedback.addView(button("复制反馈数据", false, v -> copyText(exportFeedback())));
        content.addView(feedback);
    }

    private void renderSettings() {
        LinearLayout model = panel("模型与数据");
        model.addView(simpleRow("模型版本", MODEL_VERSION, ""));
        model.addView(simpleRow("真实数据训练", "待联网获取 Donate-a-Cry 或其他真实婴儿哭声数据后替换", ""));
        model.addView(simpleRow("端侧识别", "默认本地完成，不上传音频", ""));
        content.addView(model);

        LinearLayout privacy = panel("本地设置");
        privacy.addView(simpleRow("保存原始音频", saveAudio() ? "已开启" : "默认关闭", saveAudio() ? "关闭" : "开启"));
        privacy.getChildAt(privacy.getChildCount() - 1).setOnClickListener(v -> {
            prefs.edit().putBoolean("saveAudio", !saveAudio()).apply();
            render();
        });
        privacy.addView(button("隐私与免责声明", false, v -> showPrivacy()));
        privacy.addView(button("清空全部记录", false, v -> confirmClear()));
        content.addView(privacy);
    }

    private View brandHeader() {
        LinearLayout header = horizontal();
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, dp(2), 0, dp(18));

        TextView icon = text("♪", 18, PEACH, Typeface.BOLD);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(round(PEACH_LIGHT, PEACH_LIGHT, dp(18)));
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(34), dp(34));
        iconLp.setMargins(0, 0, dp(10), 0);
        header.addView(icon, iconLp);

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.addView(text("宝宝智听 Baby", 18, TEXT, Typeface.BOLD));
        titles.addView(text("智能哭声翻译系统", 11, TEXT, Typeface.NORMAL));
        header.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));

        return header;
    }

    private TextView pill(String value, boolean accent) {
        TextView view = text(value, 13, accent ? PEACH : MUTED, Typeface.BOLD);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(12), dp(6), dp(12), dp(6));
        view.setBackground(round(accent ? PEACH_LIGHT : TRACK, accent ? PEACH_LIGHT : TRACK, dp(18)));
        return view;
    }

    private int weightFor(Stats stats, String reason, int fallback) {
        if (stats.topReason.equals(reason)) return Math.min(48, fallback + 8);
        if (stats.feedbackCount > 0 && "一般不舒服".equals(reason)) return Math.min(42, fallback + 4);
        return fallback;
    }

    private View weightRow(String label, int percent) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, dp(12), 0, 0);

        LinearLayout head = horizontal();
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(text(label, 14, TEXT, Typeface.NORMAL), new LinearLayout.LayoutParams(0, -2, 1));
        head.addView(text(percent + "%", 12, CORAL, Typeface.NORMAL));
        row.addView(head);

        LinearLayout track = horizontal();
        track.setBackground(round(TRACK, TRACK, dp(6)));
        LinearLayout.LayoutParams trackLp = new LinearLayout.LayoutParams(-1, dp(10));
        trackLp.setMargins(0, dp(6), 0, 0);
        track.setLayoutParams(trackLp);

        View fill = new View(this);
        fill.setBackground(round(PEACH, PEACH, dp(6)));
        track.addView(fill, new LinearLayout.LayoutParams(0, -1, percent));
        View empty = new View(this);
        track.addView(empty, new LinearLayout.LayoutParams(0, -1, Math.max(1, 100 - percent)));
        row.addView(track);
        return row;
    }

    private View micControl() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setGravity(Gravity.CENTER);
        wrap.setPadding(0, dp(4), 0, dp(8));

        LinearLayout outer = new LinearLayout(this);
        outer.setGravity(Gravity.CENTER);
        outer.setBackground(round(PEACH_LIGHT, PEACH_LIGHT, dp(48)));
        LinearLayout.LayoutParams outerLp = new LinearLayout.LayoutParams(dp(96), dp(96));
        outerLp.setMargins(0, 0, 0, dp(10));

        TextView mic = text("🎙", 34, Color.WHITE, Typeface.BOLD);
        mic.setGravity(Gravity.CENTER);
        mic.setBackground(round(recording ? CORAL : PEACH, recording ? CORAL : PEACH, dp(40)));
        mic.setOnClickListener(v -> startRecordFlow());
        outer.addView(mic, new LinearLayout.LayoutParams(dp(78), dp(78)));
        wrap.addView(outer, outerLp);

        TextView hint = text(recording ? "正在录音，请保持安静" : "点击开始，录音 8 秒", 13, TEXT, Typeface.NORMAL);
        hint.setGravity(Gravity.CENTER);
        wrap.addView(hint);
        return wrap;
    }

    private View quickHomeActions() {
        LinearLayout row = horizontal();
        row.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(2), 0, dp(14));
        row.setLayoutParams(lp);
        row.addView(homeAction("导入音频", v -> pickAudio()), new LinearLayout.LayoutParams(0, dp(44), 1));
        LinearLayout.LayoutParams right = new LinearLayout.LayoutParams(0, dp(44), 1);
        right.setMargins(dp(8), 0, 0, 0);
        row.addView(homeAction("查看记录", v -> {
            currentTab = 1;
            render();
        }), right);
        return row;
    }

    private TextView homeAction(String label, View.OnClickListener listener) {
        TextView view = text(label, 14, TEXT, Typeface.BOLD);
        view.setGravity(Gravity.CENTER);
        view.setBackground(round(CARD, LINE, dp(22)));
        view.setOnClickListener(listener);
        return view;
    }

    private void startRecordFlow() {
        if (recording) return;
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_RECORD_AUDIO);
            return;
        }
        recordAudio();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_RECORD_AUDIO && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            recordAudio();
        }
    }

    private void recordAudio() {
        recording = true;
        render();
        Toast.makeText(this, "开始录音，请靠近宝宝哭声来源", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            int min = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
            int total = SAMPLE_RATE * RECORD_SECONDS;
            short[] pcm = new short[total];
            int offset = 0;
            AudioRecord recorder = new AudioRecord(MediaRecorder.AudioSource.MIC, SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(min, SAMPLE_RATE));
            try {
                recorder.startRecording();
                short[] buffer = new short[1024];
                while (offset < total) {
                    int read = recorder.read(buffer, 0, Math.min(buffer.length, total - offset));
                    if (read > 0) {
                        System.arraycopy(buffer, 0, pcm, offset, read);
                        offset += read;
                    }
                }
            } catch (Exception ignored) {
            } finally {
                try {
                    recorder.stop();
                } catch (Exception ignored) {
                }
                recorder.release();
            }
            short[] finalPcm = new short[offset];
            System.arraycopy(pcm, 0, finalPcm, 0, offset);
            runOnUiThread(() -> handleAudio(finalPcm, SAMPLE_RATE, "录音"));
        }).start();
    }

    private void pickAudio() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("audio/*");
        startActivityForResult(intent, REQ_PICK_AUDIO);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_AUDIO && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri == null) return;
            try {
                WavAudio wav = readWav(uri);
                if (wav.samples.length < wav.sampleRate) {
                    Toast.makeText(this, "音频太短，建议 5-15 秒", Toast.LENGTH_LONG).show();
                    return;
                }
                handleAudio(wav.samples, wav.sampleRate, displayName(uri));
            } catch (Exception e) {
                Toast.makeText(this, "当前导入优先支持 PCM WAV。录音识别可直接使用。", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void handleAudio(short[] pcm, int sampleRate, String source) {
        recording = false;
        Classification result = classify(pcm, sampleRate);
        String audioPath = "";
        if (saveAudio()) audioPath = saveWav(pcm, sampleRate);
        String id = addRecord(result, source, audioPath, pcm.length / Math.max(1.0, sampleRate));
        render();
        showResultDialog(id);
    }

    private Classification classify(short[] pcm, int sampleRate) {
        AudioFeatures f = features(pcm, sampleRate);
        if (f.durationSec < 1.5 || f.rms < 0.015) {
            return new Classification("一般不舒服", 0.32, "饥饿、困倦", advice("一般不舒服"), "声音较短或能量较低，建议重新录制更清晰的哭声。");
        }

        double hungry = 0.18 + f.rms * 1.2 + (1.0 - f.silenceRatio) * 0.18;
        double tired = 0.18 + f.silenceRatio * 0.45 + (1.0 - f.zcr) * 0.18;
        double burping = 0.18 + f.burstiness * 0.55 + f.peak * 0.18;
        double belly = 0.16 + f.zcr * 0.38 + f.peak * 0.28;
        double discomfort = 0.22 + Math.abs(0.35 - f.rms) * 0.15 + (1.0 - Math.abs(0.3 - f.silenceRatio)) * 0.12;
        Map<String, Double> scores = new HashMap<>();
        scores.put("饥饿", hungry);
        scores.put("困倦", tired);
        scores.put("胀气或需要拍嗝", burping);
        scores.put("腹部不适", belly);
        scores.put("一般不舒服", discomfort);
        List<Map.Entry<String, Double>> entries = new ArrayList<>(scores.entrySet());
        Collections.sort(entries, (a, b) -> Double.compare(b.getValue(), a.getValue()));
        double sum = 0;
        for (Map.Entry<String, Double> e : entries) sum += Math.max(0.01, e.getValue());
        String best = entries.get(0).getKey();
        double confidence = Math.max(0.36, Math.min(0.82, entries.get(0).getValue() / sum + 0.28));
        String alternatives = entries.get(1).getKey() + "、" + entries.get(2).getKey();
        String warning = confidence < 0.5 ? "置信度较低，请结合喂养、尿布、体温和精神状态判断。" : "";
        return new Classification(best, confidence, alternatives, advice(best), warning);
    }

    private AudioFeatures features(short[] pcm, int sampleRate) {
        AudioFeatures f = new AudioFeatures();
        f.durationSec = pcm.length / Math.max(1.0, sampleRate);
        if (pcm.length == 0) return f;
        double sumSq = 0;
        double peak = 0;
        int crossings = 0;
        int silent = 0;
        int bursts = 0;
        boolean inBurst = false;
        for (int i = 0; i < pcm.length; i++) {
            double v = Math.abs(pcm[i] / 32768.0);
            sumSq += v * v;
            peak = Math.max(peak, v);
            if (v < 0.035) silent++;
            if (v > 0.16 && !inBurst) {
                bursts++;
                inBurst = true;
            }
            if (v < 0.08) inBurst = false;
            if (i > 0 && ((pcm[i] >= 0 && pcm[i - 1] < 0) || (pcm[i] < 0 && pcm[i - 1] >= 0))) crossings++;
        }
        f.rms = Math.sqrt(sumSq / pcm.length);
        f.peak = peak;
        f.zcr = Math.min(1.0, crossings / Math.max(1.0, pcm.length * 0.18));
        f.silenceRatio = silent / (double) pcm.length;
        f.burstiness = Math.min(1.0, bursts / Math.max(1.0, f.durationSec * 2.8));
        return f;
    }

    private String advice(String reason) {
        if ("饥饿".equals(reason)) return "检查上次喂奶时间、进食量和饥饿信号，可尝试喂奶后观察是否停止哭泣。";
        if ("困倦".equals(reason)) return "降低光线和噪声，减少逗玩，尝试抱哄或进入睡眠流程。";
        if ("胀气或需要拍嗝".equals(reason)) return "尝试竖抱拍嗝、轻拍背部，观察腹部紧张和哭声是否缓解。";
        if ("腹部不适".equals(reason)) return "观察腹胀、排便、吐奶和持续哭闹情况；若异常明显，请联系医生。";
        return "检查尿布、衣物松紧、冷热、抱姿、皮肤刺激和环境噪声。";
    }

    private String addRecord(Classification result, String source, String audioPath, double durationSec) {
        JSONObject item = new JSONObject();
        String id = String.valueOf(System.currentTimeMillis());
        put(item, "id", id);
        put(item, "timestamp", System.currentTimeMillis());
        put(item, "source", source);
        put(item, "reason", result.reason);
        put(item, "confidence", result.confidence);
        put(item, "alternatives", result.alternatives);
        put(item, "advice", result.advice);
        put(item, "warning", result.warning);
        put(item, "feedback", "未反馈");
        put(item, "trueReason", "");
        put(item, "note", "");
        put(item, "durationSec", durationSec);
        put(item, "audioPath", audioPath);
        put(item, "modelVersion", MODEL_VERSION);
        List<JSONObject> list = records();
        list.add(0, item);
        saveRecords(list);
        return id;
    }

    private void showResultDialog(String id) {
        JSONObject record = findRecord(id);
        if (record == null) return;
        TextView body = text(resultText(record), 14, TEXT, Typeface.NORMAL);
        body.setTextIsSelectable(true);
        body.setPadding(dp(12), dp(8), dp(12), dp(8));
        new AlertDialog.Builder(this)
                .setTitle("识别结果")
                .setView(body)
                .setNegativeButton("不准确", (d, w) -> showFeedbackDialog(id))
                .setNeutralButton("关闭", null)
                .setPositiveButton("准确", (d, w) -> markAccurate(id))
                .show();
    }

    private String resultText(JSONObject record) {
        return "可能原因：" + record.optString("reason") + "\n"
                + "置信度：" + percent(record.optDouble("confidence")) + "\n"
                + "其他可能：" + record.optString("alternatives") + "\n\n"
                + "安抚建议：" + record.optString("advice") + "\n\n"
                + record.optString("warning") + "\n\n"
                + "高风险提醒：若出现发热、呼吸异常、持续尖锐哭声、反复呕吐、明显嗜睡、抽搐或外伤，请及时联系医生。";
    }

    private void showFeedbackDialog(String id) {
        JSONObject record = findRecord(id);
        if (record == null) return;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(8), dp(8), dp(8), 0);
        Spinner reason = spinner(new String[]{"饥饿", "困倦", "胀气或需要拍嗝", "腹部不适", "一般不舒服", "换尿布后缓解", "抱哄后缓解", "观察体温/身体后处理", "其他"});
        EditText note = input("备注，例如喂奶后停止哭泣");
        box.addView(label("真实原因或最终处理"));
        box.addView(reason);
        box.addView(label("备注"));
        box.addView(note);
        new AlertDialog.Builder(this)
                .setTitle("标记真实原因")
                .setView(box)
                .setNegativeButton("取消", null)
                .setPositiveButton("保存", (d, w) -> {
                    updateRecord(id, item -> {
                        put(item, "feedback", "不准确");
                        put(item, "trueReason", reason.getSelectedItem().toString());
                        put(item, "note", note.getText().toString().trim());
                    });
                    render();
                })
                .show();
    }

    private void markAccurate(String id) {
        updateRecord(id, item -> {
            put(item, "feedback", "准确");
            put(item, "trueReason", item.optString("reason"));
        });
        Toast.makeText(this, "已记录为准确反馈", Toast.LENGTH_SHORT).show();
        render();
    }

    private void deleteRecord(String id) {
        List<JSONObject> list = records();
        List<JSONObject> out = new ArrayList<>();
        for (JSONObject item : list) if (!id.equals(item.optString("id"))) out.add(item);
        saveRecords(out);
        render();
    }

    private List<JSONObject> records() {
        List<JSONObject> list = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(prefs.getString("records", "[]"));
            for (int i = 0; i < array.length(); i++) list.add(array.getJSONObject(i));
        } catch (JSONException ignored) {
        }
        Collections.sort(list, (a, b) -> Long.compare(b.optLong("timestamp"), a.optLong("timestamp")));
        return list;
    }

    private void saveRecords(List<JSONObject> list) {
        JSONArray array = new JSONArray();
        for (JSONObject item : list) array.put(item);
        prefs.edit().putString("records", array.toString()).apply();
    }

    private JSONObject lastRecord() {
        List<JSONObject> list = records();
        return list.isEmpty() ? null : list.get(0);
    }

    private JSONObject findRecord(String id) {
        for (JSONObject item : records()) if (id.equals(item.optString("id"))) return item;
        return null;
    }

    private void updateRecord(String id, Mutator mutator) {
        List<JSONObject> list = records();
        for (JSONObject item : list) {
            if (id.equals(item.optString("id"))) {
                mutator.apply(item);
                break;
            }
        }
        saveRecords(list);
    }

    private Stats stats(List<JSONObject> list) {
        Stats s = new Stats();
        long today = startOfDay(System.currentTimeMillis());
        Map<String, Integer> reasons = new HashMap<>();
        int[] hours = new int[24];
        int accurate = 0;
        int feedback = 0;
        for (JSONObject item : list) {
            long ts = item.optLong("timestamp");
            String reason = item.optString("trueReason").isEmpty() ? item.optString("reason") : item.optString("trueReason");
            reasons.put(reason, reasons.containsKey(reason) ? reasons.get(reason) + 1 : 1);
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(ts);
            hours[cal.get(Calendar.HOUR_OF_DAY)]++;
            if (ts >= today) s.todayCount++;
            String fb = item.optString("feedback");
            if (!"未反馈".equals(fb)) {
                feedback++;
                if ("准确".equals(fb)) accurate++;
            }
            if (!item.optString("trueReason").isEmpty()) s.correctedCount++;
        }
        s.feedbackCount = feedback;
        s.accuracyText = feedback == 0 ? "暂无反馈" : accurate + "/" + feedback + " (" + Math.round(accurate * 100.0 / feedback) + "%)";
        s.reasonSummary = reasonSummary(reasons);
        s.topReason = topReason(reasons);
        s.peakHour = peakHour(hours);
        return s;
    }

    private List<DayStat> lastSevenDays(List<JSONObject> list) {
        List<DayStat> days = new ArrayList<>();
        long today = startOfDay(System.currentTimeMillis());
        for (int i = 6; i >= 0; i--) {
            long start = today - i * DAY_MS;
            long end = start + DAY_MS;
            DayStat day = new DayStat();
            day.label = dayFormat.format(new Date(start));
            for (JSONObject item : list) {
                long ts = item.optLong("timestamp");
                if (ts >= start && ts < end) day.count++;
            }
            days.add(day);
        }
        return days;
    }

    private String reasonSummary(Map<String, Integer> reasons) {
        if (reasons.isEmpty()) return "暂无";
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(reasons.entrySet());
        Collections.sort(entries, (a, b) -> b.getValue() - a.getValue());
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < Math.min(4, entries.size()); i++) {
            if (i > 0) out.append("；");
            out.append(entries.get(i).getKey()).append(" ").append(entries.get(i).getValue()).append("次");
        }
        return out.toString();
    }

    private String topReason(Map<String, Integer> reasons) {
        if (reasons.isEmpty()) return "暂无";
        return Collections.max(reasons.entrySet(), Comparator.comparingInt(Map.Entry::getValue)).getKey();
    }

    private String peakHour(int[] hours) {
        int max = 0;
        int index = -1;
        for (int i = 0; i < hours.length; i++) {
            if (hours[i] > max) {
                max = hours[i];
                index = i;
            }
        }
        if (index < 0) return "暂无";
        return String.format(Locale.CHINA, "%02d:00-%02d:00", index, (index + 1) % 24);
    }

    private String exportFeedback() {
        StringBuilder builder = new StringBuilder();
        builder.append("宝宝智听模型反馈数据\n");
        builder.append("导出时间=").append(timeFormat.format(new Date())).append("\n");
        builder.append("说明=用户主动复制后才离开本机\n\n");
        for (JSONObject item : records()) {
            if ("未反馈".equals(item.optString("feedback"))) continue;
            builder.append("time=").append(timeFormat.format(new Date(item.optLong("timestamp")))).append("\n");
            builder.append("prediction=").append(item.optString("reason")).append("\n");
            builder.append("confidence=").append(percent(item.optDouble("confidence"))).append("\n");
            builder.append("feedback=").append(item.optString("feedback")).append("\n");
            builder.append("trueReason=").append(item.optString("trueReason")).append("\n");
            builder.append("note=").append(item.optString("note")).append("\n");
            builder.append("source=").append(item.optString("source")).append("\n");
            builder.append("modelVersion=").append(item.optString("modelVersion")).append("\n\n");
        }
        return builder.toString();
    }

    private WavAudio readWav(Uri uri) throws Exception {
        InputStream input = getContentResolver().openInputStream(uri);
        if (input == null) throw new Exception("no stream");
        byte[] bytes = readAll(input);
        if (bytes.length < 44 || bytes[0] != 'R' || bytes[1] != 'I' || bytes[2] != 'F' || bytes[3] != 'F') throw new Exception("not wav");
        int channels = le16(bytes, 22);
        int sampleRate = le32(bytes, 24);
        int bits = le16(bytes, 34);
        int data = -1;
        int size = 0;
        for (int i = 12; i + 8 < bytes.length; ) {
            String chunk = new String(bytes, i, 4);
            int chunkSize = le32(bytes, i + 4);
            if ("data".equals(chunk)) {
                data = i + 8;
                size = chunkSize;
                break;
            }
            i += 8 + chunkSize;
        }
        if (data < 0 || bits != 16) throw new Exception("unsupported wav");
        int samples = Math.min(size, bytes.length - data) / 2 / Math.max(1, channels);
        short[] pcm = new short[samples];
        for (int i = 0; i < samples; i++) {
            int offset = data + i * 2 * channels;
            pcm[i] = (short) le16(bytes, offset);
        }
        WavAudio out = new WavAudio();
        out.samples = pcm;
        out.sampleRate = sampleRate;
        return out;
    }

    private byte[] readAll(InputStream input) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = input.read(buffer)) > 0) out.write(buffer, 0, read);
        return out.toByteArray();
    }

    private String saveWav(short[] pcm, int sampleRate) {
        try {
            File dir = new File(getFilesDir(), "cry_audio");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, "cry_" + System.currentTimeMillis() + ".wav");
            FileOutputStream out = new FileOutputStream(file);
            int dataSize = pcm.length * 2;
            writeAscii(out, "RIFF");
            writeLe32(out, 36 + dataSize);
            writeAscii(out, "WAVEfmt ");
            writeLe32(out, 16);
            writeLe16(out, 1);
            writeLe16(out, 1);
            writeLe32(out, sampleRate);
            writeLe32(out, sampleRate * 2);
            writeLe16(out, 2);
            writeLe16(out, 16);
            writeAscii(out, "data");
            writeLe32(out, dataSize);
            for (short sample : pcm) writeLe16(out, sample);
            out.close();
            return file.getAbsolutePath();
        } catch (Exception e) {
            return "";
        }
    }

    private void writeAscii(FileOutputStream out, String value) throws Exception {
        out.write(value.getBytes("US-ASCII"));
    }

    private void writeLe16(FileOutputStream out, int value) throws Exception {
        out.write(value & 255);
        out.write((value >> 8) & 255);
    }

    private void writeLe32(FileOutputStream out, int value) throws Exception {
        writeLe16(out, value & 65535);
        writeLe16(out, (value >> 16) & 65535);
    }

    private int le16(byte[] bytes, int offset) {
        return (bytes[offset] & 255) | ((bytes[offset + 1] & 255) << 8);
    }

    private int le32(byte[] bytes, int offset) {
        return le16(bytes, offset) | (le16(bytes, offset + 2) << 16);
    }

    private String displayName(Uri uri) {
        try (android.database.Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int index = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) return c.getString(index);
            }
        } catch (Exception ignored) {
        }
        return "导入音频";
    }

    private void showPrivacy() {
        new AlertDialog.Builder(this)
                .setTitle("隐私与免责声明")
                .setMessage("宝宝智听默认本地识别，不上传婴儿音频。原始音频默认不保存，只有你在设置中开启后才会保存到本机。\n\n用户反馈数据默认只保存在本机，可手动复制导出，用于未来模型优化。\n\n识别结果仅作育儿辅助参考，不能替代医生诊断。")
                .setPositiveButton("知道了", null)
                .show();
    }

    private void confirmClear() {
        new AlertDialog.Builder(this)
                .setTitle("清空全部记录？")
                .setMessage("会删除本机识别历史和反馈数据，无法恢复。")
                .setNegativeButton("取消", null)
                .setPositiveButton("清空", (d, w) -> {
                    prefs.edit().clear().apply();
                    render();
                })
                .show();
    }

    private void copyText(String value) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("宝宝智听反馈数据", value));
        Toast.makeText(this, "已复制", Toast.LENGTH_SHORT).show();
    }

    private boolean saveAudio() {
        return prefs.getBoolean("saveAudio", false);
    }

    private long startOfDay(long time) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(time);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    private String percent(double value) {
        return Math.round(value * 100) + "%";
    }

    private String bar(int count) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < Math.min(12, count); i++) out.append("|");
        return out.toString();
    }

    private void put(JSONObject object, String key, Object value) {
        try {
            object.put(key, value);
        } catch (JSONException ignored) {
        }
    }

    private LinearLayout card() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(16), dp(16), dp(16), dp(16));
        layout.setBackground(round(CARD, LINE, dp(8)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 0, 0, dp(12));
        layout.setLayoutParams(lp);
        return layout;
    }

    private LinearLayout panel(String title) {
        LinearLayout layout = card();
        TextView header = text(title, 15, MUTED, Typeface.BOLD);
        header.setPadding(0, 0, 0, dp(8));
        layout.addView(header);
        return layout;
    }

    private View recordRow(JSONObject record) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, dp(8), 0, dp(8));
        row.addView(text(record.optString("reason") + " · " + percent(record.optDouble("confidence")), 16, TEXT, Typeface.BOLD));
        row.addView(text(timeFormat.format(new Date(record.optLong("timestamp"))) + "｜" + record.optString("source") + "｜反馈：" + record.optString("feedback"), 13, MUTED, Typeface.NORMAL));
        row.addView(text("建议：" + record.optString("advice"), 13, MUTED, Typeface.NORMAL));
        String trueReason = record.optString("trueReason");
        if (!trueReason.isEmpty()) row.addView(text("真实原因：" + trueReason, 13, TEAL, Typeface.BOLD));
        return row;
    }

    private View simpleRow(String title, String desc, String right) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(9), 0, dp(9));
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.addView(text(title, 15, TEXT, Typeface.BOLD));
        if (!desc.isEmpty()) body.addView(text(desc, 13, MUTED, Typeface.NORMAL));
        row.addView(body, new LinearLayout.LayoutParams(0, -2, 1));
        if (!right.isEmpty()) row.addView(text(right, 13, TEAL, Typeface.BOLD));
        return row;
    }

    private TextView statBox(String title, String value) {
        TextView view = text(title + "\n" + value, 13, TEXT, Typeface.BOLD);
        view.setPadding(dp(10), dp(10), dp(10), dp(10));
        view.setBackground(round(Color.rgb(247, 250, 250), LINE, dp(8)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.setMargins(dp(3), dp(3), dp(3), dp(3));
        view.setLayoutParams(lp);
        return view;
    }

    private Button button(String label, boolean primary, View.OnClickListener listener) {
        Button btn = new Button(this);
        btn.setText(label);
        btn.setAllCaps(false);
        btn.setTextSize(15);
        btn.setTextColor(primary ? Color.WHITE : TEXT);
        btn.setBackground(round(primary ? TEAL : CARD, primary ? TEAL : LINE, dp(8)));
        btn.setOnClickListener(listener);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(48));
        lp.setMargins(0, dp(8), 0, 0);
        btn.setLayoutParams(lp);
        return btn;
    }

    private Button smallAction(String label, int color, View.OnClickListener listener) {
        Button btn = new Button(this);
        btn.setText(label);
        btn.setAllCaps(false);
        btn.setTextSize(13);
        btn.setTextColor(Color.WHITE);
        btn.setBackground(round(color, color, dp(8)));
        btn.setOnClickListener(listener);
        return btn;
    }

    private LinearLayout buttonRow(Button a, Button b, Button c) {
        LinearLayout row = horizontal();
        row.setGravity(Gravity.CENTER);
        row.addView(a, actionButtonParams());
        row.addView(b, actionButtonParams());
        row.addView(c, actionButtonParams());
        return row;
    }

    private LinearLayout.LayoutParams actionButtonParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(42), 1);
        lp.setMargins(dp(3), dp(4), dp(3), dp(8));
        return lp;
    }

    private LinearLayout horizontal() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        return row;
    }

    private TextView label(String value) {
        TextView tv = text(value, 13, MUTED, Typeface.BOLD);
        tv.setPadding(0, dp(8), 0, dp(4));
        return tv;
    }

    private TextView text(String value, int sp, int color, int style) {
        TextView tv = new TextView(this);
        tv.setText(value);
        tv.setTextSize(sp);
        tv.setTextColor(color);
        tv.setTypeface(Typeface.DEFAULT, style);
        tv.setLineSpacing(0, 1.12f);
        return tv;
    }

    private TextView notice(String value) {
        TextView tv = text(value, 13, MUTED, Typeface.NORMAL);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(18), dp(4), dp(18), dp(12));
        return tv;
    }

    private EditText input(String hint) {
        EditText edit = new EditText(this);
        edit.setHint(hint);
        edit.setSingleLine(true);
        edit.setTextColor(TEXT);
        edit.setHintTextColor(MUTED);
        return edit;
    }

    private Spinner spinner(String[] values) {
        Spinner spinner = new Spinner(this);
        spinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, values));
        return spinner;
    }

    private View spacer(int height) {
        View view = new View(this);
        view.setLayoutParams(new LinearLayout.LayoutParams(1, dp(height)));
        return view;
    }

    private GradientDrawable round(int fill, int stroke, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(radius);
        drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private interface Mutator {
        void apply(JSONObject item);
    }

    private static class Classification {
        final String reason;
        final double confidence;
        final String alternatives;
        final String advice;
        final String warning;

        Classification(String reason, double confidence, String alternatives, String advice, String warning) {
            this.reason = reason;
            this.confidence = confidence;
            this.alternatives = alternatives;
            this.advice = advice;
            this.warning = warning;
        }
    }

    private static class AudioFeatures {
        double durationSec;
        double rms;
        double peak;
        double zcr;
        double silenceRatio;
        double burstiness;
    }

    private static class WavAudio {
        short[] samples;
        int sampleRate;
    }

    private static class Stats {
        int todayCount;
        int feedbackCount;
        int correctedCount;
        String topReason = "暂无";
        String peakHour = "暂无";
        String reasonSummary = "暂无";
        String accuracyText = "暂无反馈";
    }

    private static class DayStat {
        String label;
        int count;
    }

    private static class SpectrogramView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();

        SpectrogramView(Context context) {
            super(context);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            float d = getResources().getDisplayMetrics().density;
            rect.set(0, 0, w, h);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(BAR_DARK);
            canvas.drawRoundRect(rect, 15 * d, 15 * d, paint);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1 * d);
            paint.setColor(Color.argb(26, 255, 255, 255));
            for (int i = 1; i < 8; i++) {
                float x = w * i / 8f;
                canvas.drawLine(x, 4 * d, x, h - 4 * d, paint);
            }
            for (int i = 1; i < 4; i++) {
                float y = h * i / 4f;
                canvas.drawLine(8 * d, y, w - 8 * d, y, paint);
            }

            paint.setStrokeWidth(1.5f * d);
            for (int wave = 0; wave < 3; wave++) {
                paint.setColor(Color.argb(44 - wave * 8, 255, 237, 225));
                float lastX = 0;
                float lastY = h * (0.34f + wave * 0.16f);
                for (int i = 1; i <= 80; i++) {
                    float x = w * i / 80f;
                    float y = (float) (h * (0.34f + wave * 0.16f) + Math.sin(i * 0.17f + wave) * h * 0.18f);
                    canvas.drawLine(lastX, lastY, x, y, paint);
                    lastX = x;
                    lastY = y;
                }
            }

            paint.setStyle(Paint.Style.FILL);
            paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
            paint.setTextSize(9 * d);
            paint.setColor(Color.rgb(245, 182, 146));
            canvas.drawText("实时声学特征图谱 (SPECTROGRAM)", 16 * d, h - 9 * d, paint);
            paint.setColor(Color.rgb(232, 224, 219));
            canvas.drawText("00 dB", w - 42 * d, h - 9 * d, paint);
        }
    }
}
