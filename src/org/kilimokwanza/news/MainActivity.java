package org.kilimokwanza.news;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.Html;
import android.text.method.LinkMovementMethod;
import android.view.View;
import android.widget.*;
import org.json.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final String API = "https://kilimokwanza.org/wp-json/wp/v2/";
    private static final int GREEN = 0xff18382d, PAPER = 0xfff8f6ef, INK = 0xff26362e;
    private final ExecutorService network = Executors.newSingleThreadExecutor();
    private final Map<Integer, String> categories = new LinkedHashMap<>();
    private LinearLayout root, body;
    private ScrollView scroll;
    private int generation, category, page;
    private int article;
    private String search = "";
    private JSONArray posts = new JSONArray();
    private static final int PAGE_SIZE = 20;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        showFeed(true);
        network.execute(() -> {
            try {
                JSONArray result = new JSONArray(fetch("categories?hide_empty=true&per_page=50&orderby=count&order=desc&_fields=id,name"));
                runOnUiThread(() -> {
                    if (isDestroyed()) return;
                    categories.put(0, "All stories");
                    for (int i = 0; i < result.length(); i++) {
                        JSONObject categoryData = result.optJSONObject(i);
                        if (categoryData != null) categories.put(categoryData.optInt("id"), plain(categoryData.optString("name")));
                    }
                });
            } catch (Exception ignored) { /* News and search remain available. */ }
        });
    }

    private void frame(String subtitle) {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(PAPER);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(root);
        LinearLayout masthead = new LinearLayout(this);
        masthead.setOrientation(LinearLayout.VERTICAL);
        masthead.setPadding(dp(20), dp(15), dp(20), dp(15));
        masthead.setBackgroundColor(GREEN);
        TextView brand = text("Kilimo Kwanza", 29, true);
        brand.setTextColor(0xfffff8e9);
        masthead.addView(brand);
        TextView strap = text(subtitle, 14, false);
        strap.setTextColor(0xfff5cf77);
        masthead.addView(strap);
        root.addView(masthead);
        scroll = new ScrollView(this);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(20), dp(10), dp(20), dp(24));
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    private void showFeed(boolean refresh) {
        article = 0;
        generation++;
        frame(search.isEmpty() ? category == 0 ? "African agriculture and food systems" :
            categories.getOrDefault(category, "News") : "Search results");
        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(controls, 1);
        action(controls, "Search", this::searchDialog);
        action(controls, "Sections", this::sectionDialog);
        action(controls, "Refresh", () -> showFeed(true));
        if (refresh) {
            page = 0;
            posts = new JSONArray();
            loadPage();
        } else renderFeed(true);
    }

    private void searchDialog() {
        EditText field = new EditText(this);
        field.setSingleLine(true);
        field.setHint("Search stories");
        field.setText(search);
        new android.app.AlertDialog.Builder(this).setTitle("Search Kilimo Kwanza").setView(field)
            .setPositiveButton("Search", (d, n) -> { search = field.getText().toString().trim(); category = 0; showFeed(true); })
            .setNegativeButton("Cancel", null).show();
    }

    private void sectionDialog() {
        if (categories.isEmpty()) {
            new android.app.AlertDialog.Builder(this).setMessage("Sections are unavailable. You can still read the latest stories or search.")
                .setPositiveButton("OK", null).show();
            return;
        }
        Integer[] keys = categories.keySet().toArray(new Integer[0]);
        new android.app.AlertDialog.Builder(this).setTitle("Sections")
            .setItems(categories.values().toArray(new String[0]), (d, index) -> {
                category = keys[index]; search = ""; showFeed(true);
            }).show();
    }

    private void loadPage() {
        final int request = ++generation, nextPage = page + 1;
        final String filters = (search.isEmpty() ? "" : "&search=" + Uri.encode(search)) +
            (category == 0 ? "" : "&categories=" + category);
        TextView loading = text("Loading stories…", 16, false);
        body.addView(loading);
        network.execute(() -> {
            try {
                JSONArray result = new JSONArray(fetch("posts?per_page=" + PAGE_SIZE + "&page=" + nextPage
                    + "&_fields=id,date,title,excerpt" + filters));
                display(request, () -> {
                    for (int i = 0; i < result.length(); i++) posts.put(result.optJSONObject(i));
                    page = nextPage;
                    renderFeed(result.length() == PAGE_SIZE);
                });
            } catch (EndOfFeed done) { display(request, () -> renderFeed(false)); }
            catch (Exception failed) {
                display(request, () -> { loading.setText("Could not load stories. Check your connection."); action(body, "Try again", () -> showFeed(true)); });
            }
        });
    }

    private void renderFeed(boolean hasMore) {
        int position = scroll.getScrollY();
        body.removeAllViews();
        if (posts.length() == 0) body.addView(text("No stories found.", 18, false));
        for (int i = 0; i < posts.length(); i++) {
            JSONObject post = posts.optJSONObject(i);
            if (post == null) continue;
            String title = plain(rendered(post, "title"));
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(0, dp(12), 0, dp(16));
            card.setClickable(true);
            card.setFocusable(true);
            android.util.TypedValue selectable = new android.util.TypedValue();
            getTheme().resolveAttribute(android.R.attr.selectableItemBackground, selectable, true);
            card.setBackgroundResource(selectable.resourceId);
            card.setOnClickListener(v -> openArticle(post.optInt("id"), title));
            card.addView(text(date(post), 13, false));
            card.addView(text(title, 23, true));
            card.addView(text(plain(rendered(post, "excerpt")), 15, false));
            body.addView(card);
            View divider = new View(this);
            divider.setBackgroundColor(0xffdeddd0);
            body.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));
        }
        if (hasMore) {
            Button more = action(body, "Load more", () -> {});
            more.setOnClickListener(v -> { more.setEnabled(false); loadPage(); });
        }
        scroll.post(() -> scroll.scrollTo(0, position));
    }

    private void openArticle(int id, String title) {
        article = id;
        final int request = ++generation;
        frame("Article");
        action(body, "Back to stories", () -> showFeed(false));
        body.addView(text(title, 30, true));
        TextView reading = text("Loading article…", 17, false);
        body.addView(reading);
        network.execute(() -> {
            try {
                JSONObject post = new JSONObject(fetch("posts/" + id + "?_fields=id,date,title,content,link"));
                display(request, () -> {
                    String link = post.optString("link");
                    reading.setText(date(post));
                    TextView copy = text("", 18, false);
                    copy.setLineSpacing(dp(4), 1);
                    copy.setText(Html.fromHtml(rendered(post, "content"), Html.FROM_HTML_MODE_COMPACT, name -> {
                        android.graphics.drawable.Drawable icon = getDrawable(android.R.drawable.ic_menu_gallery);
                        if (icon != null) icon.setBounds(0, 0, dp(20), dp(20));
                        return icon;
                    }, null));
                    copy.setMovementMethod(LinkMovementMethod.getInstance());
                    body.addView(copy);
                    action(body, "Open original with photos and video", () -> openLink(link));
                    action(body, "Share article", () -> {
                        Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, title + "\n" + link);
                        startActivity(Intent.createChooser(send, "Share article"));
                    });
                });
            } catch (Exception failed) {
                display(request, () -> { reading.setText("Could not load this article."); action(body, "Try again", () -> openArticle(id, title)); });
            }
        });
    }

    private void openLink(String link) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link))); }
        catch (android.content.ActivityNotFoundException e) { Toast.makeText(this, "No browser is available", Toast.LENGTH_SHORT).show(); }
    }

    private void display(int request, Runnable change) {
        runOnUiThread(() -> { if (!isDestroyed() && request == generation) change.run(); });
    }

    private static final class EndOfFeed extends IOException {}

    private static String fetch(String path) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(API + path).openConnection();
        connection.setConnectTimeout(12000);
        connection.setReadTimeout(15000);
        connection.setRequestProperty("Accept", "application/json");
        try {
            int status = connection.getResponseCode();
            if (status == 400 && path.contains("&page=") && !path.contains("&page=1&")) {
                try (InputStream error = connection.getErrorStream()) {
                    if (error != null && new String(readError(error), StandardCharsets.UTF_8).contains("rest_post_invalid_page_number")) throw new EndOfFeed();
                }
            }
            if (status != 200) throw new IOException("HTTP " + status);
            try (InputStream in = connection.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    if (out.size() + read > 8_000_000) throw new IOException("Response too large");
                    out.write(buffer, 0, read);
                }
                return out.toString("UTF-8");
            }
        } finally { connection.disconnect(); }
    }

    private static byte[] readError(InputStream source) throws IOException {
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[1024];
            int count;
            while (bytes.size() < 8192 && (count = source.read(buffer)) != -1) bytes.write(buffer, 0, count);
            return bytes.toByteArray();
        }
    }

    private static String rendered(JSONObject post, String field) {
        JSONObject value = post.optJSONObject(field);
        return value == null ? "" : value.optString("rendered");
    }

    private static String plain(String html) {
        return Html.fromHtml(html, Html.FROM_HTML_MODE_COMPACT).toString().trim();
    }

    private static String date(JSONObject post) {
        try {
            return java.time.LocalDateTime.parse(post.optString("date"))
                .format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH));
        } catch (java.time.DateTimeException e) { return ""; }
    }

    private Button action(LinearLayout area, String label, Runnable run) {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(label);
        button.setTextColor(GREEN);
        button.setOnClickListener(v -> run.run());
        area.addView(button);
        return button;
    }

    private TextView text(String value, int size, boolean heading) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextColor(INK);
        text.setTextSize(size);
        if (heading) text.setTypeface(Typeface.create("serif", Typeface.BOLD));
        return text;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override public void onBackPressed() {
        if (article != 0) showFeed(false);
        else if (!search.isEmpty() || category != 0) { search = ""; category = 0; showFeed(true); }
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        network.shutdownNow();
        super.onDestroy();
    }
}
