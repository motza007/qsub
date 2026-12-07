package com.pmdeveloper.qsub;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import com.pmdeveloper.qsub.SubCanvasViews.Aurora3DBackdropView;
import com.pmdeveloper.qsub.SubCanvasViews.StyledSubtitleOverlayView;
import com.pmdeveloper.qsub.SubtitleModels.SubtitleCue;
import com.pmdeveloper.qsub.SubtitleModels.SubtitlePosition;
import com.pmdeveloper.qsub.SubtitleModels.SubtitleProject;
import com.pmdeveloper.qsub.SubtitleModels.SubtitleStyle;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * QSub — Offline Thai & English AI Auto Subtitle Studio (True 3D Borderless Liquid Glass UI).
 */
public class MainActivity extends Activity implements ProEntitlementManager.Listener {
    private static final int REQ_PICK_MEDIA = 1001;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();

    private OpenThaiSubEngine subEngine;
    private SubtitleRepository repo;
    private ProEntitlementManager billing;
    private AdMobRewardedManager adMob;

    private SubtitleProject currentProject;
    private List<SubtitleProject> savedProjects = new ArrayList<>();
    private int activeTab = 0; // 0 = Cues, 1 = Style, 2 = Export
    private volatile boolean busy = false;
    private boolean isPlaying = false;
    private long playheadMs = 0L;

    private FrameLayout rootFrame;
    private LinearLayout mainColumn;
    private VideoView videoView;
    private StyledSubtitleOverlayView overlayView;
    private TextView emptyPreviewHint;
    private ImageView playPauseIcon;
    private SeekBar seekBar;
    private TextView timeLabel;
    private TextView statusText;
    private ProgressBar progressBar;
    private LinearLayout tabStrip;
    private FrameLayout tabContentHolder;
    private TextView creditsPill;
    private TextView generateBtnText;
    private LinearLayout cuesListContainer;

    private final Runnable playbackTicker = new Runnable() {
        @Override
        public void run() {
            if (videoView != null && currentProject != null && !currentProject.mediaUri.isEmpty()) {
                try {
                    if (videoView.isPlaying()) {
                        isPlaying = true;
                        playheadMs = videoView.getCurrentPosition();
                        updatePlaybackUi();
                        mainHandler.postDelayed(this, 80L);
                        return;
                    }
                } catch (Throwable ignored) {}
            }
            isPlaying = false;
            updatePlayIcon();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
        }

        subEngine = new OpenThaiSubEngine(this);
        repo = new SubtitleRepository(this);
        billing = new ProEntitlementManager(this, this);
        adMob = new AdMobRewardedManager(this);

        savedProjects = repo.loadAll();
        currentProject = savedProjects.isEmpty() ? new SubtitleProject() : savedProjects.get(0);

        rootFrame = new FrameLayout(this);
        setContentView(rootFrame);
        buildUi();
        handleIncomingIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingIntent(intent);
    }

    private void handleIncomingIntent(Intent intent) {
        if (intent == null) return;
        if (Intent.ACTION_SEND.equals(intent.getAction())) {
            Uri uri = intent.getParcelableExtra(Intent.EXTRA_STREAM);
            if (uri != null) {
                loadPickedUri(uri);
            }
        }
    }

    private boolean isPro() {
        return ProEntitlementManager.isPro(this);
    }

