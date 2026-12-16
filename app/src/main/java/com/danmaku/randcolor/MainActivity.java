package com.danmaku.randcolor;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Properties;
import java.util.function.Supplier;

/** 设置页：卡片 + 开关行 + 分段按钮 + 底部固定操作栏。纯框架控件，不依赖任何第三方库；跟随系统深浅色。 */
public class MainActivity extends Activity {
    static final String PREFS = "ui";
    static final String DEFAULT_PKG = "com.ss.android.ugc.aweme";
    // 配色（浅色 / 深色）
    private boolean dark;
    private int cBg, cCard, cStroke, cText, cSub, cPrimary, cPrimarySoft, cField, cInset;

    private EditText etPkg, etIdle, etVolStep;
    /** 备份到坚果云：账号、应用密码、保留份数；两个按钮。 */
    private EditText etDavUser, etDavPass, etDavKeep, etDavDir;
    private TextView btnBackup, btnRestore;
    private Switch swVol;
    private CheckBox cbVolHoriz, cbVolLock, cbVolFixedVolume, cbVolFollow, cbVolUnderCmt, cbVolVal, cbVolBig, cbVolOne;
    private LinearLayout segVolPos;
    private VolSizeField volWF, volLF;
    /** 首页顶部标签行里的 13 个标签（来自 TextRec 追踪，40.7.0）；勾选 = 隐藏。 */
    private static final String[] TAB_LABELS = {"推荐", "关注", "热点", "同城", "商城", "经验", "游戏", "少儿", "精选", "团购", "免费看剧", "短剧", "直播"};
    private final CheckBox[] cbTabs = new CheckBox[TAB_LABELS.length];
    private Switch swEnabled, swDtap, swTime, swPub, swProfFav, swLp, swAutoCheckRepair, swRepairStatus;
    private LinearLayout segMode, statusCard;
    /** 时长 / 发布信息的字号（sp）、三处颜色（0 = 默认 / 不改）、发布信息的积木列表。 */
    private SizeField timeSizeF, pubSizeF;
    private ColorField timeColorF, pubColorF, capColorF, nameColorF;
    private final java.util.ArrayList<Block> blocks = new java.util.ArrayList<>();
    private LinearLayout blockList;
    /** 直播间数据（开播时间 / 累计观看 / 在线人数）：开关、取哪个时间、模板、字号、颜色。位置（百分比）不在设置页调，在抖音里用浮窗拖，这里只存 / 显示。 */
    private Switch swLive;
    private LinearLayout segLiveSrc;
    private EditText etLiveFmt;
    private SizeField liveSizeF;
    private ColorField liveColorF;
    private int liveX = 3, liveY = 10;
    private PctField bgF, liftF, shF;
    private Switch swLineBg;
    private HalfDpField shRF, shDyF;
    private PctField tabRowF, tabItemF, tabShF;
    private ColorField tabRowColorF, tabItemColorF, tabTextColorF, tabTextSelColorF;
    private CheckBox cbTabCenter, cbBotGlass, cbTabGlass, cbIconPlate, cbIconFill;
    private PctField iconBgF, iconSizeF, iconGlyphF;
    private HalfDpField tabShRF, tabShDyF, tabGapF, tabRowPadXF, tabRowPadYF;
    private PctField tabItemHF;
    private HalfDpField tabSpreadF;
    private ColorField bgColorF;
    private BlankField blankF;
    private Switch swBar;
    private LinearLayout segBarSel;
    /** 发布日期地点行、视频时长行的位置偏移（dp）：不在设置页调，在抖音里用位置浮窗调，这里只存 / 显示。 */
    private int pubX = -1, pubY = -1, timeX = -1, timeY = -1;
    private TextView tvPubPos, tvTimePos;
    private TextView tvLivePos, btnAdjust;
    private TextView tvStatus, btnPush, btnHooks;
    private ScrollView scroll;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setTitle("dyin");
        dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        initPalette();
        styleSystemBars();

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(cBg);

        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(20), dp(16), dp(28));
        scroll.addView(root, new ViewGroup.LayoutParams(-1, -2));
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        page.addView(bottomBar(), new LinearLayout.LayoutParams(-1, -2));
        setContentView(page);

        // ---- 标题
        TextView title = tv("dyin", 30, cText, true);
        title.setPadding(dp(4), 0, 0, dp(2));
        root.addView(title);

        // 独立的第三方链接解析页；不读写抖音钩子配置。
        TextView parserEntry = pillButton("抖音链接解析", true);
        parserEntry.setTextSize(15);
        LinearLayout.LayoutParams parserEntryLp = new LinearLayout.LayoutParams(-1, dp(48));
        parserEntryLp.topMargin = dp(12);
        parserEntryLp.bottomMargin = dp(8);
        root.addView(parserEntry, parserEntryLp);
        parserEntry.setOnClickListener(v -> startActivity(new Intent(this, ParserActivity.class)));

        // ================= 弹幕与点赞
        beginGroup(root, "弹幕与点赞");

        swEnabled = new Switch(this);
        Section sDanmaku = new Section("弹幕随机色", false, swEnabled,
                () -> swEnabled.isChecked() ? "已开启 · " + (segIndex(segMode) == 1 ? "任意" : "鲜艳") : "已关闭");
        sDanmaku.body.addView(note("鲜艳：高饱和亮色，看得清；任意：含浅色、粉彩，更杂。关掉右上角的开关，弹幕恢复原本的颜色。"));
        segMode = segmented("鲜艳", "任意");
        sDanmaku.body.addView(segMode);
        place(sDanmaku);

        swDtap = new Switch(this);
        Section sLike = new Section("双击视频改为打开评论", false, null, () -> swDtap.isChecked() ? "已开启" : "未开启");
        sLike.body.addView(switchRow("双击视频时打开评论", "双击不再点赞，也不出红心；视频没有评论按钮时照常点赞", swDtap));
        place(sLike);

        swProfFav = new Switch(this);
        Section sProf = new Section("我的主页默认「喜欢」", false, null, () -> swProfFav.isChecked() ? "已开启" : "未开启");
        sProf.body.addView(switchRow("点「我」默认显示喜欢", "每次点底部「我」都切到「喜欢」标签（最后一个标签）；进了以后你自己点其他标签不受影响", swProfFav));
        place(sProf);

        swLp = new Switch(this);
        Section sLp = new Section("首页长按改成常驻按键", false, null, () -> swLp.isChecked() ? "已开启" : "未开启");
        sLp.body.addView(switchRow("长按忽略，面板用常驻按键打开", "在首页长按视频什么都不做（不再弹出分享给朋友、不感兴趣等面板）；右侧按钮列里、作者头像的上方一直有一个「面板」按键（样式和点赞、评论一致，跟着头像走，位置不用调），点它才弹出原来的面板", swLp));
        place(sLp);

        // ================= 视频页
        beginGroup(root, "视频页");

        swTime = new Switch(this);
        timeSizeF = new SizeField(20);
        timeColorF = new ColorField("默认（白色）", "选择时长颜色");
        Section sTime = new Section("视频时长常显", false, swTime,
                () -> swTime.isChecked() ? "已开启 · " + timeSizeF.v + " sp" : "已关闭");
        sTime.body.addView(note("在视频文案下面显示一行 00:12 / 03:45，播放时随进度走动；刷到直播或离开视频页自动隐藏。"));
        sTime.body.addView(settingRow("字号", timeSizeF.build()));
        sTime.body.addView(rowLine());
        sTime.body.addView(timeColorF.row("颜色"));
        sTime.body.addView(rowLine());
        sTime.body.addView(vidPosRow(1));
        place(sTime);

        swPub = new Switch(this);
        pubSizeF = new SizeField(16);
        pubColorF = new ColorField("默认（半透明白）", "选择发布信息颜色");
        Section sPub = new Section("发布日期和地点常显", false, swPub,
                () -> swPub.isChecked() ? "已开启 · " + pubSizeF.v + " sp" : "已关闭");
        sPub.body.addView(note("在视频文案下面单独显示一行（有作者声明时在声明上方），取自视频本身的发布时间和 IP 属地，不用点「展开」。字号和颜色改完，划到下一个视频生效。"));
        Section sBlocks = new Section("显示内容和顺序", true, null, () -> {
            String s = PubFormat.render(toTemplate(), PREVIEW_SEC, "广西", "南宁");
            return s == null ? "预览：（空，不显示）" : "预览：" + oneLine(s);
        });
        sBlocks.body.addView(note("点 ↑ ↓ 调顺序，✕ 删除；「+ 文字」加自己的字（空格原样保留），「+ 换行」另起一行。太长会自动换行，不截断。"));
        blockList = new LinearLayout(this);
        blockList.setOrientation(LinearLayout.VERTICAL);
        sBlocks.body.addView(blockList);
        LinearLayout add1 = new LinearLayout(this);
        add1.setOrientation(LinearLayout.HORIZONTAL);
        String[] toks = {"日期", "时间", "地点", "省", "市"};
        for (int i = 0; i < toks.length; i++) {
            final String tok = toks[i];
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, dp(44), 1f);
            if (i > 0) cl.leftMargin = dp(6);
            add1.addView(addButton("+ " + tok, () -> blocks.add(new Block(tok, null))), cl);
        }
        LinearLayout.LayoutParams a1l = new LinearLayout.LayoutParams(-1, -2);
        a1l.topMargin = dp(4);
        sBlocks.body.addView(add1, a1l);
        LinearLayout add2 = new LinearLayout(this);
        add2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams c1 = new LinearLayout.LayoutParams(0, dp(44), 1f);
        add2.addView(addButton("+ 文字", () -> blocks.add(new Block(null, ""))), c1);
        LinearLayout.LayoutParams c2 = new LinearLayout.LayoutParams(0, dp(44), 1f);
        c2.leftMargin = dp(6);
        add2.addView(addButton("+ 换行", () -> blocks.add(new Block("换行", null))), c2);
        LinearLayout.LayoutParams c3 = new LinearLayout.LayoutParams(0, dp(44), 1f);
        c3.leftMargin = dp(6);
        add2.addView(addButton("恢复默认", () -> parseTemplate(PubFormat.DEFAULT)), c3);
        LinearLayout.LayoutParams a2l = new LinearLayout.LayoutParams(-1, -2);
        a2l.topMargin = dp(8);
        sBlocks.body.addView(add2, a2l);
        sPub.body.addView(sBlocks.box, nestLp());
        sPub.body.addView(settingRow("字号", pubSizeF.build()));
        sPub.body.addView(rowLine());
        sPub.body.addView(pubColorF.row("颜色"));
        sPub.body.addView(rowLine());
        sPub.body.addView(vidPosRow(0));
        place(sPub);

        blankF = new BlankField();
        Section sBlank = new Section("文案下方空白行", false, null, () -> blankF.v < 0 ? "默认（" + DanmakuConfig.BLANK_DEFAULT_SP + " sp 高）" : blankF.v == 0 ? "不上顶" : "高度 " + blankF.v * 2 + " px");
        sBlank.body.addView(note("把作者声明和文案这一整块往上顶一段，下面留出空位给发布地和时长。默认是 37 sp 字那么高；每按一次 + 多 2 像素，− 少 2 像素；0 = 不顶；点中间的数字回到默认。回到抖音后生效。"));
        sBlank.body.addView(settingRow("高度", blankF.build()));
        place(sBlank);

        swBar = new Switch(this);
        Section sBar = new Section("文字放到文案下方", false, swBar,
                () -> !swBar.isChecked() ? "已关闭" : "放：" + (segIndex(segBarSel) == 0 ? "发布地" : segIndex(segBarSel) == 1 ? "时长" : "发布地 + 时长"));
        sBar.body.addView(note("选中的文字（发布地 / 时长）放在文案下面（上顶留出的空位的顶上），不再用自己拖到的位置；没有色条。两个都选时发布地在上、时长接在它下面。没选中的那个仍用自己的位置。"));
        segBarSel = segmented("发布地", "时长", "两个都选");
        sBar.body.addView(segBarSel);
        place(sBar);

        bgF = new PctField(100);
        swLineBg = new Switch(this);
        liftF = new PctField(30);
        shF = new PctField(65);
        shRF = new HalfDpField(1, 10, 4);
        shDyF = new HalfDpField(0, 10, 2);
        bgColorF = new ColorField("默认（近黑）", "选择底色");
        Section sBg = new Section("文字底条", false, swLineBg, () -> !swLineBg.isChecked() ? "已关闭" : (bgF.v == 0 ? "不透明度 0%" : "不透明度 " + bgF.v + "%") + " · 字最低亮度 " + liftF.v + "%");
        sBg.body.addView(note("总开关控制视频文案、作者名、视频时长、发布日期地点、弹幕和直播间数据后面的底条；关闭后只取消底条，不影响文字本身、文字颜色和字的投影。开启时可继续调不透明度与底色。"));
        sBg.body.addView(settingRow("不透明度", bgF.build()));
        sBg.body.addView(rowLine());
        sBg.body.addView(settingRow("字的投影不透明度", shF.build()));
        sBg.body.addView(rowLine());
        sBg.body.addView(settingRow("投影模糊半径", shRF.build()));
        sBg.body.addView(rowLine());
        sBg.body.addView(settingRow("投影下移", shDyF.build()));
        sBg.body.addView(note("底条上面的字的黑色投影。默认半径 2 dp、下移 1 dp、65%，和音量块的字差不多；0% = 不加投影。半径小投影更紧、字边更利落，半径大更散更淡；每档 0.5 dp。"));
        sBg.body.addView(rowLine());
        sBg.body.addView(bgColorF.row("底色"));
        sBg.body.addView(rowLine());
        sBg.body.addView(settingRow("弹幕字的最低亮度", liftF.build()));
        TextView liftNote = note("弹幕随机色里比这个亮度暗的颜色（蓝、紫、深红）会往白色提亮，100% = 全部接近白色，0% = 不提亮。只管弹幕随机色，自己选的文案 / 时长 / 直播间数据颜色不动。");
        liftNote.setPadding(0, dp(6), 0, 0);
        sBg.body.addView(liftNote);
        place(sBg);

        capColorF = new ColorField("不改（抖音原来的颜色）", "选择文案颜色");
        Section sCap = new Section("视频文案样式", false, null,
                () -> "颜色 " + (capColorF.color == 0 ? "不改" : "自定义"));
        sCap.body.addView(capColorF.row("文案颜色"));
        TextView capNote = note("话题、@ 这类抖音自己上色的文字不变；选过颜色再改回「不改」，要重启抖音才恢复。");
        capNote.setPadding(0, dp(6), 0, 0);
        sCap.body.addView(capNote);
        place(sCap);

        nameColorF = new ColorField("不改（抖音原来的颜色）", "选择作者名颜色");
        Section sName = new Section("视频作者名", false, null,
                () -> "颜色 " + (nameColorF.color == 0 ? "不改" : "自定义") + " · 底条 " + (bgF.v == 0 ? "关" : bgF.v + "%"));
        sName.body.addView(nameColorF.row("作者名颜色"));
        TextView nameNote = note("视频左下角的作者名（@xxx）。底条和上面「文字底条」共用不透明度和底色，不透明度 0% 就不加；改回「不改」马上恢复。颜色可以选色表，也可以输入 6 位自定义色值。");
        nameNote.setPadding(0, dp(6), 0, 0);
        sName.body.addView(nameNote);
        place(sName);

        // ================= 直播间
        beginGroup(root, "直播间");

        swLive = new Switch(this);
        liveSizeF = new SizeField(14);
        liveColorF = new ColorField("默认（白色）", "选择直播间数据颜色");
        tvLivePos = tv("", 13, cSub, false);
        Section sLive = new Section("直播间数据", false, swLive,
                () -> swLive.isChecked() ? "已开启 · 位置 " + liveX + "% / " + liveY + "%" : "已关闭");
        sLive.body.addView(note("进直播间时在画面上叠一块文字：开播时间、累计观看人数、在线人数、音浪（都是精确数字，不写「10万+」），要哪几项在下面的格式里选。只在直播间里显示，推荐、关注、同城这些界面都不显示。在线人数随抖音的人数推送实时更新；累计观看是每次刷新读到的值。重新进直播间生效。"));
        Section sLiveFmt = new Section("来源与格式", true, null, () -> {
            String s = LiveFormat.render(etLiveFmt.getText().toString(), PREVIEW_SEC, 170445L, 3878L, 5200L);
            return s == null ? "（没有内容）" : "预览：" + oneLine(s);
        });
        sLiveFmt.body.addView(sub("显示哪个时间"));
        sLiveFmt.body.addView(note("只管 {日期} {时间} {月日} 用哪个时间。「开播时间」是房间数据里的 startTime（没有就用创建时间）；「房间创建时间」是 createTime，通常比开播早几秒。"));
        segLiveSrc = segmented("开播时间", "房间创建时间");
        sLiveFmt.body.addView(segLiveSrc);
        sLiveFmt.body.addView(sub("显示格式"));
        sLiveFmt.body.addView(note("可用：{日期} 如 2026-10-22，{时间} 如 07:22:36，{月日} 如 10-22，{累计} 累计观看人数如 170445，{在线} 在线人数如 3878，{音浪} 如 5200；其他文字原样显示，两个字符 \\n 表示换行。某一项取不到就显示「-」。"));
        etLiveFmt = field();
        etLiveFmt.setHint(LiveFormat.DEFAULT);
        watch(etLiveFmt);
        sLiveFmt.body.addView(etLiveFmt);
        sLive.body.addView(sLiveFmt.box, nestLp());
        sLive.body.addView(settingRow("字号", liveSizeF.build()));
        sLive.body.addView(rowLine());
        sLive.body.addView(liveColorF.row("颜色"));
        sLive.body.addView(rowLine());
        LinearLayout posRow = new LinearLayout(this);
        posRow.setOrientation(LinearLayout.HORIZONTAL);
        posRow.setGravity(Gravity.CENTER_VERTICAL);
        posRow.setPadding(0, dp(8), 0, dp(8));
        LinearLayout posTxt = new LinearLayout(this);
        posTxt.setOrientation(LinearLayout.VERTICAL);
        posTxt.addView(tv("位置", 15, cText, false));
        tvLivePos.setPadding(0, dp(2), 0, 0);
        posTxt.addView(tvLivePos);
        posRow.addView(posTxt, new LinearLayout.LayoutParams(0, -2, 1f));
        btnAdjust = pillButton("去抖音里调整", true);
        btnAdjust.setTextSize(14);
        btnAdjust.setOnClickListener(v -> adjustLivePos());
        posRow.addView(btnAdjust, new LinearLayout.LayoutParams(dp(124), dp(42)));
        sLive.body.addView(posRow);
        sLive.body.addView(note("点按钮会先保存并应用当前设置，再打开抖音。进入直播间后，在屏幕上拖动文字，点浮窗里的「完成」。颜色带一圈黑边，亮背景上也看得清。"));
        place(sLive);

        // ================= 界面与系统
        beginGroup(root, "界面与系统");

        Section sTabs = new Section("首页顶部标签", false, null, () -> {
            int n = 0;
            for (CheckBox cb : cbTabs) if (cb != null && cb.isChecked()) n++;
            return n == 0 ? "全部显示" : "隐藏 " + n + " 个";
        });
        sTabs.body.addView(note("勾选的标签会被隐藏；取消勾选后要重启抖音才恢复。只隐藏标签，左右划动仍会翻到它的页面。追踪（抖音 40.7.0）里这台手机当前显示的是：推荐、关注、热点、同城、商城，其余 8 个抖音没有启用，哪天启用了才会出现。"));
        for (int r = 0; r < TAB_LABELS.length; r += 3) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int i = r; i < r + 3; i++) {
                if (i < TAB_LABELS.length) {
                    CheckBox cb = new CheckBox(this);
                    cb.setText(TAB_LABELS[i]);
                    cb.setTextSize(15);
                    cb.setTextColor(cText);
                    cb.setOnCheckedChangeListener((b, on) -> refreshSummaries());
                    cbTabs[i] = cb;
                    row.addView(cb, new LinearLayout.LayoutParams(0, -2, 1f));
                } else {
                    row.addView(new View(this), new LinearLayout.LayoutParams(0, 0, 1f));
                }
            }
            sTabs.body.addView(row);
        }
        sTabs.body.addView(rowLine());
        cbTabCenter = new CheckBox(this);
        cbTabCenter.setText("标签行放在屏幕正中间");
        cbTabCenter.setTextSize(15);
        cbTabCenter.setTextColor(cText);
        sTabs.body.addView(cbTabCenter);
        sTabs.body.addView(note("隐藏了一些标签后，把剩下的标签整行平移到屏幕水平正中。改完要等标签行下一次布局（切一下页、或重启抖音）才变；关掉后同样要等下一次布局才回到原位。"));
        tabTextColorF = new ColorField("默认（抖音原来的）", "选择未选中标签的文字颜色");
        tabTextSelColorF = new ColorField("默认（抖音原来的）", "选择选中标签的文字颜色");
        sTabs.body.addView(rowLine());
        sTabs.body.addView(tabTextColorF.row("未选中标签 文字颜色"));
        sTabs.body.addView(rowLine());
        sTabs.body.addView(tabTextSelColorF.row("选中标签 文字颜色"));
        sTabs.body.addView(note("标签文字的颜色；选「默认」就不碰抖音自己的颜色（已经改过的要重启抖音才恢复）。颜色在标签行刷新（切一下页、或重启抖音）时套上，抖音自己在划动中改颜色时可能会盖掉，上机看。"));
        place(sTabs);

        tabRowF = new PctField(100);
        tabItemF = new PctField(100);
        tabShF = new PctField(65);
        tabRowColorF = new ColorField("默认（偏白的中浅灰）", "选择整行玻璃底色");
        tabItemColorF = new ColorField("默认（偏白的中浅灰）", "选择标签玻璃底色");
        tabShRF = new HalfDpField(1, 10, 4);
        tabShDyF = new HalfDpField(0, 10, 2);
        tabItemHF = new PctField(60);
        tabSpreadF = new HalfDpField(0, 60, 0);
        tabGapF = new HalfDpField(0, 32, 12);
        tabRowPadXF = new HalfDpField(0, 80, 14);
        tabRowPadYF = new HalfDpField(0, 40, 12);
        Section sTabGlass = new Section("首页顶部标签液态玻璃", false, null, () -> (cbTabGlass != null && !cbTabGlass.isChecked() ? "顶部关 · " : "") + "整行 " + (tabRowF.v == 0 ? "关" : tabRowF.v + "%") + " · 每个标签 " + (tabItemF.v == 0 ? "关" : tabItemF.v + "%"));
        cbTabGlass = new CheckBox(this);
        cbTabGlass.setText("顶部标签加液态玻璃");
        cbTabGlass.setTextSize(15);
        cbTabGlass.setTextColor(cText);
        cbTabGlass.setOnCheckedChangeListener((b, on) -> refreshSummaries());
        sTabGlass.body.addView(cbTabGlass);
        sTabGlass.body.addView(note("关掉后顶部标签行的整行玻璃和每个标签的玻璃都不画（马上生效）；标签文字的投影、撑开间距、居中、文字颜色不受影响。底部导航的玻璃由下面那个开关单独管。"));
        cbBotGlass = new CheckBox(this);
        cbBotGlass.setText("底部导航（首页 / 朋友 / 消息 / 我）也加同样的玻璃");
        cbBotGlass.setTextSize(15);
        cbBotGlass.setTextColor(cText);
        sTabGlass.body.addView(cbBotGlass);
        sTabGlass.body.addView(note("底部导航用和顶部标签同一套参数（下面的不透明度、底色、大小、间距都一起管）。要等底部文字下一次变亮 / 变暗（切一下底部的页、或重启抖音）才挂上；两个不透明度都是 0% 时不挂。"));
        sTabGlass.body.addView(rowLine());
        sTabGlass.body.addView(note("给首页顶部标签行（推荐、关注……）加两层液态玻璃：整行连在一起一层，每个标签自己再一层；画法是更立体的一套（高光、弧形反光、边缘光、细轮廓），标签是小长条，选中的标签更亮。0% = 不画；不透明度和底色改了马上生效，字的投影要等标签行刷新（切一下页、或重启抖音）。"));
        sTabGlass.body.addView(settingRow("标签文字之间额外距离", tabSpreadF.build()));
        sTabGlass.body.addView(note("把每个标签的框撑宽、文字左右各多留一半，标签文字之间的距离就真的变大（抖音原来的是 0）；标签玻璃的长度也跟着变长，想让玻璃长度不变，就把下面「标签之间的间距」调大同样的值。改完等标签行刷新（切一下页、或重启抖音）才生效，改回 0 同理。依据 TextRec 40.9.0 的标签布局（标签宽度写死 114px、文字左右外边距 17px），上机看效果。"));
        sTabGlass.body.addView(rowLine());
        sTabGlass.body.addView(settingRow("整行 不透明度", tabRowF.build()));
        sTabGlass.body.addView(rowLine());
        sTabGlass.body.addView(tabRowColorF.row("整行 底色"));
        sTabGlass.body.addView(rowLine());
        sTabGlass.body.addView(settingRow("整行 比标签玻璃左右多出", tabRowPadXF.build()));
        sTabGlass.body.addView(rowLine());
        sTabGlass.body.addView(settingRow("整行 比标签玻璃上下多出", tabRowPadYF.build()));
        sTabGlass.body.addView(rowLine());
        sTabGlass.body.addView(settingRow("每个标签 不透明度", tabItemF.build()));
        sTabGlass.body.addView(rowLine());
        sTabGlass.body.addView(tabItemColorF.row("每个标签 底色"));
        sTabGlass.body.addView(rowLine());
        sTabGlass.body.addView(settingRow("每个标签 高度（占标签框高）", tabItemHF.build()));
        sTabGlass.body.addView(rowLine());
        sTabGlass.body.addView(settingRow("标签之间的间距", tabGapF.build()));
        sTabGlass.body.addView(note("标签是抖音一个挨一个排的，所以标签玻璃的宽 = 标签框宽 − 间距：间距越大，每条越短、缝越宽。高度最小按 20% 算。"));
        sTabGlass.body.addView(rowLine());
        sTabGlass.body.addView(settingRow("标签字的投影不透明度", tabShF.build()));
        sTabGlass.body.addView(rowLine());
        sTabGlass.body.addView(settingRow("投影模糊半径", tabShRF.build()));
        sTabGlass.body.addView(rowLine());
        sTabGlass.body.addView(settingRow("投影下移", tabShDyF.build()));
        sTabGlass.body.addView(note("标签字的黑色投影，含义同文字底条里的投影设置；0% = 不碰抖音自己的字投影。玻璃的大小是按截图估的（标签框四周缩进、整行两侧各多一点），上机后不合适告诉我再调。"));
        place(sTabGlass);

        iconBgF = new PctField(35);
        iconSizeF = new PctField(100);
        iconGlyphF = new PctField(56);
        iconGlyphF.max = 200;
        Section sIcon = new Section("右侧按钮液态玻璃", false, null, () -> (cbIconPlate != null && cbIconPlate.isChecked() ? "底板 " + (iconBgF.v == 0 ? "关" : iconBgF.v + "%") : "无底板") + " · " + (cbIconFill != null && cbIconFill.isChecked() ? "图标加玻璃" : "图标不变"));
        cbIconPlate = new CheckBox(this);
        cbIconPlate.setText("每个图标后面垫一块圆形玻璃");
        cbIconPlate.setTextSize(15);
        cbIconPlate.setTextColor(cText);
        cbIconPlate.setOnCheckedChangeListener((b, on) -> refreshSummaries());
        sIcon.body.addView(cbIconPlate);
        sIcon.body.addView(note("作用在右侧那一列：点赞、评论、收藏、分享。画法和顶部标签的玻璃一样（偏白的薄雾 + 柔和内发光 + 亮线），缓存成硬件位图，运行时只是一次绘制。头像不动。第一次打开这个设置要回到抖音前台一次才生效。"));
        sIcon.body.addView(settingRow("底板 不透明度", iconBgF.build()));
        sIcon.body.addView(rowLine());
        sIcon.body.addView(settingRow("底板 大小（占图标框，最大 100%）", iconSizeF.build()));
        sIcon.body.addView(rowLine());
        sIcon.body.addView(settingRow("玻璃图标 大小", iconGlyphF.build()));
        sIcon.body.addView(note("底板画在图标框里面，不能比框大；图标几乎占满框时（点赞、评论），调小底板会让图标外圈露出来。点赞 / 评论 / 收藏的底板用偏深的底色，让白色图标衬出来，分享保持白色。"));
        sIcon.body.addView(rowLine());
        cbIconFill = new CheckBox(this);
        cbIconFill.setText("图标换成自己画的玻璃图标（心 / 气泡 / 星 / 箭头）");
        cbIconFill.setTextSize(15);
        cbIconFill.setTextColor(cText);
        cbIconFill.setOnCheckedChangeListener((b, on) -> refreshSummaries());
        sIcon.body.addView(cbIconFill);
        sIcon.body.addView(note("原来的图标藏起来（不画），在上面自己画一个玻璃图标：半透明、上亮下透、柔和内发光、亮边、柔影。点赞后变红、收藏后变黄（状态从外层按钮的无障碍描述「已点赞 / 已选中」读，读不到就按未选中画）。玻璃只画一次缓存成硬件位图。抖音自己的点赞爆发动画如果画在这个控件里，会一起被藏掉，发现不对就关掉这一项。"));
        place(sIcon);

        etIdle = field();
        etIdle.setInputType(InputType.TYPE_CLASS_NUMBER);
        etIdle.setHint("分钟，0 = 关闭");
        watch(etIdle);
        Section sIdle = new Section("无操作自动退出", false, null, () -> {
            String t = etIdle.getText().toString().trim();
            return t.isEmpty() || t.equals("0") ? "已关闭" : t + " 分钟无操作后退出";
        });
        sIdle.body.addView(note("连续这么多分钟没有触摸、按键，也没有回到前台，就结束抖音进程（后台也计时）。回到前台算一次操作，重新开始。填 0 = 关闭。"));
        sIdle.body.addView(etIdle);
        place(sIdle);

        // ================= 音量浮窗
        beginGroup(root, "音量浮窗");

        swVol = new Switch(this);
        etVolStep = field();
        etVolStep.setInputType(InputType.TYPE_CLASS_NUMBER);
        etVolStep.setHint("1～100，默认 6");
        watch(etVolStep);
        Section sVol = new Section("音量条浮窗", false, swVol,
                () -> swVol.isChecked() ? "已开启 · " + (cbVolHoriz.isChecked() ? "横放" : "竖放") + (cbVolVal.isChecked() ? "" : " · 无当前音量") + (cbVolBig.isChecked() ? "" : " · 无大步长") + (cbVolOne.isChecked() ? "" : " · 无±1") + " · 大步长 " + etVolStep.getText().toString().trim() + " · 宽 " + volWF.v + " × 长 " + volLF.v + " dp" : "已关闭");
        sVol.body.addView(note("在抖音页面上盖一组按键（没有底板），直接调系统媒体音量，默认固定位置；想挪位置，先关掉下面的「固定位置」，再在抖音里按住最前面的当前音量拖动（位置在抖音里拖，这里不用调）。当前音量块会按音量比例填充绿色电平；后面是两组连体的加减键：橙色是大步长，蓝色是 ±1（固定）。竖放时每组上 ＋ 下 －，横放时每组左 － 右 ＋。"));
        cbVolHoriz = new CheckBox(this);
        cbVolHoriz.setText("横放");
        cbVolHoriz.setTextSize(15);
        cbVolHoriz.setTextColor(cText);
        cbVolHoriz.setOnCheckedChangeListener((b, on) -> refreshSummaries());
        sVol.body.addView(cbVolHoriz);
        cbVolLock = new CheckBox(this);
        cbVolLock.setText("固定位置（打开后不能拖动）");
        cbVolLock.setTextSize(15);
        cbVolLock.setTextColor(cText);
        sVol.body.addView(cbVolLock);
        cbVolFixedVolume = new CheckBox(this);
        cbVolFixedVolume.setText("固定音量（非此浮窗调节时恢复到原音量）");
        cbVolFixedVolume.setTextSize(15);
        cbVolFixedVolume.setTextColor(cText);
        sVol.body.addView(cbVolFixedVolume);
        cbVolFollow = new CheckBox(this);
        cbVolFollow.setText("跟随显示（有视频时长或直播开播时间时才显示，其它页面藏起来）");
        cbVolFollow.setTextSize(15);
        cbVolFollow.setTextColor(cText);
        sVol.body.addView(cbVolFollow);
        cbVolUnderCmt = new CheckBox(this);
        cbVolUnderCmt.setText("让评论盖住音量条（音量条加进每一页，评论弹出时和视频时长一样被盖住，上下划视频时跟着页面划走；直播间等没有视频页的地方照旧）");
        cbVolUnderCmt.setTextSize(15);
        cbVolUnderCmt.setTextColor(cText);
        sVol.body.addView(cbVolUnderCmt);
        sVol.body.addView(sub("显示哪几块"));
        sVol.body.addView(note("三块各自一个开关，关掉的那块不显示，浮窗按剩下的变短；三块都关就不加浮窗。当前音量块关掉后没法在抖音里拖动浮窗，要挪位置先把它打开。"));
        cbVolVal = new CheckBox(this);
        cbVolVal.setText("当前音量");
        cbVolVal.setTextSize(15);
        cbVolVal.setTextColor(cText);
        cbVolVal.setOnCheckedChangeListener((b, on) -> refreshSummaries());
        sVol.body.addView(cbVolVal);
        cbVolBig = new CheckBox(this);
        cbVolBig.setText("大步长 ±N（橙色）");
        cbVolBig.setTextSize(15);
        cbVolBig.setTextColor(cText);
        cbVolBig.setOnCheckedChangeListener((b, on) -> refreshSummaries());
        sVol.body.addView(cbVolBig);
        cbVolOne = new CheckBox(this);
        cbVolOne.setText("±1（蓝色）");
        cbVolOne.setTextSize(15);
        cbVolOne.setTextColor(cText);
        cbVolOne.setOnCheckedChangeListener((b, on) -> refreshSummaries());
        sVol.body.addView(cbVolOne);
        sVol.body.addView(sub("当前音量放在哪一边"));
        sVol.body.addView(note("默认 = 横放时在加减键左边、竖放时在上边（和以前一样）。选左 / 右 / 上 / 下，就把当前音量块放到加减键的那一边；比如横放 + 上，就是一行加减键、当前音量在它上面一整条。改完保存并应用，抖音回到前台后生效。"));
        segVolPos = segmented("默认", "左", "右", "上", "下");
        sVol.body.addView(segVolPos);
        sVol.body.addView(sub("大步长（按一下加减多少）"));
        sVol.body.addView(note("比如填 6，按一下大步长的 ＋ 就加 6，－ 就减 6；超出音量范围就停在最大 / 最小。改完保存并应用，抖音回到前台后生效。"));
        sVol.body.addView(etVolStep);
        volWF = new VolSizeField(DanmakuConfig.VOL_W_MIN, DanmakuConfig.VOL_W_MAX, 40);
        volLF = new VolSizeField(DanmakuConfig.VOL_L_MIN, DanmakuConfig.VOL_L_MAX, 222);
        sVol.body.addView(sub("宽（条的粗细，dp）"));
        sVol.body.addView(note("每按一下 ＋ 加 1、－ 减 1。竖放时是条的宽，横放时是条的高。默认 40。"));
        sVol.body.addView(volWF.build());
        sVol.body.addView(sub("长（条的总长，dp）"));
        sVol.body.addView(note("每按一下 ＋ 加 1、－ 减 1。当前音量和各个键按原来的比例一起拉长 / 缩短。默认 222。"));
        sVol.body.addView(volLF.build());
        place(sVol);

        // ================= 高级
        beginGroup(root, "高级");

        etPkg = field();
        watch(etPkg);
        Section sAdv = new Section("目标 App 与钩子状态", false, null, () -> "包名 " + etPkg.getText().toString().trim());
        swAutoCheckRepair = new Switch(this);
        sAdv.body.addView(switchRow("运行时自动检查 / 修复", "开启后，回到前台时清理双击 / 图文触摸遗留的临时状态。尚未挂上的钩子的重试始终进行，不受这个开关影响。", swAutoCheckRepair));
        swRepairStatus = new Switch(this);
        sAdv.body.addView(switchRow("显示修复状态浮窗", "在抖音里显示一块小浮窗：自动检查开没开、上次检查的时刻和清理结果、手势收尾作废的次数、钩子挂上几个。按住可拖动位置。只显示状态，不改任何行为，和上面那个开关各管各的；默认关。", swRepairStatus));
        sAdv.body.addView(divider());
        sAdv.body.addView(sub("包名"));
        sAdv.body.addView(note("要作用的 App，多个包名用逗号分隔，默认是抖音。"));
        sAdv.body.addView(etPkg);
        sAdv.body.addView(divider());
        sAdv.body.addView(sub("钩子状态"));
        sAdv.body.addView(note("抖音更新后，模块会自己按特征重新找钩子，找不到的会放弃并记住（同一个版本不再反复尝试）。点下面的按钮用 root 读取每个钩子是否可用。"));
        btnHooks = pillButton("检查钩子状态", false);
        btnHooks.setTextSize(16);
        btnHooks.setOnClickListener(v -> checkHooks());
        sAdv.body.addView(btnHooks, new LinearLayout.LayoutParams(-1, dp(48)));
        place(sAdv);

        SharedPreferences dsp = getSharedPreferences(PREFS, MODE_PRIVATE);
        etDavUser = field();
        etDavUser.setHint("坚果云账号（邮箱）");
        etDavUser.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        etDavUser.setText(dsp.getString("dav_user", ""));
        etDavPass = field();
        etDavPass.setHint("第三方应用密码");
        etDavPass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        etDavPass.setText(dsp.getString("dav_pass", ""));
        etDavDir = field();
        etDavDir.setText(dsp.getString("dav_dir", Backup.DEFAULT_FOLDER));
        etDavKeep = field();
        etDavKeep.setInputType(InputType.TYPE_CLASS_NUMBER);
        etDavKeep.setText(dsp.getString("dav_keep", "10"));
        watch(etDavUser);
        Section sBak = new Section("备份到坚果云", false, null, () -> {
            String u = etDavUser.getText().toString().trim();
            return u.isEmpty() ? "未设置账号" : u;
        });
        sBak.body.addView(sub("账号"));
        sBak.body.addView(note("坚果云登录用的邮箱。"));
        sBak.body.addView(etDavUser);
        sBak.body.addView(sub("应用密码"));
        sBak.body.addView(note("不是登录密码：在坚果云网页「账户信息 → 安全选项 → 第三方应用管理」里添加应用，生成的那串密码。账号和密码只存在本机，不会写进备份文件。"));
        sBak.body.addView(etDavPass);
        sBak.body.addView(sub("备份文件夹"));
        sBak.body.addView(note("坚果云根目录下的文件夹名，默认 dyin，没有会自动创建。有多台手机时每台填不同的名字（如 dyin-手机A），恢复时也在这个文件夹里选。"));
        sBak.body.addView(etDavDir);
        sBak.body.addView(sub("保留份数"));
        sBak.body.addView(note("坚果云里只留最近这么多份备份（1～100），更旧的在每次备份后删掉。"));
        sBak.body.addView(etDavKeep);
        sBak.body.addView(divider());
        sBak.body.addView(note("备份内容：设置页的全部设置、目标包名、浮窗位置（抖音里拖出来的发布地 / 时长 / 直播数据 / 音量条位置）。放在上面填的文件夹里，文件名带时间。恢复时一切按备份里的值算。"));
        btnBackup = pillButton("立即备份", true);
        btnBackup.setTextSize(16);
        btnBackup.setOnClickListener(v -> doBackup());
        sBak.body.addView(btnBackup, new LinearLayout.LayoutParams(-1, dp(48)));
        btnRestore = pillButton("从坚果云恢复", false);
        btnRestore.setTextSize(16);
        btnRestore.setOnClickListener(v -> doRestore());
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, dp(48));
        rlp.topMargin = dp(8);
        sBak.body.addView(btnRestore, rlp);
        place(sBak);

        // ---- 状态（有内容才显示）
        statusCard = new LinearLayout(this);
        statusCard.setOrientation(LinearLayout.VERTICAL);
        statusCard.setPadding(dp(18), dp(14), dp(18), dp(14));
        tvStatus = tv("", 13, cText, false);
        tvStatus.setTypeface(Typeface.MONOSPACE);
        tvStatus.setTextIsSelectable(true);
        statusCard.addView(tvStatus);
        statusCard.setVisibility(View.GONE);
        LinearLayout.LayoutParams slp = cardLp();
        slp.topMargin = dp(8);
        root.addView(statusCard, slp);

        load();
        ready = true;
        refreshSummaries();
    }

    // ------------------------------------------------------------ 折叠分组

    /** 顶层分组：展开一个，其他自动收起（手风琴）。 */
    private final ArrayList<Section> sections = new ArrayList<>();
    /** 所有分组（含子分组）：刷新摘要用。 */
    private final ArrayList<Section> allSections = new ArrayList<>();
    /** 控件都建好、load() 做完之后才刷新摘要。 */
    private boolean ready;

    /**
     * 折叠分组：标题 + 一行摘要（开没开、关键数值）+ 可选的总开关 + 箭头。点标题行展开 / 收起；总开关在标题行里，不用展开就能开关。
     * nested = true 是分组里面的子分组（灰底、不参与手风琴）。内容往 body 里加。
     */
    private final class Section {
        final LinearLayout box, body;
        final TextView tvSum, chev;
        final TextView tvTitle;
        final boolean nested;
        final Supplier<String> sum;
        boolean open;

        Section(String title, boolean nested, Switch master, Supplier<String> sum) {
            this.nested = nested;
            this.sum = sum;
            box = new LinearLayout(MainActivity.this);
            box.setOrientation(LinearLayout.VERTICAL);
            if (nested) { // 第三层：展开内容区（浅灰）里的一张白卡片
                box.setPadding(dp(14), dp(6), dp(10), dp(6));
                box.setBackground(round(cCard, cStroke, 14));
            }
            LinearLayout head = new LinearLayout(MainActivity.this);
            head.setOrientation(LinearLayout.HORIZONTAL);
            head.setGravity(Gravity.CENTER_VERTICAL);
            head.setMinimumHeight(dp(nested ? 44 : 60));
            if (!nested) head.setPadding(dp(18), dp(8), dp(12), dp(8));
            LinearLayout txt = new LinearLayout(MainActivity.this);
            txt.setOrientation(LinearLayout.VERTICAL);
            tvTitle = tv(title, nested ? 15 : 17, cText, true);
            txt.addView(tvTitle);
            tvSum = tv("", nested ? 12 : 13, cSub, false);
            tvSum.setSingleLine(true);
            tvSum.setEllipsize(TextUtils.TruncateAt.END);
            tvSum.setPadding(0, dp(2), 0, 0);
            txt.addView(tvSum);
            head.addView(txt, new LinearLayout.LayoutParams(0, -2, 1f));
            if (master != null) {
                styleSwitch(master);
                LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(-2, -2);
                ml.leftMargin = dp(8);
                head.addView(master, ml);
            }
            chev = tv("▾", 18, cSub, true);
            chev.setGravity(Gravity.CENTER);
            head.addView(chev, new LinearLayout.LayoutParams(dp(32), dp(32)));
            head.setOnClickListener(v -> setOpen(!open));
            box.addView(head, new LinearLayout.LayoutParams(-1, -2));
            body = new LinearLayout(MainActivity.this);
            body.setOrientation(LinearLayout.VERTICAL);
            if (nested) body.setPadding(0, dp(6), 0, dp(4));
            else {
                body.setPadding(dp(18), dp(12), dp(18), dp(14));
                body.setBackgroundColor(cInset);
            }
            body.setVisibility(View.GONE);
            box.addView(body, new LinearLayout.LayoutParams(-1, -2));
            allSections.add(this);
            if (!nested) sections.add(this);
        }

        void setOpen(boolean o) {
            if (o == open) return;
            int before = box.getTop() - scroll.getScrollY(); // 标题行现在在屏幕上的位置
            open = o;
            body.setVisibility(o ? View.VISIBLE : View.GONE);
            chev.setText(o ? "▴" : "▾");
            tvTitle.setTextColor(o ? cPrimary : cText); // 展开的那一个标题变主色
            if (o && !nested) {
                boolean closed = false;
                for (Section s : sections) {
                    if (s != this && s.open) {
                        s.setOpen(false);
                        closed = true;
                    }
                }
                if (closed) keepInPlace(box, before); // 上面的分组收起会把内容顶上去，滚回来让标题行原地不动
            }
        }

        void refresh() {
            String s;
            try {
                s = sum == null ? null : sum.get();
            } catch (Throwable t) {
                s = null;
            }
            tvSum.setText(s == null ? "" : s);
            tvSum.setVisibility(s == null || s.isEmpty() ? View.GONE : View.VISIBLE);
        }
    }

    private void refreshSummaries() {
        if (!ready) return;
        for (Section s : allSections) s.refresh();
    }

    /** 展开原地进行：别的分组收起后这一轮布局做完，如果 v 在屏幕上的位置变了，就把滚动补回去，v 保持在原来的位置。 */
    private void keepInPlace(final View v, final int before) {
        v.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                v.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                int now = v.getTop() - scroll.getScrollY();
                if (now != before) scroll.scrollBy(0, now - before);
            }
        });
    }

    private static String oneLine(String s) {
        return s.replace("\n", " ↵ ");
    }

    /** 输入框内容变了 → 刷新摘要。 */
    private void watch(EditText e) {
        e.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence cs, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence cs, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable ed) {
                refreshSummaries();
            }
        });
    }

    /** 分组里一行说明（小灰字）。 */
    private TextView note(String s) {
        TextView t = tv(s, 12, cSub, false);
        t.setLineSpacing(0, 1.1f);
        t.setPadding(0, 0, 0, dp(8));
        return t;
    }

    /** 分组里一个小标题（「字号」「颜色」……）。 */
    private TextView sub(String s) {
        TextView t = tv(s, 13, cPrimary, true);
        t.setPadding(0, dp(12), 0, dp(6));
        return t;
    }

    private LinearLayout.LayoutParams nestLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(4);
        lp.bottomMargin = dp(4);
        return lp;
    }

    // ------------------------------------------------------------ 位置：去抖音里调

    private void updateLivePos() {
        if (tvLivePos != null) tvLivePos.setText("水平 " + liveX + "%  ·  垂直 " + liveY + "%");
        refreshSummaries();
    }

    /** 保存并应用当前设置（带上「位置调节模式」），成功后打开抖音；位置在抖音的直播间里用浮窗拖。 */
    private void adjustLivePos() {
        final String pkgs = etPkg.getText().toString().trim();
        final List<String> list = DanmakuConfig.split(pkgs);
        if (list.isEmpty()) {
            showStatus("请先在「高级」里填目标包名", 2);
            return;
        }
        DanmakuConfig c = read();
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("cfg", c.toText()).putString("pkg", pkgs).apply();
        c.liveAdjust = true; // 只推给抖音；设置页自己存的配置里没有这一项
        push(list, c.toText(), btnAdjust, "去抖音里调整", "\n进入直播间后，在屏幕上拖动文字，点浮窗里的「完成」；回到这里会自动同步新位置。");
    }

    /** 发布日期地点 / 视频时长各自的「位置」一行：当前水平偏移 + 「去抖音里调整」按钮。只能左右调（要先打开对应的开关，那一行才看得到）。 */
    /** which：0 = 发布地  1 = 时长。 */
    private View vidPosRow(int which) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, dp(8));
        LinearLayout txt = new LinearLayout(this);
        txt.setOrientation(LinearLayout.VERTICAL);
        txt.addView(tv("位置", 15, cText, false));
        TextView t = tv("", 13, cSub, false);
        t.setPadding(0, dp(2), 0, 0);
        if (which == 0) tvPubPos = t;
        else tvTimePos = t;
        txt.addView(t);
        row.addView(txt, new LinearLayout.LayoutParams(0, -2, 1f));
        final TextView b = pillButton("去抖音里调整", true);
        b.setTextSize(14);
        b.setOnClickListener(v -> adjustVid(b));
        row.addView(b, new LinearLayout.LayoutParams(dp(124), dp(42)));
        box.addView(row);
        box.addView(note("全屏任意位置：在抖音视频页里选「" + (which == 0 ? "发布地" : "时长") + "」，在屏幕上拖动，点浮窗里的「完成」。要先打开上面的开关，才看得到。"));
        return box;
    }

    private static String dpText(int x, int y) {
        return x < 0 || y < 0 ? "默认位置" : "左 " + x + " / 上 " + y + " dp";
    }

    private void updateVidPos() {
        if (tvPubPos != null) tvPubPos.setText(dpText(pubX, pubY));
        if (tvTimePos != null) tvTimePos.setText(dpText(timeX, timeY));
    }

    /** 保存并应用当前设置（带上「视频文字位置调节模式」），成功后打开抖音。 */
    private void adjustVid(TextView btn) {
        final String pkgs = etPkg.getText().toString().trim();
        final List<String> list = DanmakuConfig.split(pkgs);
        if (list.isEmpty()) {
            showStatus("请先在「高级」里填目标包名", 2);
            return;
        }
        DanmakuConfig c = read();
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("cfg", c.toText()).putString("pkg", pkgs).apply();
        c.vidAdjust = true;
        push(list, c.toText(), btn, "去抖音里调整", "\n在抖音的视频页里，先选「发布地」或「时长」，在屏幕上任意拖动，点浮窗里的「完成」；回到这里会自动同步新位置。");
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (etPkg != null && getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("adj", false)) syncAdjust();
    }

    /** 从抖音那边读回浮窗里调好的位置（用 root 读抖音自己的配置文件）。 */
    private void syncAdjust() {
        final List<String> list = DanmakuConfig.split(etPkg.getText().toString().trim());
        if (list.isEmpty()) return;
        final String pkg = list.get(0);
        new Thread(() -> {
            final String text = RootShell.readConfig(pkg);
            final String posText = RootShell.readFile(pkg, "dyin_pos.properties");
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (text == null) {
                    showStatus("没读到抖音里调好的位置（没 root，或抖音还没运行过）。位置还是上次保存的：水平 " + liveX + "% · 垂直 " + liveY + "%", 2);
                    return;
                }
                DanmakuConfig got = DanmakuConfig.fromText(text);
                if (got.liveAdjust || got.vidAdjust) {
                    showStatus("抖音里的位置浮窗还没点「完成」或「取消」。调好、点完成后，再回到这里。", 0);
                    return;
                }
                if (posText != null) DanmakuConfig.applyPosText(got, posText); // 位置在抖音自己的 dyin_pos.properties 里
                liveX = got.liveX;
                liveY = got.liveY;
                pubX = got.pubX;
                pubY = got.pubY;
                timeX = got.timeX;
                timeY = got.timeY;
                updateLivePos();
                updateVidPos();
                SharedPreferences sp = getSharedPreferences(PREFS, MODE_PRIVATE);
                DanmakuConfig mine = DanmakuConfig.fromText(sp.getString("cfg", ""));
                mine.liveX = liveX;
                mine.liveY = liveY;
                mine.pubX = pubX;
                mine.pubY = pubY;
                mine.timeX = timeX;
                mine.timeY = timeY;
                sp.edit().putString("cfg", mine.toText()).putBoolean("adj", false).apply();
                showStatus("已同步抖音里调好的位置（直播 " + liveX + "% / " + liveY + "%；发布地 " + dpText(pubX, pubY) + "；时长 " + dpText(timeX, timeY) + "）", 1);
            });
        }).start();
    }

    // ------------------------------------------------------------ 读写配置

    private void load() {
        SharedPreferences sp = getSharedPreferences(PREFS, MODE_PRIVATE);
        etPkg.setText(sp.getString("pkg", DEFAULT_PKG));
        DanmakuConfig c = DanmakuConfig.fromText(sp.getString("cfg", ""));
        swEnabled.setChecked(c.enabled);
        swAutoCheckRepair.setChecked(c.autoCheckRepair);
        swRepairStatus.setChecked(c.repairStatus);
        swDtap.setChecked(c.dtapToComment);
        swProfFav.setChecked(c.profFav);
        swLp.setChecked(c.lpBtn);
        swTime.setChecked(c.timeAlways);
        etIdle.setText(String.valueOf(c.idleExitMin));
        swVol.setChecked(c.volOn);
        etVolStep.setText(String.valueOf(c.volStep));
        cbVolHoriz.setChecked(c.volHoriz);
        cbVolLock.setChecked(c.volLock);
        cbVolFixedVolume.setChecked(c.volFixed);
        cbVolFollow.setChecked(c.volFollow);
        cbVolUnderCmt.setChecked(c.volUnderCmt);
        cbVolVal.setChecked(c.volShowVal);
        cbVolBig.setChecked(c.volShowBig);
        cbVolOne.setChecked(c.volShowOne);
        setSeg(segVolPos, c.volValPos + 1);
        volWF.set(c.volW);
        volLF.set(c.volL);
        for (int i = 0; i < TAB_LABELS.length; i++) {
            boolean hide = false;
            for (String h : c.hiddenTabs) if (TAB_LABELS[i].equals(h)) hide = true;
            cbTabs[i].setChecked(hide);
        }
        swPub.setChecked(c.pubAlways);
        timeSizeF.set(c.timeSize);
        pubSizeF.set(c.pubSize);
        parseTemplate(c.pubFormat);
        renderBlocks();
        timeColorF.set(c.timeColor);
        pubColorF.set(c.pubColor);
        capColorF.set(c.capColor);
        nameColorF.set(c.nameColor);
        setSeg(segMode, c.mode == 1 ? 1 : 0);
        swLive.setChecked(c.liveTime);
        setSeg(segLiveSrc, c.liveSrc == 1 ? 1 : 0);
        etLiveFmt.setText(c.liveFormat);
        liveSizeF.set(c.liveSize);
        liveColorF.set(c.liveColor);
        liveX = c.liveX;
        liveY = c.liveY;
        updateLivePos();
        swLineBg.setChecked(c.lineBgEnabled);
        bgF.set(c.lineBg);
        shF.set(c.lineShadow);
        tabRowF.set(c.tabRowBg);
        tabRowColorF.set(c.tabRowColor);
        tabItemF.set(c.tabItemBg);
        tabItemColorF.set(c.tabItemColor);
        tabShF.set(c.tabShadow);
        tabShRF.set(c.tabShadowR);
        tabShDyF.set(c.tabShadowDy);
        tabItemHF.set(c.tabItemH);
        tabGapF.set(c.tabGap);
        tabSpreadF.set(c.tabSpread);
        cbTabCenter.setChecked(c.tabCenter);
        cbBotGlass.setChecked(c.botGlass);
        cbIconPlate.setChecked(c.iconPlate);
        cbIconFill.setChecked(c.iconFill);
        iconBgF.set(c.iconBg);
        iconSizeF.set(c.iconSize);
        iconGlyphF.set(c.iconGlyph);
        cbTabGlass.setChecked(c.tabGlass);
        tabTextColorF.set(c.tabTextColor);
        tabTextSelColorF.set(c.tabTextSelColor);
        tabRowPadXF.set(c.tabRowPadX);
        tabRowPadYF.set(c.tabRowPadY);
        shRF.set(c.lineShadowR);
        shDyF.set(c.lineShadowDy);
        bgColorF.set(c.lineBgColor);
        liftF.set(c.textLift);
        pubX = c.pubX;
        pubY = c.pubY;
        timeX = c.timeX;
        timeY = c.timeY;
        blankF.set(c.blankH);
        swBar.setChecked(c.barOn);
        setSeg(segBarSel, Math.max(1, Math.min(3, c.barSel)) - 1);
        updateVidPos();
    }

    private DanmakuConfig read() {
        DanmakuConfig c = new DanmakuConfig();
        c.enabled = swEnabled.isChecked();
        c.autoCheckRepair = swAutoCheckRepair.isChecked();
        c.repairStatus = swRepairStatus.isChecked();
        c.mode = segIndex(segMode) == 1 ? 1 : 0;
        c.dtapToComment = swDtap.isChecked();
        c.profFav = swProfFav.isChecked();
        c.lpBtn = swLp.isChecked();
        c.volOn = swVol.isChecked();
        c.volHoriz = cbVolHoriz.isChecked();
        c.volLock = cbVolLock.isChecked();
        c.volFixed = cbVolFixedVolume.isChecked();
        c.volFollow = cbVolFollow.isChecked();
        c.volUnderCmt = cbVolUnderCmt.isChecked();
        c.volShowVal = cbVolVal.isChecked();
        c.volShowBig = cbVolBig.isChecked();
        c.volShowOne = cbVolOne.isChecked();
        c.volValPos = segIndex(segVolPos) - 1;
        c.volW = volWF.v;
        c.volL = volLF.v;
        try {
            c.volStep = Math.max(1, Math.min(100, Integer.parseInt(etVolStep.getText().toString().trim())));
        } catch (Throwable t) {
            c.volStep = 6;
        }
        c.timeAlways = swTime.isChecked();
        c.pubAlways = swPub.isChecked();
        c.timeSize = timeSizeF.v;
        c.pubSize = pubSizeF.v;
        c.pubFormat = toTemplate();
        c.timeColor = timeColorF.color;
        c.pubColor = pubColorF.color;
        c.capColor = capColorF.color;
        c.nameColor = nameColorF.color;
        c.liveTime = swLive.isChecked();
        c.liveSrc = segIndex(segLiveSrc) == 1 ? 1 : 0;
        String lft = etLiveFmt.getText().toString();
        c.liveFormat = lft.trim().isEmpty() ? LiveFormat.DEFAULT : lft;
        c.liveSize = liveSizeF.v;
        c.liveColor = liveColorF.color;
        c.lineBgEnabled = swLineBg.isChecked();
        c.lineBg = bgF.v;
        c.lineShadow = shF.v;
        c.tabRowBg = tabRowF.v;
        c.tabRowColor = tabRowColorF.color;
        c.tabItemBg = tabItemF.v;
        c.tabItemColor = tabItemColorF.color;
        c.tabShadow = tabShF.v;
        c.tabShadowR = tabShRF.v;
        c.tabShadowDy = tabShDyF.v;
        c.tabItemH = Math.max(20, tabItemHF.v);
        c.tabGap = tabGapF.v;
        c.tabSpread = tabSpreadF.v;
        c.tabCenter = cbTabCenter.isChecked();
        c.botGlass = cbBotGlass.isChecked();
        c.iconPlate = cbIconPlate.isChecked();
        c.iconFill = cbIconFill.isChecked();
        c.iconBg = iconBgF.v;
        c.iconSize = Math.max(20, iconSizeF.v);
        c.iconGlyph = Math.max(20, iconGlyphF.v);
        c.tabGlass = cbTabGlass.isChecked();
        c.tabTextColor = tabTextColorF.color;
        c.tabTextSelColor = tabTextSelColorF.color;
        c.tabRowPadX = tabRowPadXF.v;
        c.tabRowPadY = tabRowPadYF.v;
        c.lineShadowR = shRF.v;
        c.lineShadowDy = shDyF.v;
        c.lineBgColor = bgColorF.color;
        c.textLift = liftF.v;
        c.pubX = pubX; // 位置只在抖音里用浮窗调，这里原样带着
        c.pubY = pubY;
        c.timeX = timeX;
        c.timeY = timeY;
        c.blankH = blankF.v;
        c.barOn = swBar.isChecked();
        c.barSel = segIndex(segBarSel) + 1;
        c.liveX = liveX; // 位置只在抖音里用浮窗调，这里原样带着
        c.liveY = liveY;
        java.util.ArrayList<String> hid = new java.util.ArrayList<>();
        for (int i = 0; i < TAB_LABELS.length; i++) if (cbTabs[i].isChecked()) hid.add(TAB_LABELS[i]);
        c.hiddenTabs = hid.toArray(new String[0]);
        try {
            c.idleExitMin = Math.max(0, Math.min(1440, Integer.parseInt(etIdle.getText().toString().trim())));
        } catch (Throwable t) {
            c.idleExitMin = 0;
        }
        return c;
    }

    private void save() {
        final String cfgText = read().toText();
        final String pkgs = etPkg.getText().toString().trim();
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("cfg", cfgText).putString("pkg", pkgs).apply();
        final List<String> list = DanmakuConfig.split(pkgs);
        if (list.isEmpty()) {
            showStatus("请先在「高级」里填目标包名", 2);
            return;
        }
        push(list, cfgText, null, null, null);
    }

    /** 用 root 把配置推给每个包；launch = true 时全部成功后打开第一个包（抖音），并记下「在等抖音里调好位置」。 */
    private void push(final List<String> list, final String cfgText, final TextView launchBtn, final String launchIdle, final String launchTail) {
        final boolean launch = launchBtn != null;
        final TextView busyBtn = launch ? launchBtn : btnPush;
        final String idle = launch ? launchIdle : "保存并应用";
        setBusy(busyBtn, true, "正在推送…");
        showStatus("正在推送…（首次会弹出 root 授权，请允许）", 0);
        new Thread(() -> {
            final StringBuilder sb = new StringBuilder();
            for (String pkg : list) {
                if (!RootShell.validPkg(pkg)) {
                    sb.append("✗ ").append(pkg).append("：包名格式不对\n");
                    continue;
                }
                RootShell.Result r = RootShell.pushConfig(pkg, cfgText);
                if (r.out.contains("__OK__")) sb.append("✓ ").append(pkg).append("：已推送\n");
                else if (r.out.contains("__NOPKG__")) sb.append("✗ ").append(pkg).append("：").append(RootShell.nopkgMsg(r.out)).append('\n');
                else sb.append("✗ ").append(pkg).append("：失败(").append(r.code).append(") ").append(r.err.trim()).append('\n');
            }
            final boolean ok = sb.indexOf("✗") < 0;
            if (launch) sb.append(launchTail);
            else sb.append("\n抖音回到前台就生效，不用重启。抖音清除数据/重装后需要重新推送（不推送则用默认：开启+鲜艳）。");
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                setBusy(busyBtn, false, idle);
                showStatus(sb.toString(), ok ? 1 : 2);
                if (launch && ok) {
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("adj", true).apply();
                    Intent it = getPackageManager().getLaunchIntentForPackage(list.get(0));
                    if (it != null) {
                        it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(it);
                    } else {
                        showStatus(sb + "\n没找到可以打开的 " + list.get(0) + "，请手动打开抖音进直播间。", 2);
                    }
                }
            });
        }).start();
    }

    // ------------------------------------------------------------ 备份到坚果云

    private void saveDav() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString("dav_user", etDavUser.getText().toString().trim())
                .putString("dav_pass", etDavPass.getText().toString())
                .putString("dav_keep", etDavKeep.getText().toString().trim())
                .putString("dav_dir", etDavDir.getText().toString().trim())
                .apply();
    }

    /** 账号 / 密码没填就提示并返回 null。 */
    private Backup.Dav davOrNull() {
        saveDav();
        String u = etDavUser.getText().toString().trim();
        String p = etDavPass.getText().toString();
        if (u.isEmpty() || p.isEmpty()) {
            showStatus("请先填坚果云账号和第三方应用密码", 2);
            return null;
        }
        return Backup.Dav.jianguoyun(u, p);
    }

    private String myVersion() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Throwable t) {
            return "?";
        }
    }

    /** 立即备份：设置页当前的全部设置 + 包名 + 浮窗位置（用 root 读抖音里的位置文件；读不到就按设置页里的值）。 */
    private void doBackup() {
        final Backup.Dav dav = davOrNull();
        if (dav == null) return;
        final int keep;
        try {
            keep = Integer.parseInt(etDavKeep.getText().toString().trim());
            if (keep < 1 || keep > 100) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            showStatus("保留份数要填 1～100 的整数", 2);
            return;
        }
        final String folder = etDavDir.getText().toString().trim();
        final String cfgText = read().toText();
        final String pkgs = etPkg.getText().toString().trim();
        final List<String> list = DanmakuConfig.split(pkgs);
        final String ver = myVersion();
        setBusy(btnBackup, true, "正在备份…");
        showStatus("正在备份…（读抖音里的位置文件要 root 授权）", 0);
        new Thread(() -> {
            String msg;
            boolean ok;
            try {
                String posFile = list.isEmpty() || !RootShell.validPkg(list.get(0)) ? null : RootShell.readFile(list.get(0), "dyin_pos.properties");
                DanmakuConfig m = DanmakuConfig.fromText(cfgText);
                if (posFile != null) DanmakuConfig.applyPosText(m, posFile);
                java.util.Date now = new java.util.Date();
                String name = "dyin-" + new java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US).format(now) + ".properties";
                String time = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).format(now);
                String text = Backup.build(cfgText, pkgs, m.posText(), ver, time);
                msg = Backup.upload(dav, folder, name, text, keep)
                        + (posFile != null ? "\n浮窗位置：取自抖音里的位置文件" : "\n没读到抖音里的位置文件（没 root 或没拖过），浮窗位置按设置页里的值备份，音量条位置按默认");
                ok = true;
            } catch (Throwable t) {
                msg = "✗ 备份失败：" + t.getMessage();
                ok = false;
            }
            final String fm = msg;
            final boolean fok = ok;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                setBusy(btnBackup, false, "立即备份");
                showStatus(fm, fok ? 1 : 2);
            });
        }).start();
    }

    /** 从坚果云恢复：先列出备份让你选，再选「全部恢复 / 不含位置」。 */
    private void doRestore() {
        final Backup.Dav dav = davOrNull();
        if (dav == null) return;
        final String folder = etDavDir.getText().toString().trim();
        setBusy(btnRestore, true, "正在读取备份列表…");
        new Thread(() -> {
            List<String> names = null;
            String err = null;
            try {
                names = Backup.list(dav, folder);
            } catch (Throwable t) {
                err = "✗ 读取备份列表失败：" + t.getMessage();
            }
            final List<String> fn = names;
            final String ferr = err;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                setBusy(btnRestore, false, "从坚果云恢复");
                if (ferr != null) {
                    showStatus(ferr, 2);
                } else if (fn.isEmpty()) {
                    showStatus("坚果云的「" + folder + "」文件夹里还没有备份", 2);
                } else {
                    final String[] items = fn.toArray(new String[0]);
                    new AlertDialog.Builder(this).setTitle("选择要恢复的备份（新的在上）")
                            .setItems(items, (d, i) -> fetchBackup(dav, folder, items[i]))
                            .setNegativeButton("取消", null).show();
                }
            });
        }).start();
    }

    private void fetchBackup(final Backup.Dav dav, final String folder, final String name) {
        setBusy(btnRestore, true, "正在下载…");
        new Thread(() -> {
            Backup.Parsed b = null;
            String err = null;
            try {
                b = Backup.parse(Backup.download(dav, folder, name));
            } catch (Throwable t) {
                err = "✗ 下载 / 读取 " + name + " 失败：" + t.getMessage();
            }
            final Backup.Parsed fb = b;
            final String ferr = err;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                setBusy(btnRestore, false, "从坚果云恢复");
                if (ferr != null) {
                    showStatus(ferr, 2);
                    return;
                }
                new AlertDialog.Builder(this).setTitle("恢复 " + name)
                        .setMessage("备份时间：" + fb.time + "\n备份时模块版本：" + fb.version + "（现在是 " + myVersion() + "）\n包名：" + fb.pkgs
                                + "\n\n恢复会用备份里的值覆盖现在设置页的全部设置，并推送给抖音。")
                        .setPositiveButton("全部恢复（含位置）", (d, w) -> applyBackup(fb, true))
                        .setNeutralButton("不含位置", (d, w) -> applyBackup(fb, false))
                        .setNegativeButton("取消", null).show();
            });
        }).start();
    }

    /** 一切按备份里的值：设置页配置、包名、（可选）浮窗位置；然后用 root 推给抖音。 */
    private void applyBackup(final Backup.Parsed b, final boolean withPos) {
        DanmakuConfig c = DanmakuConfig.fromText(b.cfgText);
        c.liveAdjust = false; // 位置调节模式是临时状态，不随备份恢复
        c.vidAdjust = false;
        String pos = null;
        if (withPos) {
            if (b.posText != null) {
                DanmakuConfig.applyPosText(c, b.posText);
                pos = c.posText();
            }
        } else {
            DanmakuConfig cur = read(); // 不恢复位置：保留现在的
            c.liveX = cur.liveX;
            c.liveY = cur.liveY;
            c.pubX = cur.pubX;
            c.pubY = cur.pubY;
            c.timeX = cur.timeX;
            c.timeY = cur.timeY;
        }
        final String cfgText = c.toText();
        final String posText = pos;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("cfg", cfgText).putString("pkg", b.pkgs).apply();
        load();
        refreshSummaries();
        final List<String> list = DanmakuConfig.split(b.pkgs);
        if (list.isEmpty()) {
            showStatus("已恢复到设置页，但备份里没有包名，没推送给抖音。", 2);
            return;
        }
        setBusy(btnRestore, true, "正在推送…");
        showStatus("已恢复到设置页，正在推送给抖音…（首次会弹出 root 授权，请允许）", 0);
        new Thread(() -> {
            StringBuilder sb = new StringBuilder();
            for (String pkg : list) {
                if (!RootShell.validPkg(pkg)) {
                    sb.append("✗ ").append(pkg).append("：包名格式不对\n");
                    continue;
                }
                RootShell.Result r = RootShell.pushConfig(pkg, cfgText);
                if (!r.out.contains("__OK__")) {
                    sb.append("✗ ").append(pkg).append("：").append(r.out.contains("__NOPKG__") ? RootShell.nopkgMsg(r.out) : "推送设置失败(" + r.code + ") " + r.err.trim()).append('\n');
                    continue;
                }
                if (posText != null) {
                    RootShell.Result q = RootShell.pushPos(pkg, posText);
                    if (!q.out.contains("__OK__")) {
                        sb.append("✗ ").append(pkg).append("：设置已推送，位置文件失败(").append(q.code).append(") ").append(q.err.trim()).append('\n');
                        continue;
                    }
                }
                sb.append("✓ ").append(pkg).append(posText != null ? "：设置和位置已推送" : "：设置已推送").append('\n');
            }
            final boolean ok = sb.indexOf("✗") < 0;
            final String msg = sb.toString();
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                setBusy(btnRestore, false, "从坚果云恢复");
                showStatus(msg + "\n已按备份恢复。抖音回到前台就生效。", ok ? 1 : 2);
            });
        }).start();
    }

    // ------------------------------------------------------------ 钩子状态

    private static final String[][] HOOK_NAMES = {
            {"paint", "弹幕随机色"},
            {"dtap.seen", "双击改评论：识别双击（系统方法）"},
            {"dtap.cut", "双击改评论：拦在点赞之前"},
            {"dtap.click", "双击改评论：不让单击暂停视频"},
            {"dtap.btn", "双击改评论：评论按钮的类（找不到时双击照常点赞）"},
            {"dtap.photo", "双击改评论（图文）：标记这次触摸来自图文页（CommonPhotosInitPresenter#onTouchEvent）"},
            {"dtap.lpd", "双击改评论（图文）：认双击并拦住第二下（LongPressLayout#dispatchTouchEvent）"},
            {"time.progress", "视频时长：播放进度"},
            {"tab.hide", "首页顶部标签隐藏"},
            {"tab.bottom", "首页底部导航液态玻璃：认「首页 / 朋友 / 消息 / 我」的选中状态（DuxTextView#setAlpha）"},
            {"live.card", "音量条：推荐流里的直播预览卡（LivePreviewFrameLayout 构造）"},
            {"icon.glass", "右侧按钮液态玻璃：点赞 / 评论 / 收藏 / 分享图标的类（构造）"},
            {"pub.bind", "发布日期地点 / 视频时长：翻页绑定（视频数据 + 页面容器）"},
            {"pub.text", "视频文案：改色 / 底条 / 接手容器（上顶、文案下方位置）（设置文字时）"},
            {"pub.anchor", "视频文案：认文案控件 / 容器 / 页面根的类（上顶、改色、底条都要）"},
            {"cap.draw", "视频文案：绘制时改色"},
            {"name.draw", "视频作者名：绘制时改色 / 底条"},
            {"live.page", "直播间数据：直播间页面"},
            {"live.room", "直播间数据：进房时收到房间数据（RoomSession）"},
            {"live.online", "直播间数据：在线人数（LiveRoomAudienceWidget 收到人数推送）"},
            {"prof.pager", "我的主页默认喜欢：记住个人主页的翻页控件（ViewPager#setCurrentItem）"},
            {"prof.enter", "我的主页默认喜欢：点底部「我」时切到喜欢（MainPageFragment$2#onChanged）"},
            {"prof.args", "我的主页默认喜欢：个人页创建时把参数 tab_type 设成喜欢（Fragment#setArguments，MyPandaFragment）"},
            {"lp.show", "首页长按改成常驻按键：拦住长按面板的弹出（DialogFragment#show）"},
            {"lp.col", "首页长按改成常驻按键：把按键放进右侧按钮列、头像上方（DraweeView#setController）"},
            {"lp.lay", "首页长按改成常驻按键：登记每一页的长按层（LongPressLayout 构造），点按键触发这一页自己的长按计时任务（不扫描）"},
    };

    /** 用 root 读抖音数据目录里的 hooks.properties（抖音进程自己写的），列出每个钩子的状态。 */
    private void checkHooks() {
        final List<String> list = DanmakuConfig.split(etPkg.getText().toString().trim());
        if (list.isEmpty()) {
            showStatus("请先填目标包名", 2);
            return;
        }
        final String pkg = list.get(0);
        setBusy(btnHooks, true, "正在读取…");
        new Thread(() -> {
            final String text = RootShell.readFile(pkg, "hooks.properties");
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                setBusy(btnHooks, false, "检查钩子状态");
                if (text == null) {
                    showStatus("没读到钩子状态：抖音还没运行过 / 模块没在 LSPosed 里勾选它 / 没 root。先打开抖音用一会儿，再来检查。", 2, HOOK_STATUS_SP);
                    return;
                }
                boolean[] bad = new boolean[1];
                CharSequence msg = describeHooks(text, bad, dark ? 0xFFFF9C94 : 0xFFB3261E);
                // 有不生效的：底色用普通的，只有那几行是红字；全都正常：绿色
                showStatus(msg == null ? "钩子状态文件读不懂" : msg, msg == null ? 2 : (bad[0] ? 0 : 1), HOOK_STATUS_SP);
            });
        }).start();
    }

    /** 钩子状态的字号（sp）：比普通状态（13）大两号。 */
    private static final int HOOK_STATUS_SP = 15;

    /** 每个钩子一行；不生效的（未适配 / 类一直没找到）那一行用 red 色。 */
    private static CharSequence describeHooks(String text, boolean[] bad, int red) {
        Properties p = new Properties();
        try {
            p.load(new ByteArrayInputStream(text.getBytes(StandardCharsets.ISO_8859_1)));
        } catch (Exception e) {
            return null;
        }
        String ver = p.getProperty("ver");
        SpannableStringBuilder b = new SpannableStringBuilder("抖音 ");
        b.append(ver != null ? ver : "（版本未知）").append('\n');
        for (String[] h : HOOK_NAMES) {
            String st = p.getProperty(h[0]), note = p.getProperty(h[0] + ".note");
            boolean hasNote = note != null && !note.isEmpty();
            int start = b.length();
            boolean fail = false;
            if ("ok".equals(st)) {
                b.append("✓ ").append(h[1]).append(hasNote ? "（" + note + "）" : "");
            } else if ("gaveup".equals(st)) {
                fail = true;
                b.append("✗ ").append(h[1]).append("：未适配").append(hasNote ? " — " + note : "");
            } else if ("missing".equals(st)) {
                fail = true;
                b.append("✗ ").append(h[1]).append("：相关的类一直没找到");
            } else {
                b.append("… ").append(h[1]).append("：还没挂上（抖音还没走到相关界面）");
            }
            if (fail) {
                bad[0] = true;
                b.setSpan(new ForegroundColorSpan(red), start, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            b.append('\n');
        }
        return b.delete(b.length() - 1, b.length());
    }

    // ------------------------------------------------------------ 字号 / 颜色（时长、发布信息、文案共用）

    /** 色表：6 列 × 4 行，名字 + 不透明 RGB。 */
    private static final String[] PAL_NAMES = {
            "白", "浅灰", "灰", "黑", "米黄", "柠檬黄",
            "金", "橙", "深橙", "红", "玫红", "粉",
            "淡紫", "紫", "靛蓝", "蓝", "天蓝", "青",
            "薄荷", "绿", "嫩绿", "草绿", "棕", "肉粉"};
    private static final int[] PAL = {
            0xFFFFFF, 0xD9D9D9, 0x9E9E9E, 0x000000, 0xFFF3C4, 0xFFEB3B,
            0xFFC107, 0xFF9800, 0xFF5722, 0xF44336, 0xE91E63, 0xFF80AB,
            0xCE93D8, 0x9C27B0, 0x3F51B5, 0x2196F3, 0x4FC3F7, 0x00BCD4,
            0x1DE9B6, 0x4CAF50, 0xA5D6A7, 0x8BC34A, 0x8D6E63, 0xFFCCBC};

    /** 预览用的时间：2026-10-19 11:50:00（按手机时区）。 */
    private static final long PREVIEW_SEC;

    static {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(2026, Calendar.OCTOBER, 19, 11, 50, 0);
        PREVIEW_SEC = c.getTimeInMillis() / 1000L;
    }

    /** 音量浮窗宽 / 长：「−  N dp  +」，每按一下 ±1，范围 min～max。 */
    private final class VolSizeField {
        final int min, max;
        int v;
        TextView label;

        VolSizeField(int min, int max, int def) {
            this.min = min;
            this.max = max;
            v = def;
        }

        View build() {
            LinearLayout r = new LinearLayout(MainActivity.this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            TextView minus = pillButton("−", false);
            minus.setTextSize(20);
            minus.setOnClickListener(x -> set(v - 1));
            r.addView(minus, new LinearLayout.LayoutParams(dp(44), dp(40)));
            label = tv("", 15, cText, true);
            label.setGravity(Gravity.CENTER);
            label.setMinWidth(dp(72));
            r.addView(label, new LinearLayout.LayoutParams(-2, -2));
            TextView plus = pillButton("+", false);
            plus.setTextSize(20);
            plus.setOnClickListener(x -> set(v + 1));
            r.addView(plus, new LinearLayout.LayoutParams(dp(44), dp(40)));
            show();
            return r;
        }

        void set(int n) {
            v = Math.max(min, Math.min(max, n));
            show();
            refreshSummaries();
        }

        void show() {
            if (label != null) label.setText(v + " dp");
        }
    }

    /** 0.5 dp 一档的数值行：「−  1.5 dp  +」，v 存的是 0.5dp 的个数。 */
    private final class HalfDpField {
        final int min, max;
        int v;
        TextView label;

        HalfDpField(int min, int max, int def) {
            this.min = min;
            this.max = max;
            v = def;
        }

        View build() {
            LinearLayout r = new LinearLayout(MainActivity.this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            TextView minus = pillButton("−", false);
            minus.setTextSize(20);
            minus.setOnClickListener(x -> set(v - 1));
            r.addView(minus, new LinearLayout.LayoutParams(dp(44), dp(40)));
            label = tv("", 15, cText, true);
            label.setGravity(Gravity.CENTER);
            label.setMinWidth(dp(72));
            r.addView(label, new LinearLayout.LayoutParams(-2, -2));
            TextView plus = pillButton("+", false);
            plus.setTextSize(20);
            plus.setOnClickListener(x -> set(v + 1));
            r.addView(plus, new LinearLayout.LayoutParams(dp(44), dp(40)));
            show();
            return r;
        }

        void set(int n) {
            v = Math.max(min, Math.min(max, n));
            show();
            refreshSummaries();
        }

        void show() {
            if (label != null) label.setText((v / 2) + (v % 2 == 0 ? "" : ".5") + " dp");
        }
    }

    /** 字号行：「−  字号 N sp  +」，范围 SIZE_MIN～SIZE_MAX。 */
    private final class SizeField {
        int v;
        TextView label;
        /** 值变了要做的事（比如刷新预览）；可以不设。 */
        Runnable changed;

        SizeField(int def) {
            v = def;
        }

        View build() {
            LinearLayout sz = new LinearLayout(MainActivity.this);
            sz.setOrientation(LinearLayout.HORIZONTAL);
            sz.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            TextView minus = pillButton("−", false);
            minus.setTextSize(20);
            minus.setOnClickListener(x -> set(v - 1));
            sz.addView(minus, new LinearLayout.LayoutParams(dp(44), dp(40)));
            label = tv("", 15, cText, true);
            label.setGravity(Gravity.CENTER);
            label.setMinWidth(dp(64));
            sz.addView(label, new LinearLayout.LayoutParams(-2, -2));
            TextView plus = pillButton("+", false);
            plus.setTextSize(20);
            plus.setOnClickListener(x -> set(v + 1));
            sz.addView(plus, new LinearLayout.LayoutParams(dp(44), dp(40)));
            show();
            return sz;
        }

        void set(int n) {
            v = Math.max(DanmakuConfig.SIZE_MIN, Math.min(DanmakuConfig.SIZE_MAX, n));
            show();
            refreshSummaries();
            if (changed != null) changed.run();
        }

        void show() {
            if (label != null) label.setText(v + " sp");
        }
    }

    /** 空白行高度：「−  N  +」，每次 ±1（= ±2 像素），0～200；-1 = 默认（37 sp 的字高），点中间的数字回到默认。 */
    private final class BlankField {
        int v;
        TextView label;

        View build() {
            LinearLayout r = new LinearLayout(MainActivity.this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            TextView minus = pillButton("−", false);
            minus.setTextSize(20);
            minus.setOnClickListener(x -> set(v < 0 ? defSteps() - 1 : Math.max(0, v - 1)));
            r.addView(minus, new LinearLayout.LayoutParams(dp(44), dp(40)));
            label = tv("", 15, cText, true);
            label.setGravity(Gravity.CENTER);
            label.setMinWidth(dp(88));
            label.setOnClickListener(x -> set(-1));
            r.addView(label, new LinearLayout.LayoutParams(-2, -2));
            TextView plus = pillButton("+", false);
            plus.setTextSize(20);
            plus.setOnClickListener(x -> set((v < 0 ? defSteps() : v) + 1));
            r.addView(plus, new LinearLayout.LayoutParams(dp(44), dp(40)));
            show();
            return r;
        }

        /** 默认高度（37 sp 的字高）对应的档位（每档 2 像素），从默认开始按 + / − 时以它为起点。 */
        int defSteps() {
            return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, DanmakuConfig.BLANK_DEFAULT_SP, getResources().getDisplayMetrics()) / 2f);
        }

        void set(int n) {
            v = n < 0 ? -1 : Math.min(200, n);
            show();
            refreshSummaries();
        }

        void show() {
            if (label != null) label.setText(v < 0 ? "默认 · " + DanmakuConfig.BLANK_DEFAULT_SP + " sp" : v + " · " + v * 2 + " px");
        }
    }

    /** 百分比行：「−  不透明度 N%  +」，每次 5%，0～100。 */
    private final class PctField {
        int v;
        TextView label;

        PctField(int def) {
            v = def;
        }

        View build() {
            LinearLayout r = new LinearLayout(MainActivity.this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            TextView minus = pillButton("−", false);
            minus.setTextSize(20);
            minus.setOnClickListener(x -> set(v - 5));
            r.addView(minus, new LinearLayout.LayoutParams(dp(44), dp(40)));
            label = tv("", 15, cText, true);
            label.setGravity(Gravity.CENTER);
            label.setMinWidth(dp(64));
            r.addView(label, new LinearLayout.LayoutParams(-2, -2));
            TextView plus = pillButton("+", false);
            plus.setTextSize(20);
            plus.setOnClickListener(x -> set(v + 5));
            r.addView(plus, new LinearLayout.LayoutParams(dp(44), dp(40)));
            show();
            return r;
        }

        int max = 100;

        void set(int n) {
            v = Math.max(0, Math.min(max, n));
            show();
            refreshSummaries();
        }

        void show() {
            if (label != null) label.setText(v + "%");
        }
    }

    /** 颜色行：色块 + 当前颜色名 + 「选色」按钮。color = 0 表示默认。 */
    private final class ColorField {
        int color;
        Runnable changed; // 颜色变了要做的事（比如刷新预览）；可以不设
        final String defName, dialogTitle;
        View swatch;
        TextView label;

        ColorField(String defName, String dialogTitle) {
            this.defName = defName;
            this.dialogTitle = dialogTitle;
        }

        /** 一整行可点：「颜色        ● 当前颜色名  ›」。 */
        View row(String title) {
            LinearLayout ctl = new LinearLayout(MainActivity.this);
            ctl.setOrientation(LinearLayout.HORIZONTAL);
            ctl.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            swatch = new View(MainActivity.this);
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(dp(22), dp(22));
            sl.rightMargin = dp(8);
            ctl.addView(swatch, sl);
            label = tv("", 13, cSub, false);
            label.setSingleLine(true);
            label.setEllipsize(TextUtils.TruncateAt.END);
            ctl.addView(label, new LinearLayout.LayoutParams(-2, -2));
            TextView go = tv("›", 20, cSub, true);
            go.setPadding(dp(8), 0, 0, 0);
            ctl.addView(go, new LinearLayout.LayoutParams(-2, -2));
            View r = settingRow(title, ctl);
            r.setBackground(ripple(round(0x00000000, 0, 0)));
            r.setOnClickListener(x -> showPalette(this));
            show();
            return r;
        }

        void set(int c) {
            color = c;
            show();
            refreshSummaries();
            if (changed != null) changed.run();
        }

        void show() {
            if (swatch == null || label == null) return;
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setStroke(dp(1), cStroke);
            if (color == 0) {
                g.setColor(0x00000000);
                label.setText(defName);
            } else {
                g.setColor(color);
                String name = "";
                for (int i = 0; i < PAL.length; i++) if ((PAL[i] | 0xFF000000) == color) name = PAL_NAMES[i] + "  ";
                label.setText(name + String.format("#%06X", color & 0xFFFFFF));
            }
            swatch.setBackground(g);
        }
    }

    /** 弹出色表：点一个颜色就选中并关掉；「默认」恢复成默认；也可以输入 6 位色值（如 FF8800）。 */
    private void showPalette(final ColorField f) {
        final AlertDialog[] dlg = new AlertDialog[1];
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(8), dp(16), dp(4));
        TextView none = pillButton((f.color == 0 ? "✓ " : "") + f.defName, false);
        none.setTextSize(15);
        none.setOnClickListener(v -> {
            f.set(0);
            dlg[0].dismiss();
        });
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(-1, dp(44));
        nl.bottomMargin = dp(10);
        col.addView(none, nl);
        for (int r = 0; r < PAL.length; r += 6) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int i = r; i < r + 6; i++) {
                final int rgb = PAL[i] | 0xFF000000;
                LinearLayout cell = new LinearLayout(this);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                TextView sw = new TextView(this);
                sw.setGravity(Gravity.CENTER);
                sw.setTextSize(18);
                sw.setTypeface(Typeface.DEFAULT_BOLD);
                GradientDrawable g = new GradientDrawable();
                g.setShape(GradientDrawable.OVAL);
                g.setColor(rgb);
                g.setStroke(dp(1), 0x66808080);
                sw.setBackground(g);
                if (rgb == f.color) {
                    sw.setText("✓");
                    sw.setTextColor(luminance(rgb) > 140 ? 0xFF000000 : 0xFFFFFFFF);
                }
                sw.setOnClickListener(v -> {
                    f.set(rgb);
                    dlg[0].dismiss();
                });
                cell.addView(sw, new LinearLayout.LayoutParams(dp(40), dp(40)));
                TextView nm = tv(PAL_NAMES[i], 11, cSub, false);
                nm.setGravity(Gravity.CENTER);
                cell.addView(nm, new LinearLayout.LayoutParams(-2, -2));
                LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -2, 1f);
                cl.bottomMargin = dp(8);
                row.addView(cell, cl);
            }
            col.addView(row);
        }
        LinearLayout hex = new LinearLayout(this);
        hex.setOrientation(LinearLayout.HORIZONTAL);
        hex.setGravity(Gravity.CENTER_VERTICAL);
        final EditText et = field();
        et.setHint("自定义色值，如 FF8800");
        hex.addView(et, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView use = pillButton("用这个", true);
        use.setTextSize(15);
        use.setOnClickListener(v -> {
            int rgb = parseHex(et.getText().toString());
            if (rgb < 0) {
                et.setError("要 6 位 16 进制数，如 FF8800");
                return;
            }
            f.set(rgb | 0xFF000000);
            dlg[0].dismiss();
        });
        LinearLayout.LayoutParams ul = new LinearLayout.LayoutParams(dp(92), dp(48));
        ul.leftMargin = dp(8);
        hex.addView(use, ul);
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(-1, -2);
        hl.topMargin = dp(4);
        col.addView(hex, hl);
        ScrollView sv = new ScrollView(this);
        sv.addView(col, new ViewGroup.LayoutParams(-1, -2));
        dlg[0] = new AlertDialog.Builder(this).setTitle(f.dialogTitle).setView(sv).setNegativeButton("取消", null).create();
        dlg[0].show();
    }

    /** 6 位 16 进制（可以带 #）→ 0～0xFFFFFF；不是返回 -1。 */
    private static int parseHex(String s) {
        String t = s == null ? "" : s.trim();
        if (t.startsWith("#")) t = t.substring(1);
        if (t.length() != 6) return -1;
        try {
            return Integer.parseInt(t, 16);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static int luminance(int rgb) {
        return (((rgb >> 16) & 0xFF) * 299 + ((rgb >> 8) & 0xFF) * 587 + (rgb & 0xFF) * 114) / 1000;
    }

    // ------------------------------------------------------------ 发布信息的积木列表

    /** 一项：tok 是「日期 / 时间 / 地点 / 省 / 市 / 换行」之一；tok 为空就是用户自己写的文字 text。 */
    private static final class Block {
        final String tok;
        String text;

        Block(String tok, String text) {
            this.tok = tok;
            this.text = text == null ? "" : text;
        }
    }

    private static boolean isDataKey(String k) {
        return k.equals("日期") || k.equals("时间") || k.equals("地点") || k.equals("省") || k.equals("市");
    }

    private static boolean isData(Block b) {
        return b.tok != null && !b.tok.equals("换行");
    }

    /** 积木 → 配置里存的模板：数据项之间自动空一格，文字原样，换行写成 \n。没有内容就用默认模板。 */
    private String toTemplate() {
        StringBuilder sb = new StringBuilder();
        boolean prevData = false;
        for (Block b : blocks) {
            if (b.tok == null) {
                sb.append(b.text);
                prevData = false;
            } else if (b.tok.equals("换行")) {
                sb.append("\\n");
                prevData = false;
            } else {
                if (prevData) sb.append(' ');
                sb.append('{').append(b.tok).append('}');
                prevData = true;
            }
        }
        String t = sb.toString();
        return t.trim().isEmpty() ? PubFormat.DEFAULT : t;
    }

    /** 配置里存的模板 → 积木（两个数据项之间只有空白的文字，是自动加的空格，不显示成一项）。 */
    private void parseTemplate(String tpl) {
        blocks.clear();
        String t = tpl == null || tpl.trim().isEmpty() ? PubFormat.DEFAULT : tpl;
        StringBuilder lit = new StringBuilder();
        int n = t.length();
        for (int i = 0; i < n; ) {
            char ch = t.charAt(i);
            if (ch == '{') {
                int e = t.indexOf('}', i + 1);
                if (e > i) {
                    String key = t.substring(i + 1, e);
                    if (isDataKey(key)) {
                        flushLit(lit);
                        blocks.add(new Block(key, null));
                        i = e + 1;
                        continue;
                    }
                }
            } else if (ch == '\\' && i + 1 < n && t.charAt(i + 1) == 'n') {
                flushLit(lit);
                blocks.add(new Block("换行", null));
                i += 2;
                continue;
            }
            lit.append(ch);
            i++;
        }
        flushLit(lit);
        for (int i = blocks.size() - 2; i >= 1; i--) {
            Block b = blocks.get(i);
            if (b.tok == null && b.text.trim().isEmpty() && isData(blocks.get(i - 1)) && isData(blocks.get(i + 1))) blocks.remove(i);
        }
    }

    private void flushLit(StringBuilder lit) {
        if (lit.length() > 0) {
            blocks.add(new Block(null, lit.toString()));
            lit.setLength(0);
        }
    }

    /** 「+ 日期」这样的添加按钮：先执行 action（改 blocks），再重画列表和预览。 */
    private TextView addButton(String label, final Runnable action) {
        TextView b = pillButton(label, false);
        b.setTextSize(14);
        b.setOnClickListener(x -> {
            action.run();
            renderBlocks();
        });
        return b;
    }

    private TextView smallButton(String s, View.OnClickListener l) {
        TextView b = pillButton(s, false);
        b.setTextSize(16);
        b.setOnClickListener(l);
        return b;
    }

    private void renderBlocks() {
        if (blockList == null) return;
        blockList.removeAllViews();
        for (int i = 0; i < blocks.size(); i++) {
            final int idx = i;
            final Block b = blocks.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            if (b.tok == null) {
                EditText et = field();
                et.setHint("输入文字，如 发布时间：");
                et.setText(b.text); // 先设文字再挂监听，免得触发一次
                et.addTextChangedListener(new TextWatcher() {
                    @Override
                    public void beforeTextChanged(CharSequence s, int st, int c, int a) {
                    }

                    @Override
                    public void onTextChanged(CharSequence s, int st, int bf, int c) {
                    }

                    @Override
                    public void afterTextChanged(Editable e) {
                        b.text = e.toString();
                        updatePubPreview();
                    }
                });
                row.addView(et, new LinearLayout.LayoutParams(0, -2, 1f));
            } else {
                TextView name = tv(b.tok.equals("换行") ? "↵ 换行" : b.tok, 16, cText, true);
                name.setPadding(dp(16), dp(12), dp(16), dp(12));
                name.setBackground(round(cPrimarySoft, 0, 14));
                row.addView(name, new LinearLayout.LayoutParams(0, -2, 1f));
            }
            row.addView(smallButton("↑", x -> moveBlock(idx, -1)), smallLp());
            row.addView(smallButton("↓", x -> moveBlock(idx, 1)), smallLp());
            row.addView(smallButton("✕", x -> removeBlock(idx)), smallLp());
            LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
            rl.bottomMargin = dp(8);
            blockList.addView(row, rl);
        }
        updatePubPreview();
    }

    private LinearLayout.LayoutParams smallLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(44), dp(44));
        lp.leftMargin = dp(6);
        return lp;
    }

    private void moveBlock(int idx, int d) {
        int j = idx + d;
        if (j < 0 || j >= blocks.size()) return;
        java.util.Collections.swap(blocks, idx, j);
        renderBlocks();
    }

    private void removeBlock(int idx) {
        if (idx < 0 || idx >= blocks.size()) return;
        blocks.remove(idx);
        renderBlocks();
    }

    private void updatePubPreview() {
        refreshSummaries(); // 预览在「显示内容和顺序」分组的摘要里
    }

    // ------------------------------------------------------------ 状态卡片 / 忙碌态

    /** tone: 0 普通  1 成功  2 失败 */
    private void showStatus(CharSequence msg, int tone) {
        showStatus(msg, tone, 13);
    }

    private void showStatus(CharSequence msg, int tone, int sp) {
        int bg, fg;
        if (tone == 1) {
            bg = dark ? 0xFF16301F : 0xFFE8F6EC;
            fg = dark ? 0xFF8EE6A9 : 0xFF1E6B35;
        } else if (tone == 2) {
            bg = dark ? 0xFF3A1B1B : 0xFFFDECEC;
            fg = dark ? 0xFFFF9C94 : 0xFFB3261E;
        } else {
            bg = cField;
            fg = cText;
        }
        statusCard.setBackground(round(bg, 0, 16));
        tvStatus.setTextColor(fg);
        tvStatus.setTextSize(sp);
        tvStatus.setText(msg);
        statusCard.setVisibility(View.VISIBLE);
        scroll.post(() -> scroll.smoothScrollTo(0, Math.max(0, statusCard.getTop() - dp(12))));
    }

    private void setBusy(TextView b, boolean busy, String label) {
        b.setEnabled(!busy);
        b.setAlpha(busy ? 0.55f : 1f);
        b.setText(label);
    }

    // ------------------------------------------------------------ 控件工厂

    private void initPalette() {
        cBg = dark ? 0xFF101218 : 0xFFF5F6FA;
        cCard = dark ? 0xFF1A1D26 : 0xFFFFFFFF;
        cStroke = dark ? 0xFF2B303C : 0xFFE3E6EF;
        cText = dark ? 0xFFECEEF4 : 0xFF14161C;
        cSub = dark ? 0xFF9AA1B2 : 0xFF6B7280;
        cPrimary = dark ? 0xFF6C85F5 : 0xFF3B5BDB;
        cPrimarySoft = dark ? 0xFF262E52 : 0xFFE7EBFF;
        cField = dark ? 0xFF242835 : 0xFFEEF0F6;
        cInset = dark ? 0xFF14161D : 0xFFF4F5FA; // 展开后内容区的底色：比卡片深一档，一眼看出「这是上面标题的内容」
    }

    @SuppressWarnings("deprecation")
    private void styleSystemBars() {
        getWindow().setStatusBarColor(cBg);
        getWindow().setNavigationBarColor(cCard);
        if (!dark) {
            int f = getWindow().getDecorView().getSystemUiVisibility() | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= 26) f |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            getWindow().getDecorView().setSystemUiVisibility(f);
        }
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private TextView tv(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(null, Typeface.BOLD);
        return t;
    }

    private GradientDrawable round(int fill, int stroke, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        if (stroke != 0) g.setStroke(dp(1), stroke);
        return g;
    }

    private Drawable ripple(Drawable content) {
        return new RippleDrawable(ColorStateList.valueOf(dark ? 0x33FFFFFF : 0x1F000000), content, null);
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(20), dp(18), dp(20), dp(18));
        c.setBackground(round(cCard, cStroke, 22));
        return c;
    }

    private LinearLayout.LayoutParams cardLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(8);
        return lp;
    }

    /** 第一层：分组标题（主色竖条 + 加粗字），后面的分组卡片都放进它建的容器里。 */
    private LinearLayout curGroup;

    private void beginGroup(LinearLayout root, String label) {
        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.HORIZONTAL);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(dp(4), dp(26), 0, dp(10));
        View bar = new View(this);
        bar.setBackground(round(cPrimary, 0, 2));
        h.addView(bar, new LinearLayout.LayoutParams(dp(4), dp(16)));
        TextView t = tv(label, 15, cText, true);
        t.setPadding(dp(8), 0, 0, 0);
        h.addView(t);
        root.addView(h);
        // 第二层：一个分组 = 一张卡片，里面的折叠项用细线隔开；圆角裁掉展开内容区的直角
        curGroup = new LinearLayout(this);
        curGroup.setOrientation(LinearLayout.VERTICAL);
        curGroup.setBackground(round(cCard, cStroke, 20));
        curGroup.setClipToOutline(true);
        root.addView(curGroup, new LinearLayout.LayoutParams(-1, -2));
    }

    private void place(Section sec) {
        if (curGroup.getChildCount() > 0) {
            View line = new View(this);
            line.setBackgroundColor(cStroke);
            curGroup.addView(line, new LinearLayout.LayoutParams(-1, dp(1)));
        }
        curGroup.addView(sec.box, new LinearLayout.LayoutParams(-1, -2));
    }

    /** 展开内容里的一行设置：左边名字，右边控件（控件自己靠右）。 */
    private View settingRow(String title, View control) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(dp(52));
        r.addView(tv(title, 15, cText, false), new LinearLayout.LayoutParams(-2, -2));
        r.addView(control, new LinearLayout.LayoutParams(0, -2, 1f));
        return r;
    }

    /** 展开内容里两行设置之间的细线。 */
    private View rowLine() {
        View v = new View(this);
        v.setBackgroundColor(cStroke);
        v.setAlpha(0.7f);
        v.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(1)));
        return v;
    }

    private View divider() {
        View v = new View(this);
        v.setBackgroundColor(cStroke);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(1));
        lp.topMargin = dp(12);
        lp.bottomMargin = dp(12);
        v.setLayoutParams(lp);
        return v;
    }

    private EditText field() {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setTextSize(16);
        e.setTextColor(cText);
        e.setHintTextColor(cSub);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        e.setPadding(dp(16), dp(14), dp(16), dp(14));
        e.setBackground(round(cField, 0, 14));
        return e;
    }

    private LinearLayout switchRow(String title, String desc, Switch sw) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout txt = new LinearLayout(this);
        txt.setOrientation(LinearLayout.VERTICAL);
        txt.addView(tv(title, 17, cText, false));
        TextView d = tv(desc, 13, cSub, false);
        d.setPadding(0, dp(2), 0, 0);
        txt.addView(d);
        row.addView(txt, new LinearLayout.LayoutParams(0, -2, 1f));
        styleSwitch(sw);
        row.addView(sw);
        row.setOnClickListener(v -> sw.toggle());
        return row;
    }

    /** 开关配色，并且开关一变就刷新分组摘要。 */
    private void styleSwitch(Switch sw) {
        int[][] st = {{android.R.attr.state_checked}, {}};
        sw.setThumbTintList(new ColorStateList(st, new int[]{cPrimary, dark ? 0xFF8A90A0 : 0xFFFFFFFF}));
        sw.setTrackTintList(new ColorStateList(st, new int[]{dark ? 0xFF35417A : 0xFFC5CFFA, dark ? 0xFF3A3F4D : 0xFFD5D8E2}));
        sw.setOnCheckedChangeListener((b, on) -> refreshSummaries());
    }

    /** 分段按钮：点哪个选哪个，用 segIndex 读当前选中的序号。 */
    private LinearLayout segmented(String... opts) {
        final LinearLayout seg = new LinearLayout(this);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        seg.setPadding(dp(4), dp(4), dp(4), dp(4));
        seg.setBackground(round(cField, 0, 16));
        for (int i = 0; i < opts.length; i++) {
            final int idx = i;
            TextView t = new TextView(this);
            t.setText(opts[i]);
            t.setTextSize(15);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(8), dp(11), dp(8), dp(11));
            t.setOnClickListener(v -> {
                setSeg(seg, idx);
                refreshSummaries();
            });
            seg.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        setSeg(seg, 0);
        return seg;
    }

    private void setSeg(LinearLayout seg, int idx) {
        seg.setTag(idx);
        for (int i = 0; i < seg.getChildCount(); i++) {
            TextView t = (TextView) seg.getChildAt(i);
            boolean on = i == idx;
            t.setBackground(on ? round(cPrimary, 0, 12) : null);
            t.setTextColor(on ? 0xFFFFFFFF : cSub);
            t.setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
        }
    }

    private int segIndex(LinearLayout seg) {
        Object t = seg.getTag();
        return t instanceof Integer ? (Integer) t : 0;
    }

    private TextView pillButton(String s, boolean filled) {
        TextView t = tv(s, 17, filled ? 0xFFFFFFFF : cText, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(ripple(filled ? round(cPrimary, 0, 26) : round(cCard, cStroke, 26)));
        return t;
    }

    /** 底部固定操作栏：只有一个主操作（保存并应用）。 */
    private View bottomBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.VERTICAL);
        bar.setBackgroundColor(cCard);
        bar.setElevation(dp(8));
        View line = new View(this);
        line.setBackgroundColor(cStroke);
        bar.addView(line, new LinearLayout.LayoutParams(-1, dp(1)));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(dp(16), dp(12), dp(16), dp(12));
        btnPush = pillButton("保存并应用", true);
        btnPush.setOnClickListener(v -> save());
        row.addView(btnPush, new LinearLayout.LayoutParams(0, dp(52), 1f));
        bar.addView(row);
        return bar;
    }
}
