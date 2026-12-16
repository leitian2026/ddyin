package com.danmaku.randcolor;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.method.LinkMovementMethod;
import android.text.util.Linkify;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 第三方抖音链接解析页。
 * 不依赖接口字段名：把 JSON 完整格式化显示，并将其中的 URL 设为可点击链接。
 * 网络请求只由用户点击触发；没有后台任务、定时器或轮询。
 */
public class ParserActivity extends Activity {
    private static final String API = "https://parse.lxin.us.ci/?url=";
    private static final String[] QUALITY_LABELS = {"默认画质", "原画", "1080P", "720P", "540P", "480P"};
    private static final String[] QUALITY_VALUES = {"", "origin", "1080p", "720p", "540p", "480p"};

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private EditText input;
    private Spinner quality;
    private Button parseButton;
    private TextView status;
    private TextView result;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(245, 246, 250));
        getWindow().setNavigationBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(Color.rgb(245, 246, 250));
        page.setPadding(dp(16), dp(12), dp(16), dp(12));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = new TextView(this);
        back.setText("‹");
        back.setTextSize(32);
        back.setTextColor(Color.rgb(35, 45, 70));
        back.setGravity(Gravity.CENTER);
        header.addView(back, new LinearLayout.LayoutParams(dp(44), dp(48)));
        back.setOnClickListener(v -> finish());
        TextView title = new TextView(this);
        title.setText("抖音链接解析");
        title.setTextSize(20);
        title.setTextColor(Color.rgb(25, 28, 38));
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        header.addView(title);
        page.addView(header);

        TextView hint = label("粘贴抖音分享链接，选择画质后点击解析。");
        LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(-1, -2);
        hintLp.topMargin = dp(8);
        page.addView(hint, hintLp);

        input = new EditText(this);
        input.setHint("粘贴抖音视频或图集分享链接");
        input.setTextSize(15);
        input.setTextColor(Color.rgb(25, 28, 38));
        input.setHintTextColor(Color.rgb(125, 130, 142));
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setMinLines(3);
        input.setMaxLines(5);
        input.setPadding(dp(14), dp(12), dp(14), dp(12));
        input.setBackgroundColor(Color.WHITE);
        LinearLayout.LayoutParams inputLp = new LinearLayout.LayoutParams(-1, -2);
        inputLp.topMargin = dp(10);
        page.addView(input, inputLp);

        quality = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, QUALITY_LABELS);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        quality.setAdapter(adapter);
        LinearLayout.LayoutParams qualityLp = new LinearLayout.LayoutParams(-1, dp(48));
        qualityLp.topMargin = dp(8);
        page.addView(quality, qualityLp);

        parseButton = new Button(this);
        parseButton.setText("开始解析");
        LinearLayout.LayoutParams buttonLp = new LinearLayout.LayoutParams(-1, dp(48));
        buttonLp.topMargin = dp(8);
        page.addView(parseButton, buttonLp);
        parseButton.setOnClickListener(v -> parse());

        status = label("解析结果会显示在下方；返回内容按接口原始字段展示。");
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(-1, -2);
        statusLp.topMargin = dp(12);
        page.addView(status, statusLp);

        ScrollView outputScroll = new ScrollView(this);
        outputScroll.setFillViewport(true);
        outputScroll.setBackgroundColor(Color.WHITE);
        result = new TextView(this);
        result.setTextSize(13);
        result.setTextColor(Color.rgb(35, 39, 48));
        result.setTextIsSelectable(true);
        result.setPadding(dp(12), dp(12), dp(12), dp(12));
        result.setText("等待解析");
        outputScroll.addView(result, new ScrollView.LayoutParams(-1, -2));
        LinearLayout.LayoutParams outputLp = new LinearLayout.LayoutParams(-1, 0, 1f);
        outputLp.topMargin = dp(8);
        page.addView(outputScroll, outputLp);

        setContentView(page);
    }

    private void parse() {
        String shareUrl = input.getText().toString().trim();
        if (shareUrl.isEmpty()) {
            input.setError("请先粘贴抖音分享链接");
            return;
        }

        int selected = quality.getSelectedItemPosition();
        String qualityValue = QUALITY_VALUES[Math.max(0, Math.min(selected, QUALITY_VALUES.length - 1))];
        String requestUrl;
        try {
            requestUrl = API + URLEncoder.encode(shareUrl, "UTF-8");
            if (!qualityValue.isEmpty()) {
                requestUrl += "&quality=" + URLEncoder.encode(qualityValue, "UTF-8");
            }
        } catch (Exception e) {
            showResult("生成请求地址失败：" + e.getMessage());
            return;
        }

        final String finalRequestUrl = requestUrl;
        parseButton.setEnabled(false);
        status.setText("正在请求解析接口…");
        result.setText("");
        executor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(finalRequestUrl).openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(30000);
                connection.setRequestProperty("Accept", "application/json");
                connection.setRequestProperty("User-Agent", "dyin/1.45.25");

                int code = connection.getResponseCode();
                InputStream stream = code >= 200 && code < 400
                        ? connection.getInputStream() : connection.getErrorStream();
                String body = stream == null ? "" : readBody(stream);
                String formatted = formatBody(body);
                final String message = "HTTP " + code;
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    status.setText(message);
                    showResult(formatted.isEmpty() ? "接口没有返回内容" : formatted);
                    parseButton.setEnabled(true);
                });
            } catch (Exception e) {
                final String message = "解析请求失败：" + e.getClass().getSimpleName()
                        + (e.getMessage() == null ? "" : " · " + e.getMessage());
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    status.setText("请求失败");
                    showResult(message);
                    parseButton.setEnabled(true);
                });
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private String readBody(InputStream stream) throws Exception {
        StringBuilder body = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                body.append(line).append('\n');
            }
        }
        return body.toString().trim();
    }

    /** 按 JSON 类型格式化；不假设任何业务字段名。非 JSON 响应原样显示。 */
    private String formatBody(String body) {
        if (body == null || body.trim().isEmpty()) return "";
        String trimmed = body.trim();
        try {
            Object value = new JSONTokener(trimmed).nextValue();
            if (value instanceof JSONObject) return ((JSONObject) value).toString(2);
            if (value instanceof JSONArray) return ((JSONArray) value).toString(2);
            return String.valueOf(value);
        } catch (Exception ignored) {
            return body;
        }
    }

    private void showResult(String text) {
        result.setText(text);
        Linkify.addLinks(result, Linkify.WEB_URLS);
        result.setMovementMethod(LinkMovementMethod.getInstance());
    }

    private TextView label(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(13);
        view.setTextColor(Color.rgb(100, 106, 120));
        return view;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