    private void applySystemBarTheme(boolean light) {
        Window w = getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 23) {
            int flags = w.getDecorView().getSystemUiVisibility();
            if (light) flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            else flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            w.getDecorView().setSystemUiVisibility(flags);
        }
    }

    private void buildUi() {
        boolean light = SubTheme.isLight(this);
        applySystemBarTheme(light);
        rootFrame.removeAllViews();

        Aurora3DBackdropView backdrop = new Aurora3DBackdropView(this, light);
        rootFrame.addView(backdrop, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        mainColumn = new LinearLayout(this);
        mainColumn.setOrientation(LinearLayout.VERTICAL);
        mainColumn.setClipChildren(false);
        mainColumn.setClipToPadding(false);
        final int basePadH = dp(14);
        mainColumn.setPadding(basePadH, dp(36), basePadH, dp(16));
        mainColumn.setOnApplyWindowInsetsListener((v, insets) -> {
            int top = insets.getSystemWindowInsetTop();
            int bot = insets.getSystemWindowInsetBottom();
            v.setPadding(basePadH, Math.max(dp(12), top + dp(8)), basePadH, Math.max(dp(12), bot + dp(10)));
            return insets;
        });
        rootFrame.addView(mainColumn, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        mainColumn.addView(buildTopHeader(light));
        mainColumn.addView(buildHeroVideoCard(light));
        mainColumn.addView(buildSegmentedTabs(light));

        tabContentHolder = new FrameLayout(this);
        LinearLayout.LayoutParams holderLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        holderLp.topMargin = dp(8);
        mainColumn.addView(tabContentHolder, holderLp);

        renderActiveTab();
        bindProjectToPreview();
    }

    private View buildTopHeader(boolean light) {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        barLp.bottomMargin = dp(10);
        bar.setLayoutParams(barLp);

        ImageView logo = new ImageView(this);
        int logoRes = getResources().getIdentifier("ic_app_logo_3d", "drawable", getPackageName());
        if (logoRes != 0) logo.setImageResource(logoRes);
        else logo.setImageResource(R.drawable.ic_play);
        logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        logo.setClipToOutline(true);
        logo.setOutlineProvider(roundedOutline(10));
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(dp(36), dp(36));
        logoLp.rightMargin = dp(10);
        bar.addView(logo, logoLp);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView tvTitle = new TextView(this);
        tvTitle.setText("QSub");
        tvTitle.setTextSize(19f);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);
        tvTitle.setTextColor(SubTheme.textPrimary(light));
        titleCol.addView(tvTitle);

        TextView tvSub = new TextView(this);
        tvSub.setText(subEngine.isModelReady() ? AppLang.t(this, "AI Ready") : AppLang.t(this, "Setup AI"));
        tvSub.setTextSize(11f);
        tvSub.setTextColor(subEngine.isModelReady() ? SubTheme.ACCENT_MINT : SubTheme.coral(light));
        tvSub.setTypeface(Typeface.DEFAULT_BOLD);
        titleCol.addView(tvSub);
        bar.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        creditsPill = new TextView(this);
        creditsPill.setPadding(dp(12), dp(7), dp(12), dp(7));
        creditsPill.setTextSize(11.5f);
        creditsPill.setTypeface(Typeface.DEFAULT_BOLD);
        creditsPill.setOnClickListener(v -> showPaywallOrRewardDialog());
        SubTheme.attachPressScale(creditsPill);
        updateCreditsPill(light);
        LinearLayout.LayoutParams pillLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pillLp.rightMargin = dp(8);
        bar.addView(creditsPill, pillLp);

        FrameLayout menuBtn = new FrameLayout(this);
        menuBtn.setBackground(SubTheme.mutedPill(this, 16, light));
        SubTheme.applyButtonDepth(menuBtn, false, light);
        SubTheme.attachPressScale(menuBtn);
        menuBtn.setContentDescription(AppLang.t(this, "Menu"));
        ImageView menuIv = new ImageView(this);
        menuIv.setImageResource(R.drawable.ic_menu);
        menuIv.setColorFilter(SubTheme.textPrimary(light), PorterDuff.Mode.SRC_IN);
        FrameLayout.LayoutParams mivLp = new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER);
        menuBtn.addView(menuIv, mivLp);
        menuBtn.setOnClickListener(v -> showMenuDialog());
        bar.addView(menuBtn, new LinearLayout.LayoutParams(dp(44), dp(44)));
        return bar;
    }

    private void updateCreditsPill(boolean light) {
        if (creditsPill == null) return;
        if (isPro()) {
            creditsPill.setText(AppLang.t(this, "PRO"));
            creditsPill.setTextColor(Color.WHITE);
            creditsPill.setBackground(SubTheme.luminousPill(this, 18));
            SubTheme.applyButtonDepth(creditsPill, true, light);
        } else {
            int left = DailyQuotaManager.getRemaining(this, false);
            creditsPill.setText(AppLang.tf(this, "Free: %d left today", left));
            creditsPill.setTextColor(SubTheme.textPrimary(light));
            creditsPill.setBackground(SubTheme.mutedPill(this, 18, light));
            SubTheme.applyButtonDepth(creditsPill, false, light);
        }
    }

    private View buildHeroVideoCard(boolean light) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setClipChildren(false);
        card.setClipToPadding(false);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));
        SubTheme.applyGlassDepth(card, 24, light, 12);
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.bottomMargin = dp(10);
        card.setLayoutParams(cardLp);

        FrameLayout stage = new FrameLayout(this);
        stage.setBackgroundColor(Color.parseColor("#130E1F"));
        stage.setClipToOutline(true);
        stage.setOutlineProvider(roundedOutline(18));
        LinearLayout.LayoutParams stageLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(192));
        card.addView(stage, stageLp);

        videoView = new VideoView(this);
        videoView.setOnPreparedListener(mp -> {
            long dur = Math.max(1000L, mp.getDuration());
            if (currentProject != null) currentProject.durationMs = dur;
            seekBar.setMax((int) dur);
            try { videoView.seekTo((int) Math.max(50L, playheadMs)); } catch (Throwable ignored) {}
            updatePlaybackUi();
        });
        videoView.setOnCompletionListener(mp -> {
            isPlaying = false;
            playheadMs = 0L;
            updatePlayIcon();
        });
        videoView.setOnErrorListener((mp, what, extra) -> true);
        stage.addView(videoView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER));

        overlayView = new StyledSubtitleOverlayView(this);
        stage.addView(overlayView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        emptyPreviewHint = new TextView(this);
        emptyPreviewHint.setText(AppLang.t(this, "Tap Pick Video or Audio to start offline captions"));
        emptyPreviewHint.setTextColor(Color.parseColor("#DDD6FE"));
        emptyPreviewHint.setTextSize(13f);
        emptyPreviewHint.setGravity(Gravity.CENTER);
        emptyPreviewHint.setPadding(dp(20), dp(12), dp(20), dp(12));
        stage.addView(emptyPreviewHint, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        // Playback transport row
        LinearLayout playRow = new LinearLayout(this);
        playRow.setOrientation(LinearLayout.HORIZONTAL);
        playRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams prLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        prLp.topMargin = dp(8);
        card.addView(playRow, prLp);

        FrameLayout ppBtn = new FrameLayout(this);
        ppBtn.setBackground(SubTheme.mutedPill(this, 18, light));
        SubTheme.applyButtonDepth(ppBtn, false, light);
        SubTheme.attachPressScale(ppBtn);
        playPauseIcon = new ImageView(this);
        playPauseIcon.setImageResource(R.drawable.ic_play);
        playPauseIcon.setColorFilter(SubTheme.primary(light), PorterDuff.Mode.SRC_IN);
        ppBtn.addView(playPauseIcon, new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        ppBtn.setOnClickListener(v -> togglePlayback());
        LinearLayout.LayoutParams ppLp = new LinearLayout.LayoutParams(dp(38), dp(38));
        ppLp.rightMargin = dp(8);
        playRow.addView(ppBtn, ppLp);

        seekBar = new SeekBar(this);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (fromUser) {
                    playheadMs = progress;
                    try { videoView.seekTo(progress); } catch (Throwable ignored) {}
                    updatePlaybackUi();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        playRow.addView(seekBar, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        timeLabel = new TextView(this);
        timeLabel.setText("00:00");
        timeLabel.setTextSize(11.5f);
        timeLabel.setTextColor(SubTheme.textMuted(light));
        timeLabel.setTypeface(Typeface.MONOSPACE);
        playRow.addView(timeLabel);

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setVisibility(View.GONE);
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(5));
        pbLp.topMargin = dp(6);
        card.addView(progressBar, pbLp);

        statusText = new TextView(this);
        statusText.setTextSize(12f);
        statusText.setTextColor(SubTheme.textMuted(light));
        statusText.setSingleLine(true);
        statusText.setEllipsize(TextUtils.TruncateAt.END);
        statusText.setVisibility(View.GONE);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stLp.topMargin = dp(4);
        card.addView(statusText, stLp);

        // Two primary 3D borderless floating buttons
        LinearLayout ctaRow = new LinearLayout(this);
        ctaRow.setOrientation(LinearLayout.HORIZONTAL);
        ctaRow.setClipChildren(false);
        ctaRow.setClipToPadding(false);
        LinearLayout.LayoutParams ctaLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ctaLp.topMargin = dp(10);
        card.addView(ctaRow, ctaLp);

        LinearLayout pickBtn = createPopupPillButton(
                AppLang.t(this, "Pick Video / Audio"), R.drawable.ic_play, false, light);
        pickBtn.setOnClickListener(v -> launchMediaPicker());
        LinearLayout.LayoutParams pickLp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        pickLp.rightMargin = dp(8);
        ctaRow.addView(pickBtn, pickLp);

        LinearLayout genBtn = createPopupPillButton(
                AppLang.t(this, (currentProject != null && !currentProject.cues.isEmpty()) ? "Re-Generate" : "Auto Subtitle"),
                R.drawable.ic_text, true, light);
        generateBtnText = (TextView) genBtn.getChildAt(1);
        genBtn.setOnClickListener(v -> startAutoSubtitlePipeline());
        ctaRow.addView(genBtn, new LinearLayout.LayoutParams(0, dp(48), 1f));

        return card;
    }

    private LinearLayout createPopupPillButton(String label, int iconRes, boolean primary, boolean light) {
        LinearLayout btn = new LinearLayout(this);
        btn.setOrientation(LinearLayout.HORIZONTAL);
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dp(12), dp(8), dp(12), dp(8));
        btn.setBackground(primary ? SubTheme.luminousPill(this, 22) : SubTheme.mutedPill(this, 22, light));
        SubTheme.applyButtonDepth(btn, primary, light);
        SubTheme.attachPressScale(btn);

        ImageView iv = new ImageView(this);
        iv.setImageResource(iconRes);
        int tint = primary ? Color.WHITE : SubTheme.primary(light);
        iv.setColorFilter(tint, PorterDuff.Mode.SRC_IN);
        LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(dp(18), dp(18));
        ivLp.rightMargin = dp(7);
        btn.addView(iv, ivLp);

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(13f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(primary ? Color.WHITE : SubTheme.textPrimary(light));
        tv.setSingleLine(true);
        btn.addView(tv);
        return btn;
    }

    private View buildSegmentedTabs(boolean light) {
        tabStrip = new LinearLayout(this);
        tabStrip.setOrientation(LinearLayout.HORIZONTAL);
        tabStrip.setClipChildren(false);
        tabStrip.setClipToPadding(false);
        tabStrip.setPadding(dp(4), dp(4), dp(4), dp(4));
        SubTheme.applyGlassDepth(tabStrip, 22, light, 8);

        String[] labels = new String[]{
                AppLang.t(this, "Cues"),
                AppLang.t(this, "Style"),
                AppLang.t(this, "Export")
        };
        for (int i = 0; i < labels.length; i++) {
            final int tabIdx = i;
            TextView tv = new TextView(this);
            tv.setText(labels[i]);
            tv.setGravity(Gravity.CENTER);
            tv.setTextSize(13f);
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            tv.setPadding(dp(8), dp(10), dp(8), dp(10));
            boolean active = (activeTab == tabIdx);
            if (active) {
                tv.setBackground(SubTheme.luminousPill(this, 18));
                tv.setTextColor(Color.WHITE);
                SubTheme.applyButtonDepth(tv, true, light);
            } else {
                tv.setBackground(null);
                tv.setTextColor(SubTheme.textMuted(light));
                tv.setElevation(0f);
            }
            SubTheme.attachPressScale(tv);
            tv.setOnClickListener(v -> {
                if (activeTab != tabIdx) {
                    activeTab = tabIdx;
                    updateTabVisuals(light);
                    renderActiveTab();
                }
            });
            tabStrip.addView(tv, new LinearLayout.LayoutParams(0, dp(42), 1f));
        }
        return tabStrip;
    }

    private void updateTabVisuals(boolean light) {
        if (tabStrip == null) return;
        for (int i = 0; i < tabStrip.getChildCount(); i++) {
            TextView tv = (TextView) tabStrip.getChildAt(i);
            boolean active = (i == activeTab);
            if (active) {
                tv.setBackground(SubTheme.luminousPill(this, 18));
                tv.setTextColor(Color.WHITE);
                SubTheme.applyButtonDepth(tv, true, light);
            } else {
                tv.setBackground(null);
                tv.setTextColor(SubTheme.textMuted(light));
                tv.setElevation(0f);
            }
        }
    }

    private void renderActiveTab() {
        boolean light = SubTheme.isLight(this);
        tabContentHolder.removeAllViews();
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setClipChildren(false);
        sv.setClipToPadding(false);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setClipChildren(false);
        body.setClipToPadding(false);
        body.setPadding(0, dp(2), 0, dp(12));
        sv.addView(body, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        tabContentHolder.addView(sv, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        if (activeTab == 0) renderCuesTab(body, light);
        else if (activeTab == 1) renderStyleTab(body, light);
        else renderExportTab(body, light);
    }

    private void renderCuesTab(LinearLayout body, boolean light) {
        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        topRow.setPadding(dp(4), dp(2), dp(4), dp(8));

        TextView countTv = new TextView(this);
        int cnt = currentProject != null ? currentProject.cues.size() : 0;
        countTv.setText(currentProject.title + " (" + cnt + ")");
        countTv.setTextSize(12.5f);
        countTv.setTypeface(Typeface.DEFAULT_BOLD);
        countTv.setTextColor(SubTheme.textMuted(light));
        countTv.setSingleLine(true);
        countTv.setEllipsize(TextUtils.TruncateAt.END);
        topRow.addView(countTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout addBtn = createPopupPillButton(AppLang.t(this, "Add Cue"), R.drawable.ic_plus, false, light);
        addBtn.setOnClickListener(v -> addBlankCue());
        topRow.addView(addBtn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)));
        body.addView(topRow);

        cuesListContainer = new LinearLayout(this);
        cuesListContainer.setOrientation(LinearLayout.VERTICAL);
        cuesListContainer.setClipChildren(false);
        cuesListContainer.setClipToPadding(false);
        body.addView(cuesListContainer);

        if (currentProject.cues.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(AppLang.t(this, "No cues yet. Pick a video/audio and tap Auto Subtitle."));
            empty.setTextSize(13f);
            empty.setTextColor(SubTheme.textMuted(light));
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(20), dp(28), dp(20), dp(28));
            SubTheme.applyGlassDepth(empty, 22, light, 8);
            cuesListContainer.addView(empty);
            return;
        }

        for (int i = 0; i < currentProject.cues.size(); i++) {
            final int idx = i;
            final SubtitleCue cue = currentProject.cues.get(i);
            boolean activeCue = (playheadMs >= cue.startMs && playheadMs <= cue.endMs);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(10), dp(10), dp(10));
            if (activeCue) {
                row.setBackground(SubTheme.luminousPill(this, 22));
                SubTheme.applyButtonDepth(row, true, light);
            } else {
                SubTheme.applyGlassDepth(row, 22, light, 8);
            }
            SubTheme.attachPressScale(row);
            row.setOnClickListener(v -> seekToCue(cue));

            LinearLayout txtCol = new LinearLayout(this);
            txtCol.setOrientation(LinearLayout.VERTICAL);
            TextView tsTv = new TextView(this);
            tsTv.setText(formatShortMs(cue.startMs) + " - " + formatShortMs(cue.endMs));
            tsTv.setTextSize(11f);
            tsTv.setTypeface(Typeface.MONOSPACE);
            tsTv.setTextColor(activeCue ? Color.WHITE : SubTheme.coral(light));
            txtCol.addView(tsTv);

            TextView lineTv = new TextView(this);
            lineTv.setText(cue.text);
            lineTv.setTextSize(14f);
            lineTv.setLineSpacing(dp(3), 1.08f);
            lineTv.setTextColor(activeCue ? Color.WHITE : SubTheme.textPrimary(light));
            txtCol.addView(lineTv);
            row.addView(txtCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            FrameLayout editBtn = new FrameLayout(this);
            editBtn.setBackground(SubTheme.mutedPill(this, 16, light));
            SubTheme.applyButtonDepth(editBtn, false, light);
            SubTheme.attachPressScale(editBtn);
            ImageView eiv = new ImageView(this);
            eiv.setImageResource(R.drawable.ic_edit);
            eiv.setColorFilter(SubTheme.primary(light), PorterDuff.Mode.SRC_IN);
            editBtn.addView(eiv, new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
            editBtn.setOnClickListener(v -> showEditCueDialog(idx));
            LinearLayout.LayoutParams eLp = new LinearLayout.LayoutParams(dp(40), dp(40));
            eLp.leftMargin = dp(8);
            row.addView(editBtn, eLp);

            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rLp.bottomMargin = dp(8);
            cuesListContainer.addView(row, rLp);
        }
    }

    private void renderStyleTab(LinearLayout body, boolean light) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        SubTheme.applyGlassDepth(card, 22, light, 8);
        body.addView(card);

        addSectionTitle(card, AppLang.t(this, "Subtitle Style Preset"), light);
        LinearLayout r1 = new LinearLayout(this);
        r1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout r2 = new LinearLayout(this);
        r2.setOrientation(LinearLayout.HORIZONTAL);
        SubtitleStyle[] styles = SubtitleStyle.values();
        for (int i = 0; i < styles.length; i++) {
            final SubtitleStyle st = styles[i];
            boolean sel = currentProject.style == st;
            TextView chip = makeChoiceChip(AppLang.isThai(this) ? st.labelTh : st.labelEn, sel, light);
            chip.setOnClickListener(v -> {
                currentProject.style = st;
                repo.upsert(currentProject);
                updatePlaybackUi();
                renderActiveTab();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(42), 1f);
            lp.rightMargin = dp(6);
            if (i < 3) r1.addView(chip, lp);
            else r2.addView(chip, lp);
        }
        card.addView(r1, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams r2Lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        r2Lp.topMargin = dp(6);
        card.addView(r2, r2Lp);

        addSectionTitle(card, AppLang.t(this, "Position") + " & " + AppLang.t(this, "Size"), light);
        LinearLayout posRow = new LinearLayout(this);
        posRow.setOrientation(LinearLayout.HORIZONTAL);
        for (SubtitlePosition pos : SubtitlePosition.values()) {
            final SubtitlePosition p = pos;
            TextView chip = makeChoiceChip(AppLang.isThai(this) ? p.labelTh : p.labelEn, currentProject.position == p, light);
            chip.setOnClickListener(v -> {
                currentProject.position = p;
                repo.upsert(currentProject);
                updatePlaybackUi();
                renderActiveTab();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(40), 1f);
            lp.rightMargin = dp(6);
            posRow.addView(chip, lp);
        }
        card.addView(posRow);

        LinearLayout sizeRow = new LinearLayout(this);
        sizeRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams srLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        srLp.topMargin = dp(6);
        int[] szVals = { 15, 18, 22 };
        String[] szNames = { AppLang.t(this, "Small"), AppLang.t(this, "Medium"), AppLang.t(this, "Large") };
        for (int i = 0; i < szVals.length; i++) {
            final int sz = szVals[i];
            TextView chip = makeChoiceChip(szNames[i], currentProject.fontSizeSp == sz, light);
            chip.setOnClickListener(v -> {
                currentProject.fontSizeSp = sz;
                repo.upsert(currentProject);
                updatePlaybackUi();
                renderActiveTab();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(40), 1f);
            lp.rightMargin = dp(6);
            sizeRow.addView(chip, lp);
        }
        card.addView(sizeRow, srLp);

        addSectionTitle(card, AppLang.t(this, "Max Chars / Cue"), light);
        LinearLayout mcRow = new LinearLayout(this);
        mcRow.setOrientation(LinearLayout.HORIZONTAL);
        int[] mcVals = { 22, 34, 52 };
        String[] mcLabels = { AppLang.t(this, "22 (Reels)"), AppLang.t(this, "34 (Balanced)"), AppLang.t(this, "52 (Wide)") };
        for (int i = 0; i < mcVals.length; i++) {
            final int mc = mcVals[i];
            TextView chip = makeChoiceChip(mcLabels[i], currentProject.maxCharsPerLine == mc, light);
            chip.setOnClickListener(v -> {
                currentProject.maxCharsPerLine = mc;
                repo.upsert(currentProject);
                renderActiveTab();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(40), 1f);
            lp.rightMargin = dp(6);
            mcRow.addView(chip, lp);
        }
        card.addView(mcRow);

        TextView fillerToggle = makeChoiceChip(
                AppLang.t(this, "Clean Fillers (uh / um / เอ่อ)"), currentProject.cleanFillers, light);
        LinearLayout.LayoutParams ftLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44));
        ftLp.topMargin = dp(10);
        fillerToggle.setOnClickListener(v -> {
            currentProject.cleanFillers = !currentProject.cleanFillers;
            repo.upsert(currentProject);
            renderActiveTab();
        });
        card.addView(fillerToggle, ftLp);
    }

    private void renderExportTab(LinearLayout body, boolean light) {
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        body.addView(grid);

        addExportRow(grid, light,
                AppLang.t(this, "Save .SRT (Downloads)"), R.drawable.ic_save, () -> exportTextToDownloads("srt"),
                AppLang.t(this, "Save .ASS (Styled)"), R.drawable.ic_save, () -> exportTextToDownloads("ass"));
        addExportRow(grid, light,
                AppLang.t(this, "Save .VTT (Web / YouTube)"), R.drawable.ic_doc, () -> exportTextToDownloads("vtt"),
                AppLang.t(this, "Share .SRT to CapCut / Apps"), R.drawable.ic_share, this::shareSrtIntent);
        addExportRow(grid, light,
                AppLang.t(this, "Save Styled Frame PNG"), R.drawable.ic_photo, this::exportCurrentFramePng,
                AppLang.t(this, "Copy Full Script"), R.drawable.ic_text, this::copyScriptToClipboard);

        TextView hdr = new TextView(this);
        hdr.setText(AppLang.t(this, "Saved Projects"));
        hdr.setTextSize(12.5f);
        hdr.setTypeface(Typeface.DEFAULT_BOLD);
        hdr.setTextColor(SubTheme.textMuted(light));
        hdr.setPadding(dp(4), dp(10), dp(4), dp(6));
        body.addView(hdr);

        if (savedProjects.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(AppLang.t(this, "No saved projects yet"));
            empty.setTextSize(12.5f);
            empty.setTextColor(SubTheme.textMuted(light));
            empty.setPadding(dp(8), dp(8), dp(8), dp(8));
            body.addView(empty);
            return;
        }
        for (SubtitleProject proj : savedProjects) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(10), dp(12), dp(10));
            SubTheme.applyGlassDepth(row, 18, light, 6);
            SubTheme.attachPressScale(row);
            row.setOnClickListener(v -> {
                currentProject = proj;
                playheadMs = 0L;
                activeTab = 0;
                updateTabVisuals(light);
                bindProjectToPreview();
                renderActiveTab();
            });

            TextView tv = new TextView(this);
            tv.setText(proj.title + "  •  " + proj.cues.size() + " " + AppLang.t(this, "Cues"));
            tv.setTextSize(13f);
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            tv.setTextColor(SubTheme.textPrimary(light));
            row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            ImageView delIv = new ImageView(this);
            delIv.setImageResource(R.drawable.ic_close);
            delIv.setColorFilter(SubTheme.textMuted(light), PorterDuff.Mode.SRC_IN);
            delIv.setPadding(dp(8), dp(6), dp(4), dp(6));
            delIv.setOnClickListener(v -> {
                repo.deleteById(proj.id);
                savedProjects = repo.loadAll();
                if (currentProject.id.equals(proj.id)) {
                    currentProject = savedProjects.isEmpty() ? new SubtitleProject() : savedProjects.get(0);
                    bindProjectToPreview();
                }
                renderActiveTab();
            });
            row.addView(delIv, new LinearLayout.LayoutParams(dp(34), dp(34)));

            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rLp.bottomMargin = dp(6);
            body.addView(row, rLp);
        }
    }

    private void addExportRow(
            LinearLayout parent, boolean light,
            String t1, int ic1, Runnable r1,
            String t2, int ic2, Runnable r2) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setClipChildren(false);
        row.setClipToPadding(false);
        LinearLayout b1 = createPopupPillButton(t1, ic1, false, light);
        b1.setOnClickListener(v -> r1.run());
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, dp(50), 1f);
        l1.rightMargin = dp(8);
        row.addView(b1, l1);

        LinearLayout b2 = createPopupPillButton(t2, ic2, false, light);
        b2.setOnClickListener(v -> r2.run());
        row.addView(b2, new LinearLayout.LayoutParams(0, dp(50), 1f));

        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rLp.bottomMargin = dp(8);
        parent.addView(row, rLp);
    }

    private TextView makeChoiceChip(String text, boolean selected, boolean light) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(12f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(dp(8), dp(6), dp(8), dp(6));
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        if (selected) {
            tv.setBackground(SubTheme.luminousPill(this, 16));
            tv.setTextColor(Color.WHITE);
            SubTheme.applyButtonDepth(tv, true, light);
        } else {
            tv.setBackground(SubTheme.mutedPill(this, 16, light));
            tv.setTextColor(SubTheme.textPrimary(light));
            SubTheme.applyButtonDepth(tv, false, light);
        }
        SubTheme.attachPressScale(tv);
        return tv;
    }

    private void addSectionTitle(LinearLayout parent, String title, boolean light) {
        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextSize(12f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(SubTheme.textMuted(light));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        lp.bottomMargin = dp(6);
        parent.addView(tv, lp);
    }

    private void bindProjectToPreview() {
        if (currentProject == null || currentProject.mediaUri == null || currentProject.mediaUri.isEmpty()) {
            emptyPreviewHint.setVisibility(View.VISIBLE);
            try { videoView.stopPlayback(); } catch (Throwable ignored) {}
            overlayView.updateCaption("", SubtitleStyle.TIKTOK_POP, SubtitlePosition.BOTTOM, 18);
            updatePlaybackUi();
            return;
        }
        emptyPreviewHint.setVisibility(View.GONE);
        try {
            Uri uri = Uri.parse(currentProject.mediaUri);
            videoView.setVideoURI(uri);
        } catch (Throwable ignored) {
            emptyPreviewHint.setVisibility(View.VISIBLE);
        }
        updatePlaybackUi();
    }

    private void togglePlayback() {
        if (currentProject == null || currentProject.mediaUri.isEmpty()) {
            launchMediaPicker();
            return;
        }
        try {
            if (videoView.isPlaying()) {
                videoView.pause();
                isPlaying = false;
                mainHandler.removeCallbacks(playbackTicker);
            } else {
                videoView.start();
                isPlaying = true;
                mainHandler.post(playbackTicker);
            }
        } catch (Throwable ignored) {}
        updatePlayIcon();
    }

    private void seekToCue(SubtitleCue cue) {
        if (cue == null) return;
        playheadMs = cue.startMs + 50L;
        if (!currentProject.mediaUri.isEmpty()) {
            try { videoView.seekTo((int) playheadMs); } catch (Throwable ignored) {}
        }
        updatePlaybackUi();
    }

    private void updatePlayIcon() {
        if (playPauseIcon != null) {
            playPauseIcon.setImageResource(isPlaying ? R.drawable.ic_pause : R.drawable.ic_play);
        }
    }

    private void updatePlaybackUi() {
        updatePlayIcon();
        if (seekBar != null) {
            long dur = Math.max(currentProject != null ? currentProject.durationMs : 0L, 1000L);
            if (seekBar.getMax() != (int) dur) seekBar.setMax((int) dur);
            seekBar.setProgress((int) Math.min(dur, playheadMs));
        }
        if (timeLabel != null) {
            timeLabel.setText(formatShortMs(playheadMs));
        }
        String activeText = "";
        if (currentProject != null) {
            for (SubtitleCue c : currentProject.cues) {
                if (playheadMs >= c.startMs && playheadMs <= c.endMs) {
                    activeText = c.text;
                    break;
                }
            }
            overlayView.updateCaption(activeText, currentProject.style, currentProject.position, currentProject.fontSizeSp);
        }
    }

    private void launchMediaPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{ "video/*", "audio/*" });
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, REQ_PICK_MEDIA);
    }

    @Override
    protected void onActivityResult(int reqCode, int resCode, Intent data) {
        super.onActivityResult(reqCode, resCode, data);
        if (reqCode == REQ_PICK_MEDIA && resCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Throwable ignored) {}
            loadPickedUri(uri);
        }
    }

    private void loadPickedUri(Uri uri) {
        String title = queryDisplayName(uri);
        String mime = getContentResolver().getType(uri);
        boolean isVid = mime == null || mime.startsWith("video/");
        SubtitleProject next = new SubtitleProject();
        next.title = title;
        next.mediaUri = uri.toString();
        next.isVideo = isVid;
        if (currentProject != null) {
            next.style = currentProject.style;
            next.position = currentProject.position;
            next.fontSizeSp = currentProject.fontSizeSp;
            next.maxCharsPerLine = currentProject.maxCharsPerLine;
            next.cleanFillers = currentProject.cleanFillers;
        }
        currentProject = next;
        playheadMs = 0L;
        repo.upsert(currentProject);
        savedProjects = repo.loadAll();
        bindProjectToPreview();
        renderActiveTab();
    }

    private String queryDisplayName(Uri uri) {
        try (Cursor c = getContentResolver().query(uri, new String[]{ OpenableColumns.DISPLAY_NAME }, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                String n = c.getString(0);
                if (n != null && !n.trim().isEmpty()) return n.trim();
            }
        } catch (Throwable ignored) {}
        return "Clip";
    }

    private void startAutoSubtitlePipeline() {
        if (busy) return;
        if (currentProject == null || currentProject.mediaUri.isEmpty()) {
            launchMediaPicker();
            return;
        }
        if (!DailyQuotaManager.canProcess(this, isPro())) {
            showPaywallOrRewardDialog();
            return;
        }
        busy = true;
        setProgressUi(true, 5, AppLang.t(this, "Decoding audio track..."));
        final Uri uri = Uri.parse(currentProject.mediaUri);
        final int maxChars = currentProject.maxCharsPerLine;
        final boolean cleanFillers = currentProject.cleanFillers;

        worker.execute(() -> {
            File tmpWav = new File(getCacheDir(), "qsub_src_" + System.currentTimeMillis() + ".wav");
            try {
                if (!subEngine.isModelReady()) {
                    mainHandler.post(() -> setProgressUi(true, 10, AppLang.t(this, "Downloading OpenThai2.1 AI Engine...")));
                    subEngine.downloadModels((pct, stage) ->
                            mainHandler.post(() -> setProgressUi(true, Math.max(8, pct / 2),
                                    AppLang.t(this, "Downloading OpenThai2.1 AI Engine...") + " " + pct + "%")));
                }

                mainHandler.post(() -> setProgressUi(true, 55, AppLang.t(this, "Decoding audio track...")));
                AudioDecoder.decodeTo16kMonoWav(this, uri, tmpWav);

                mainHandler.post(() -> setProgressUi(true, 65, AppLang.t(this, "Generating offline subtitles...")));
                List<SubtitleCue> cues = subEngine.transcribeToSubtitleCues(
                        tmpWav, maxChars, cleanFillers,
                        (idx, tot, pct) -> mainHandler.post(() -> setProgressUi(
                                true, 65 + (pct * 34) / 100,
                                AppLang.t(this, "Generating offline subtitles...") + " " + pct + "%")));

                mainHandler.post(() -> {
                    busy = false;
                    setProgressUi(false, 100, "");
                    if (cues.isEmpty()) {
                        toast(AppLang.t(this, "No speech detected in clip"));
                        return;
                    }
                    DailyQuotaManager.consumeOne(this, isPro());
                    currentProject.cues.clear();
                    currentProject.cues.addAll(cues);
                    repo.upsert(currentProject);
                    savedProjects = repo.loadAll();
                    updateCreditsPill(SubTheme.isLight(this));
                    if (generateBtnText != null) generateBtnText.setText(AppLang.t(this, "Re-Generate"));
                    activeTab = 0;
                    updateTabVisuals(SubTheme.isLight(this));
                    renderActiveTab();
                    updatePlaybackUi();
                    toast(AppLang.tf(this, "Done! Generated %d subtitle cues", cues.size()));
                });
            } catch (Throwable t) {
                mainHandler.post(() -> {
                    busy = false;
                    setProgressUi(false, 0, "");
                    toast(AppLang.tf(this, "Failed: %s", t.getMessage() != null ? t.getMessage() : "error"));
                });
            } finally {
                if (tmpWav.exists()) tmpWav.delete();
            }
        });
    }

    private void triggerManualModelDownload() {
        if (busy) return;
        busy = true;
        setProgressUi(true, 4, AppLang.t(this, "Downloading OpenThai2.1 AI Engine..."));
        worker.execute(() -> {
            try {
                subEngine.downloadModels((pct, stage) ->
                        mainHandler.post(() -> setProgressUi(true, Math.max(4, pct),
                                AppLang.t(this, "Downloading OpenThai2.1 AI Engine...") + " " + pct + "%")));
                mainHandler.post(() -> {
                    busy = false;
                    setProgressUi(false, 100, "");
                    toast(AppLang.t(this, "OpenThai2.1 AI downloaded & ready!"));
                    buildUi();
                });
            } catch (Throwable t) {
                mainHandler.post(() -> {
                    busy = false;
                    setProgressUi(false, 0, "");
                    toast(AppLang.tf(this, "Failed: %s", t.getMessage() != null ? t.getMessage() : "error"));
                });
            }
        });
    }

    private void setProgressUi(boolean visible, int pct, String msg) {
        if (progressBar != null) {
            progressBar.setVisibility(visible ? View.VISIBLE : View.GONE);
            progressBar.setProgress(Math.max(0, Math.min(100, pct)));
        }
        if (statusText != null) {
            statusText.setVisibility(visible && msg != null && !msg.isEmpty() ? View.VISIBLE : View.GONE);
            if (msg != null) statusText.setText(msg);
        }
    }

    private void addBlankCue() {
        long start = currentProject.cues.isEmpty()
                ? playheadMs
                : currentProject.cues.get(currentProject.cues.size() - 1).endMs + 100L;
        SubtitleCue cue = new SubtitleCue(start, start + 2000L, "...");
        currentProject.cues.add(cue);
        repo.upsert(currentProject);
        renderActiveTab();
        showEditCueDialog(currentProject.cues.size() - 1);
    }

    private void showEditCueDialog(int index) {
        if (currentProject == null || index < 0 || index >= currentProject.cues.size()) return;
        final SubtitleCue cue = currentProject.cues.get(index);
        boolean light = SubTheme.isLight(this);

        Dialog dlg = createGlassDialog(light);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(18), dp(18), dp(18));
        box.setBackground(SubTheme.modalSurface(this, 26, light));

        TextView title = new TextView(this);
        title.setText(AppLang.t(this, "Edit Subtitle Cue"));
        title.setTextSize(17f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(SubTheme.textPrimary(light));
        box.addView(title);

        EditText et = new EditText(this);
        et.setText(cue.text);
        et.setHint(AppLang.t(this, "Caption text"));
        et.setTextSize(15f);
        et.setTextColor(SubTheme.textPrimary(light));
        et.setBackground(SubTheme.modalInput(this, 16, light));
        et.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        etLp.topMargin = dp(12);
        box.addView(et, etLp);

        final long[] times = { cue.startMs, cue.endMs };
        final TextView startTv = new TextView(this);
        final TextView endTv = new TextView(this);
        Runnable refreshTimes = () -> {
            startTv.setText(AppLang.t(this, "Start:") + " " + formatShortMs(times[0]));
            endTv.setText(AppLang.t(this, "End:") + " " + formatShortMs(times[1]));
        };
        refreshTimes.run();

        box.addView(makeTimeAdjustRow(startTv, light,
                () -> { times[0] = Math.max(0L, times[0] - 100L); refreshTimes.run(); },
                () -> { times[0] = Math.min(times[1] - 200L, times[0] + 100L); refreshTimes.run(); }));
        box.addView(makeTimeAdjustRow(endTv, light,
                () -> { times[1] = Math.max(times[0] + 200L, times[1] - 100L); refreshTimes.run(); },
                () -> { times[1] += 100L; refreshTimes.run(); }));

        LinearLayout toolsRow = new LinearLayout(this);
        toolsRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        trLp.topMargin = dp(10);
        TextView splitBtn = makeChoiceChip(AppLang.t(this, "Split"), false, light);
        splitBtn.setOnClickListener(v -> {
            String txt = et.getText().toString().trim();
            if (txt.length() >= 4 && times[1] - times[0] >= 600L) {
                int midIdx = txt.indexOf(' ', txt.length() / 2);
                if (midIdx <= 0) midIdx = txt.length() / 2;
                long midMs = (times[0] + times[1]) / 2L;
                cue.startMs = times[0];
                cue.endMs = midMs;
                cue.text = txt.substring(0, midIdx).trim();
                currentProject.cues.add(index + 1, new SubtitleCue(midMs, times[1], txt.substring(midIdx).trim()));
                repo.upsert(currentProject);
                dlg.dismiss();
                renderActiveTab();
                updatePlaybackUi();
            }
        });
        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(0, dp(40), 1f);
        spLp.rightMargin = dp(6);
        toolsRow.addView(splitBtn, spLp);

        if (index + 1 < currentProject.cues.size()) {
            TextView mergeBtn = makeChoiceChip(AppLang.t(this, "Merge Next"), false, light);
            mergeBtn.setOnClickListener(v -> {
                SubtitleCue nx = currentProject.cues.remove(index + 1);
                cue.startMs = times[0];
                cue.endMs = Math.max(times[1], nx.endMs);
                cue.text = (et.getText().toString().trim() + " " + nx.text).trim();
                repo.upsert(currentProject);
                dlg.dismiss();
                renderActiveTab();
                updatePlaybackUi();
            });
            LinearLayout.LayoutParams mgLp = new LinearLayout.LayoutParams(0, dp(40), 1f);
            mgLp.rightMargin = dp(6);
            toolsRow.addView(mergeBtn, mgLp);
        }

        TextView delBtn = makeChoiceChip(AppLang.t(this, "Delete"), false, light);
        delBtn.setTextColor(SubTheme.coral(light));
        delBtn.setOnClickListener(v -> {
            currentProject.cues.remove(index);
            repo.upsert(currentProject);
            dlg.dismiss();
            renderActiveTab();
            updatePlaybackUi();
        });
        toolsRow.addView(delBtn, new LinearLayout.LayoutParams(0, dp(40), 1f));
        box.addView(toolsRow, trLp);

        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actLp.topMargin = dp(14);
        LinearLayout cancelBtn = createPopupPillButton(AppLang.t(this, "Cancel"), R.drawable.ic_close, false, light);
        cancelBtn.setOnClickListener(v -> dlg.dismiss());
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, dp(46), 1f);
        cLp.rightMargin = dp(8);
        actionRow.addView(cancelBtn, cLp);

        LinearLayout saveBtn = createPopupPillButton(AppLang.t(this, "Save"), R.drawable.ic_check, true, light);
        saveBtn.setOnClickListener(v -> {
            cue.text = et.getText().toString().trim();
            cue.startMs = times[0];
            cue.endMs = times[1];
            repo.upsert(currentProject);
            dlg.dismiss();
            renderActiveTab();
            updatePlaybackUi();
        });
        actionRow.addView(saveBtn, new LinearLayout.LayoutParams(0, dp(46), 1f));
        box.addView(actionRow, actLp);

        dlg.setContentView(box);
        dlg.show();
    }

    private LinearLayout makeTimeAdjustRow(TextView label, boolean light, Runnable minus, Runnable plus) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setClipChildren(false);
        row.setClipToPadding(false);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        row.setLayoutParams(lp);

        label.setTextSize(13f);
        label.setTypeface(Typeface.MONOSPACE);
        label.setTextColor(SubTheme.textPrimary(light));
        row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView m = makeChoiceChip("-0.1s", false, light);
        m.setOnClickListener(v -> minus.run());
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(dp(64), dp(36));
        mlp.rightMargin = dp(6);
        row.addView(m, mlp);

        TextView p = makeChoiceChip("+0.1s", false, light);
        p.setOnClickListener(v -> plus.run());
        row.addView(p, new LinearLayout.LayoutParams(dp(64), dp(36)));
        return row;
    }

    private void showMenuDialog() {
        boolean light = SubTheme.isLight(this);
        Dialog dlg = createGlassDialog(light);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(16), dp(16), dp(16));
        box.setBackground(SubTheme.modalSurface(this, 26, light));

        TextView hdr = new TextView(this);
        hdr.setText(AppLang.t(this, "App Menu & AI Settings"));
        hdr.setTextSize(17f);
        hdr.setTypeface(Typeface.DEFAULT_BOLD);
        hdr.setTextColor(SubTheme.textPrimary(light));
        hdr.setPadding(dp(4), dp(2), dp(4), dp(12));
        box.addView(hdr);

        addMenuRow(box, light, AppLang.t(this, "Language: EN / TH (Switch)"), R.drawable.ic_language, () -> {
            dlg.dismiss();
            AppLang.toggleLanguage(this);
            buildUi();
        });
        addMenuRow(box, light, AppLang.t(this, "Theme: Switch Light / Dark"), R.drawable.ic_theme_moon, () -> {
            dlg.dismiss();
            SubTheme.toggleTheme(this);
            buildUi();
        });
        String aiState = subEngine.isModelReady() ? AppLang.t(this, "Ready (~128 MB)") : AppLang.t(this, "Download Required (~128 MB)");
        addMenuRow(box, light, AppLang.tf(this, "Offline AI Engine (%s)", aiState), R.drawable.ic_download, () -> {
            dlg.dismiss();
            if (!subEngine.isModelReady()) triggerManualModelDownload();
            else toast(AppLang.t(this, "OpenThai2.1 AI downloaded & ready!"));
        });
        if (!isPro()) {
            addMenuRow(box, light, AppLang.t(this, "Watch Ad for +2 Free Credits"), R.drawable.ic_play, () -> {
                dlg.dismiss();
                launchRewardedAd();
            });
            addMenuRow(box, light, AppLang.tf(this, "Upgrade to QSub Pro (%s Lifetime)", ProEntitlementManager.getDisplayPrice(this)), R.drawable.ic_crown, () -> {
                dlg.dismiss();
                billing.launchPurchase();
            });
        }
        addMenuRow(box, light, AppLang.t(this, "Restore Purchase"), R.drawable.ic_undo, () -> {
            dlg.dismiss();
            billing.restorePurchases();
        });
        addMenuRow(box, light, AppLang.t(this, "Privacy Policy (100% On-Device)"), R.drawable.ic_shield, () -> {
            dlg.dismiss();
            toast("100% Offline ONNX Runtime — videos stay on device");
        });

        dlg.setContentView(box);
        dlg.show();
    }

    private void addMenuRow(LinearLayout box, boolean light, String label, int iconRes, Runnable onClick) {
        LinearLayout row = createPopupPillButton(label, iconRes, false, light);
        row.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        row.setOnClickListener(v -> onClick.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        lp.bottomMargin = dp(8);
        box.addView(row, lp);
    }

    private void showPaywallOrRewardDialog() {
        boolean light = SubTheme.isLight(this);
        Dialog dlg = createGlassDialog(light);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(18), dp(18), dp(18));
        box.setBackground(SubTheme.modalSurface(this, 26, light));

        TextView title = new TextView(this);
        title.setText(AppLang.t(this, "Upgrade to QSub Pro"));
        title.setTextSize(18f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(SubTheme.textPrimary(light));
        box.addView(title);

        String price = ProEntitlementManager.getDisplayPrice(this);
        TextView desc = new TextView(this);
        desc.setText(AppLang.tf(this, "Unlimited offline AI subtitles for TikTok, Reels & YouTube + full ASS/SRT/VTT & styled PNG exports for a one-time %s purchase.", price));
        desc.setTextSize(13.5f);
        desc.setLineSpacing(dp(3), 1.1f);
        desc.setTextColor(SubTheme.textMuted(light));
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = dp(8);
        dlp.bottomMargin = dp(14);
        box.addView(desc, dlp);

        LinearLayout buyBtn = createPopupPillButton(AppLang.tf(this, "Unlock Pro (%s)", price), R.drawable.ic_crown, true, light);
        buyBtn.setOnClickListener(v -> { dlg.dismiss(); billing.launchPurchase(); });
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        blp.bottomMargin = dp(8);
        box.addView(buyBtn, blp);

        LinearLayout adBtn = createPopupPillButton(AppLang.t(this, "Watch Ad (+2 Free)"), R.drawable.ic_play, false, light);
        adBtn.setOnClickListener(v -> { dlg.dismiss(); launchRewardedAd(); });
        box.addView(adBtn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));

        dlg.setContentView(box);
        dlg.show();
    }

    private void launchRewardedAd() {
        adMob.showRewardedAd(this,
                () -> {
                    DailyQuotaManager.grantBonus(this, 2);
                    updateCreditsPill(SubTheme.isLight(this));
                    toast(AppLang.tf(this, "+2 Free Credits added! (%d left today)", DailyQuotaManager.getRemaining(this, false)));
                },
                msg -> toast(msg));
    }

    private void exportTextToDownloads(String ext) {
        if (currentProject == null || currentProject.cues.isEmpty()) {
            toast(AppLang.t(this, "No cues yet. Pick a video/audio and tap Auto Subtitle."));
            return;
        }
        String content;
        String mime = "text/plain";
        if ("ass".equals(ext)) {
            content = SubtitleExporter.toAss(currentProject.cues, currentProject.style, currentProject.position, currentProject.fontSizeSp);
        } else if ("vtt".equals(ext)) {
            content = SubtitleExporter.toVtt(currentProject.cues);
            mime = "text/vtt";
        } else {
            content = SubtitleExporter.toSrt(currentProject.cues);
            mime = "application/x-subrip";
        }
        String fname = safeBaseName(currentProject.title) + "." + ext;
        final String finalMime = mime;
        worker.execute(() -> {
            try {
                SubtitleExporter.saveToDownloads(this, fname, finalMime, content.getBytes(StandardCharsets.UTF_8));
                mainHandler.post(() -> toast(AppLang.tf(this, "Saved to Downloads/QSub/%s", fname)));
            } catch (Throwable t) {
                mainHandler.post(() -> toast(AppLang.tf(this, "Failed: %s", t.getMessage())));
            }
        });
    }

    private void shareSrtIntent() {
        if (currentProject == null || currentProject.cues.isEmpty()) {
            toast(AppLang.t(this, "No cues yet. Pick a video/audio and tap Auto Subtitle."));
            return;
        }
        try {
            String srt = SubtitleExporter.toSrt(currentProject.cues);
            File out = new File(SubShareProvider.getSharedDir(this), safeBaseName(currentProject.title) + ".srt");
            try (java.io.FileOutputStream fos = new java.io.FileOutputStream(out)) {
                fos.write(srt.getBytes(StandardCharsets.UTF_8));
            }
            Uri uri = SubShareProvider.getUriForFile(out);
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("application/x-subrip");
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(send, AppLang.t(this, "Share .SRT to CapCut / Apps")));
        } catch (Throwable t) {
            toast(AppLang.tf(this, "Failed: %s", t.getMessage()));
        }
    }

    private void exportCurrentFramePng() {
        if (currentProject == null || currentProject.cues.isEmpty()) {
            toast(AppLang.t(this, "No cues yet. Pick a video/audio and tap Auto Subtitle."));
            return;
        }
        String cap = "";
        for (SubtitleCue c : currentProject.cues) {
            if (playheadMs >= c.startMs && playheadMs <= c.endMs) { cap = c.text; break; }
        }
        if (cap.isEmpty()) cap = currentProject.cues.get(0).text;
        final String activeCap = cap;
        final Uri mediaUri = currentProject.mediaUri.isEmpty() ? null : Uri.parse(currentProject.mediaUri);
        final String fname = safeBaseName(currentProject.title) + "_caption.png";
        worker.execute(() -> {
            try {
                File tmp = new File(SubShareProvider.getSharedDir(this), fname);
                SubtitleExporter.exportStyledFramePng(this, mediaUri, currentProject.isVideo, playheadMs,
                        activeCap, currentProject.style, currentProject.position, currentProject.fontSizeSp, tmp);
                byte[] pngBytes = java.nio.file.Files.readAllBytes(tmp.toPath());
                SubtitleExporter.saveToDownloads(this, fname, "image/png", pngBytes);
                mainHandler.post(() -> toast(AppLang.tf(this, "Saved to Downloads/QSub/%s", fname)));
            } catch (Throwable t) {
                mainHandler.post(() -> toast(AppLang.tf(this, "Failed: %s", t.getMessage())));
            }
        });
    }

    private void copyScriptToClipboard() {
        if (currentProject == null || currentProject.cues.isEmpty()) return;
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("QSub Script", SubtitleExporter.toPlainText(currentProject.cues)));
            toast(AppLang.t(this, "Copied full script to clipboard"));
        }
    }

    private Dialog createGlassDialog(boolean light) {
        Dialog dlg = new Dialog(this);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(light ? 0.42f : 0.72f);
            w.setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.90f),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        return dlg;
    }

    private ViewOutlineProvider roundedOutline(int radiusDp) {
        return new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(radiusDp));
            }
        };
    }

    private static String safeBaseName(String title) {
        String s = (title == null ? "qsub" : title).replaceAll("\\.[^.]+$", "").replaceAll("[^a-zA-Z0-9_-]", "_");
        return s.isEmpty() ? "qsub_captions" : s;
    }

    private static String formatShortMs(long ms) {
        long safe = Math.max(0L, ms);
        long s = safe / 1000L;
        long m = s / 60L;
        long remS = s % 60L;
        long tenths = (safe % 1000L) / 100L;
        return String.format(Locale.US, "%02d:%02d.%d", m, remS, tenths);
    }

    private int dp(int v) { return SubTheme.dp(this, v); }
    private void toast(String msg) { Toast.makeText(this, msg, Toast.LENGTH_SHORT).show(); }

    @Override public void onProStateChanged(boolean isPro) {
        updateCreditsPill(SubTheme.isLight(this));
    }

    @Override public void onBillingMessage(String msg) {
        if (msg != null && !msg.isEmpty()) toast(msg);
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacks(playbackTicker);
        worker.shutdownNow();
        if (billing != null) billing.destroy();
        if (subEngine != null) subEngine.close();
        super.onDestroy();
    }
}
