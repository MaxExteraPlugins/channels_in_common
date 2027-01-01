package com.exteraplugins.channels_in_common;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.util.TypedValue;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

import org.telegram.SQLite.SQLiteCursor;
import org.telegram.SQLite.SQLiteDatabase;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.ImageLocation;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.RequestDelegate;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.UserCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.AudioPlayerAlert;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.ScrollSlidingTextTabStrip;
import org.telegram.ui.Components.SharedMediaLayout;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.ProfileActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class Main {
    private static volatile java.lang.reflect.Method sMcGetChat;
    private static volatile java.lang.reflect.Method sMcGetUser;
    private static volatile java.lang.reflect.Method sMcGetChatFull;
    private static volatile java.lang.reflect.Method sMcGetInputPeer;
    private static volatile java.lang.reflect.Method sMsGetStorageQueue;
    private static volatile java.lang.reflect.Method sQueuePostRunnable;
    private static Object getChatCompat(MessagesController mc, long id) {
        if (mc == null) return null;
        try {
            if (sMcGetChat == null) sMcGetChat = MessagesController.class.getMethod("getChat", Long.class);
            return sMcGetChat.invoke(mc, Long.valueOf(id));
        } catch (Throwable ignored) {}
        return null;
    }
    private static Object getUserCompat(MessagesController mc, long id) {
        if (mc == null) return null;
        try {
            if (sMcGetUser == null) sMcGetUser = MessagesController.class.getMethod("getUser", Long.class);
            return sMcGetUser.invoke(mc, Long.valueOf(id));
        } catch (Throwable ignored) {}
        return null;
    }
    private static Object getChatFullCompat(MessagesController mc, long id) {
        if (mc == null) return null;
        try {
            if (sMcGetChatFull == null) sMcGetChatFull = MessagesController.class.getMethod("getChatFull", long.class);
            return sMcGetChatFull.invoke(mc, Long.valueOf(id));
        } catch (Throwable ignored) {}
        return null;
    }
    private static Object getInputPeerCompat(MessagesController mc, long did) {
        if (mc == null) return null;
        try {
            if (sMcGetInputPeer == null) sMcGetInputPeer = MessagesController.class.getMethod("getInputPeer", long.class);
            return sMcGetInputPeer.invoke(mc, Long.valueOf(did));
        } catch (Throwable ignored) {}
        return null;
    }
    private static Object getStorageQueueCompat(MessagesStorage ms) {
        if (ms == null) return null;
        try {
            if (sMsGetStorageQueue == null) sMsGetStorageQueue = MessagesStorage.class.getMethod("getStorageQueue");
            return sMsGetStorageQueue.invoke(ms);
        } catch (Throwable ignored) {}
        return null;
    }
    private static void postToQueueCompat(Object queue, Runnable r) {
        if (queue == null || r == null) return;
        try {
            if (sQueuePostRunnable == null || !sQueuePostRunnable.getDeclaringClass().isInstance(queue)) {
                sQueuePostRunnable = queue.getClass().getMethod("postRunnable", Runnable.class);
            }
            sQueuePostRunnable.invoke(queue, r);
        } catch (Throwable ignored) {}
    }

    private static final String TAG = "ChannelsInCommon";
    public static final String VERSION = "1.0.7";
    public static final int VERSION_CODE = 27;
    public static final int TAB_ID = 1078;
    private static final String PREFS_NAME = "channels_in_common_prefs";

    private static final long CACHE_TTL_MS = 5 * 60 * 1000L;
    private static final int MAX_CONCURRENT_REQUESTS = 4;

    // Filter modes
    private static final int FILTER_PRESENT = 0;
    private static final int FILTER_ALL = 1;
    private static final int FILTER_ABSENT = 2;
    private static final int[] FILTER_ORDER = new int[] { FILTER_ALL, FILTER_PRESENT, FILTER_ABSENT };
    private static final int CHANNELS_FILTER_HIDE_SELECTED = 0;
    private static final int CHANNELS_FILTER_ONLY_SELECTED = 1;
    private static final String CACHE_KEY_PREFIX = "cache_";
    private static final String CACHE_TS_KEY_PREFIX = "cache_ts_";
    private static final String SELECTED_CHANNELS_KEY = "selected_channel_ids";
    private static final int MAX_CACHED_USERS = 100;
    private static final ExecutorService cacheExecutor = Executors.newSingleThreadExecutor();

    // Participant check statuses
    private static final int STATUS_PENDING = 0;
    private static final int STATUS_CREATOR = 1;
    private static final int STATUS_ADMIN = 2;
    private static final int STATUS_MEMBER = 3;
    private static final int STATUS_BANNED = 4;
    private static final int STATUS_LEFT = 5;
    private static final int STATUS_NOT_MEMBER = 6;
    private static final int STATUS_NO_ACCESS = 7;
    private static final int STATUS_ERROR = 8;

    private static final List<XC_MethodHook.Unhook> unhooks = new ArrayList<>();
    private static volatile boolean loaded = false;

    // Synced config
    private static volatile boolean cfgExcludeBots = false;
    private static volatile boolean cfgAutoScan = false;
    private static volatile int cfgChannelsFilterMode = CHANNELS_FILTER_HIDE_SELECTED;
    private static volatile Set<Long> cfgSelectedChannelIds = Collections.emptySet();
    private static volatile String cfgLang = "en";

    // Per (account:userId) scan state
    private static final Map<String, UserScanState> scanStates = new ConcurrentHashMap<>();

    // Active custom tab views
    private static final WeakHashMap<SharedMediaLayout, ChannelsLayout> layouts = new WeakHashMap<>();
    private static final WeakHashMap<SharedMediaLayout, ProfileActivity> smlToProfile = new WeakHashMap<>();
    private static final WeakHashMap<ScrollSlidingTextTabStrip, SharedMediaLayout> stripToSml = new WeakHashMap<>();

    // Reflection caches
    private static Field smlDialogIdField;
    private static Field smlProfileActivityField;
    private static Field smlMediaPagesField;
    private static Field mediaPageSelectedTypeField;
    private static Field paMediaCounterField;
    private static boolean paMediaCounterFieldChecked = false;
    private static Method paSetMediaCounterTextMethod;
    private static boolean paSetMediaCounterTextChecked = false;

    // R8-safe cached reflection for TLRPC nested classes and RequestDelegate
    private static Class<?> clsReqGetParticipant;
    private static Field fldReqChannel;
    private static Field fldReqParticipant;
    private static Field fldResParticipant;
    private static Field fldErrorText;
    private static Field fldUserDeleted;
    private static Field fldUserBot;
    private static boolean tlReflectionChecked = false;
    private static Method cmSendRequestMethod;

    private static synchronized void ensureTlReflection() {
        if (tlReflectionChecked) {
            return;
        }
        tlReflectionChecked = true;
        try {
            for (String n : new String[]{"org.telegram.tlgen.TLMethod_channels_getParticipant", "org.telegram.tgnet.TLRPC$TL_channels_getParticipant"}) {
                try {
                    clsReqGetParticipant = Class.forName(n);
                    fldReqChannel = clsReqGetParticipant.getField("channel");
                    fldReqParticipant = clsReqGetParticipant.getField("participant");
                    break;
                } catch (Throwable ignored) {}
            }
        } catch (Throwable t) {
            Log.e(TAG, "Failed to resolve TL_channels_getParticipant", t);
        }
        try {
            for (String n : new String[]{"org.telegram.tlgen.TLGen_channels_ChannelParticipant", "org.telegram.tgnet.TLRPC$TL_channels_channelParticipant"}) {
                try {
                    Class<?> clsRes = Class.forName(n);
                    fldResParticipant = clsRes.getField("participant");
                    break;
                } catch (Throwable ignored) {}
            }
        } catch (Throwable t) {
            Log.e(TAG, "Failed to resolve TL_channels_channelParticipant", t);
        }
        try {
            Class<?> clsErr = Class.forName("org.telegram.tgnet.TLRPC$TL_error");
            fldErrorText = clsErr.getField("text");
        } catch (Throwable t) {
            Log.e(TAG, "Failed to resolve TL_error", t);
        }
        try {
            for (String n : new String[]{"org.telegram.tlgen.TLGen_User", "org.telegram.tgnet.TLRPC$User"}) {
                try {
                    Class<?> clsUser = Class.forName(n);
                    fldUserDeleted = clsUser.getField("deleted");
                    fldUserBot = clsUser.getField("bot");
                    break;
                } catch (Throwable ignored) {}
            }
        } catch (Throwable t) {
            Log.e(TAG, "Failed to resolve User class", t);
        }
        try {
            for (Method m : ConnectionsManager.class.getMethods()) {
                if ("sendRequest".equals(m.getName()) && m.getParameterTypes().length == 2
                        && m.getParameterTypes()[1] == RequestDelegate.class) {
                    cmSendRequestMethod = m;
                    break;
                }
            }
        } catch (Throwable t) {
            Log.e(TAG, "Failed to resolve ConnectionsManager.sendRequest", t);
        }
    }

    private static int readIntField(Object obj, String name, int fallback) {
        if (obj == null) {
            return fallback;
        }
        try {
            Field f = obj.getClass().getField(name);
            return f.getInt(obj);
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    private static Object readObjectField(Object obj, String name) {
        if (obj == null) {
            return null;
        }
        try {
            return obj.getClass().getField(name).get(obj);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String readErrorText(Object err) {
        if (err == null) {
            return null;
        }
        try {
            if (fldErrorText != null) {
                Object val = fldErrorText.get(err);
                return val != null ? val.toString() : null;
            }
            Object val = err.getClass().getField("text").get(err);
            return val != null ? val.toString() : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean readBoolField(Object obj, Field cached, String name) {
        if (obj == null) {
            return false;
        }
        try {
            Field f = cached != null ? cached : obj.getClass().getField(name);
            return f.getBoolean(obj);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static long readLongField(Object obj, String name, long fallback) {
        if (obj == null) return fallback;
        Class<?> c = obj.getClass();
        while (c != null && c != Object.class) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.getLong(obj);
            } catch (NoSuchFieldException ignored) {
                c = c.getSuperclass();
            } catch (Throwable ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    private static boolean readBoolField(Object obj, String name) {
        if (obj == null) return false;
        Class<?> c = obj.getClass();
        while (c != null && c != Object.class) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.getBoolean(obj);
            } catch (NoSuchFieldException ignored) {
                c = c.getSuperclass();
            } catch (Throwable ignored) {
                return false;
            }
        }
        return false;
    }

    private static String readStrField(Object obj, String name) {
        if (obj == null) return null;
        Class<?> c = obj.getClass();
        while (c != null && c != Object.class) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                Object v = f.get(obj);
                return v instanceof String ? (String) v : null;
            } catch (NoSuchFieldException ignored) {
                c = c.getSuperclass();
            } catch (Throwable ignored) {
                return null;
            }
        }
        return null;
    }

    private static Object readObjField(Object obj, String name) {
        if (obj == null) return null;
        Class<?> c = obj.getClass();
        while (c != null && c != Object.class) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(obj);
            } catch (NoSuchFieldException ignored) {
                c = c.getSuperclass();
            } catch (Throwable ignored) {
                return null;
            }
        }
        return null;
    }

    private static boolean chatStaticBool(String methodName, Object chat) {
        if (chat == null) return false;
        try {
            for (Method m : ChatObject.class.getMethods()) {
                if (methodName.equals(m.getName()) && m.getParameterTypes().length == 1
                        && java.lang.reflect.Modifier.isStatic(m.getModifiers())
                        && m.getParameterTypes()[0].isInstance(chat)) {
                    return Boolean.TRUE.equals(m.invoke(null, chat));
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }

    private static Object getInputChannelCompat(Object chat) {
        if (chat == null) return null;
        try {
            for (Method m : MessagesController.class.getMethods()) {
                if ("getInputChannel".equals(m.getName()) && m.getParameterTypes().length == 1
                        && java.lang.reflect.Modifier.isStatic(m.getModifiers())
                        && m.getParameterTypes()[0].isInstance(chat)) {
                    return m.invoke(null, chat);
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static Object deserializeChatCompat(NativeByteBuffer data) {
        try {
            int ctor = data.readInt32(false);
            for (String n : new String[]{"org.telegram.tlgen.TLGen_Chat", "org.telegram.tgnet.TLRPC$Chat"}) {
                try {
                    Class<?> cls = Class.forName(n);
                    for (Method m : cls.getMethods()) {
                        if ("TLdeserialize".equals(m.getName()) && m.getParameterTypes().length == 3) {
                            return m.invoke(null, data, Integer.valueOf(ctor), Boolean.FALSE);
                        }
                    }
                } catch (Throwable ignored) {}
            }
        } catch (Throwable ignored) {}
        return null;
    }

    public static class ChannelCheckItem {
        public final long channelId;
        public final Object chat;
        public volatile int status = STATUS_PENDING;
        public volatile int joinDate = 0;
        public volatile boolean retriedFlood = false;
        public volatile String errorText = null;

        public ChannelCheckItem(Object chat) {
            this.channelId = readLongField(chat, "id", 0L);
            this.chat = chat;
        }
    }

    public static class UserScanState {
        public final int account;
        public final long userId;
        public final AtomicInteger generation = new AtomicInteger(0);
        public final List<ChannelCheckItem> items = new ArrayList<>();
        public final AtomicInteger checkedCount = new AtomicInteger(0);
        public final AtomicInteger inFlight = new AtomicInteger(0);
        public final AtomicInteger nextIndex = new AtomicInteger(0);
        public volatile boolean scanning = false;
        public volatile boolean finished = false;
        public volatile long lastFinishedAt = 0L;
        public volatile boolean notifyScheduled = false;

        public UserScanState(int account, long userId) {
            this.account = account;
            this.userId = userId;
        }
    }

    private static String userKey(int account, long userId) {
        return account + ":" + userId;
    }

    // ============================================================
    // Lifecycle & Python Bridge
    // ============================================================

    public static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        pyFlushConfig();
        try {
            unhooks.addAll(XposedBridge.hookAllMethods(SharedMediaLayout.class, "updateTabs", updateTabsHook));
            unhooks.addAll(XposedBridge.hookAllMethods(SharedMediaLayout.class, "switchToCurrentSelectedMode", switchToCurrentSelectedModeHook));
            unhooks.addAll(XposedBridge.hookAllMethods(SharedMediaLayout.class, "getCurrentListView", getCurrentListViewHook));
        } catch (Throwable t) {
            Log.e(TAG, "Failed to hook SharedMediaLayout", t);
        }
        try {
            unhooks.addAll(XposedBridge.hookAllMethods(ScrollSlidingTextTabStrip.class, "getNextPageId", getNextPageIdHook));
            unhooks.addAll(XposedBridge.hookAllMethods(ScrollSlidingTextTabStrip.class, "scrollTo", scrollToHook));
        } catch (Throwable t) {
            Log.e(TAG, "Failed to hook ScrollSlidingTextTabStrip", t);
        }
        try {
            unhooks.addAll(XposedBridge.hookAllMethods(ProfileActivity.class, "updateSelectedMediaTabText", updateCounterHook));
        } catch (Throwable t) {
            Log.e(TAG, "Failed to hook ProfileActivity", t);
        }
        Log.d(TAG, "Loaded v" + VERSION);
    }

    public static void unload() {
        loaded = false;
        for (XC_MethodHook.Unhook u : unhooks) {
            try {
                u.unhook();
            } catch (Throwable ignored) {}
        }
        unhooks.clear();
        AndroidUtilities.runOnUIThread(new Runnable() {
            @Override
            public void run() {
                for (Map.Entry<SharedMediaLayout, ChannelsLayout> e : layouts.entrySet()) {
                    SharedMediaLayout sml = e.getKey();
                    ChannelsLayout layout = e.getValue();
                    if (layout != null && layout.getParent() instanceof ViewGroup) {
                        ((ViewGroup) layout.getParent()).removeView(layout);
                    }
                    if (sml != null) {
                        sml.disableScroll(false);
                        showMediaPages(sml);
                        try {
                            sml.updateTabs(false);
                        } catch (Throwable ignored) {}
                    }
                }
                layouts.clear();
                smlToProfile.clear();
                stripToSml.clear();
            }
        });
        scanStates.clear();
        Log.d(TAG, "Unloaded");
    }

    public static void pyFlushConfig() {
        try {
            Context ctx = ApplicationLoader.applicationContext;
            if (ctx == null) {
                return;
            }
            SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            cfgExcludeBots = prefs.getBoolean("exclude_bots", false);
            cfgAutoScan = prefs.getBoolean("auto_scan", false);
            cfgChannelsFilterMode = prefs.getInt("channels_filter_mode", CHANNELS_FILTER_HIDE_SELECTED);
            cfgSelectedChannelIds = parseIdSet(prefs.getString(SELECTED_CHANNELS_KEY, ""));
            cfgLang = prefs.getString("lang", "en");
            AndroidUtilities.runOnUIThread(new Runnable() {
                @Override
                public void run() {
                    for (Map.Entry<SharedMediaLayout, ChannelsLayout> e : layouts.entrySet()) {
                        ChannelsLayout layout = e.getValue();
                        if (layout != null) {
                            layout.refreshUi(false);
                        }
                    }
                }
            });
        } catch (Throwable t) {
            Log.e(TAG, "pyFlushConfig error", t);
        }
    }

    public static void pyClearCache() {
        scanStates.clear();
        try {
            Context ctx = ApplicationLoader.applicationContext;
            if (ctx != null) {
                SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                SharedPreferences.Editor ed = prefs.edit();
                Map<String, ?> all = prefs.getAll();
                if (all != null) {
                    for (String k : all.keySet()) {
                        if (k != null && k.startsWith(CACHE_KEY_PREFIX)) {
                            ed.remove(k);
                        }
                    }
                }
                ed.apply();
            }
        } catch (Throwable t) {
            Log.e(TAG, "pyClearCache prefs error", t);
        }
        AndroidUtilities.runOnUIThread(new Runnable() {
            @Override
            public void run() {
                for (Map.Entry<SharedMediaLayout, ChannelsLayout> e : layouts.entrySet()) {
                    ChannelsLayout layout = e.getValue();
                    if (layout != null) {
                        layout.refreshUi(false);
                    }
                }
            }
        });
    }

    private static void loadUserCacheIfNeeded(UserScanState state) {
        if (state == null) {
            return;
        }
        synchronized (state) {
            if (!state.items.isEmpty() || state.finished) {
                return;
            }
        }
        try {
            Context ctx = ApplicationLoader.applicationContext;
            if (ctx == null) {
                return;
            }
            SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            String json = prefs.getString(CACHE_KEY_PREFIX + state.account + "_" + state.userId, null);
            if (TextUtils.isEmpty(json)) {
                return;
            }
            JSONArray arr = new JSONArray(json);
            MessagesController mc = MessagesController.getInstance(state.account);
            List<ChannelCheckItem> loadedItems = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) {
                    continue;
                }
                long cid = o.optLong("cid", 0L);
                if (cid == 0L) {
                    continue;
                }
                Object chat = getChatCompat(mc, cid);
                if (chat == null) {
                    continue;
                }
                ChannelCheckItem it = new ChannelCheckItem(chat);
                it.status = o.optInt("st", STATUS_PENDING);
                it.joinDate = o.optInt("dt", 0);
                String err = o.optString("err", "");
                if (!err.isEmpty()) {
                    it.errorText = err;
                }
                if (it.status != STATUS_NO_ACCESS) {
                    loadedItems.add(it);
                }
            }
            if (!loadedItems.isEmpty()) {
                synchronized (state) {
                    if (state.items.isEmpty()) {
                        state.items.addAll(loadedItems);
                        state.finished = true;
                        state.lastFinishedAt = 0L; // Trigger silent background refresh on open
                    }
                }
            }
        } catch (Throwable t) {
            Log.e(TAG, "loadUserCache error", t);
        }
    }

    private static void saveUserCacheAsync(final UserScanState state) {
        if (state == null) {
            return;
        }
        final List<ChannelCheckItem> snapshot;
        synchronized (state) {
            snapshot = new ArrayList<>(state.items);
        }
        cacheExecutor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    Context ctx = ApplicationLoader.applicationContext;
                    if (ctx == null) {
                        return;
                    }
                    JSONArray arr = new JSONArray();
                    for (int i = 0; i < snapshot.size(); i++) {
                        ChannelCheckItem it = snapshot.get(i);
                        if (it == null || it.status == STATUS_NO_ACCESS || it.status == STATUS_PENDING) {
                            continue;
                        }
                        JSONObject o = new JSONObject();
                        o.put("cid", it.channelId);
                        o.put("st", it.status);
                        o.put("dt", it.joinDate);
                        if (!TextUtils.isEmpty(it.errorText)) {
                            o.put("err", it.errorText);
                        }
                        arr.put(o);
                    }
                    SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                    SharedPreferences.Editor ed = prefs.edit();
                    String suffix = state.account + "_" + state.userId;
                    String targetKey = CACHE_KEY_PREFIX + suffix;
                    ed.putString(targetKey, arr.toString());
                    ed.putLong(CACHE_TS_KEY_PREFIX + suffix, System.currentTimeMillis());

                    // Evict oldest cache entry when exceeding MAX_CACHED_USERS
                    Map<String, ?> all = prefs.getAll();
                    if (all != null) {
                        int count = 0;
                        String oldestKey = null;
                        long oldestTs = Long.MAX_VALUE;
                        for (String k : all.keySet()) {
                            if (k != null && k.startsWith(CACHE_KEY_PREFIX) && !k.startsWith(CACHE_TS_KEY_PREFIX)) {
                                count++;
                                if (!k.equals(targetKey)) {
                                    String entrySuffix = k.substring(CACHE_KEY_PREFIX.length());
                                    long ts = 0L;
                                    Object tsObj = all.get(CACHE_TS_KEY_PREFIX + entrySuffix);
                                    if (tsObj instanceof Long) {
                                        ts = (Long) tsObj;
                                    }
                                    if (oldestKey == null || ts < oldestTs) {
                                        oldestTs = ts;
                                        oldestKey = k;
                                    }
                                }
                            }
                        }
                        if (count > MAX_CACHED_USERS && oldestKey != null) {
                            String oldestSuffix = oldestKey.substring(CACHE_KEY_PREFIX.length());
                            ed.remove(oldestKey);
                            ed.remove(CACHE_TS_KEY_PREFIX + oldestSuffix);
                        }
                    }
                    ed.apply();
                } catch (Throwable t) {
                    Log.e(TAG, "saveUserCache error", t);
                }
            }
        });
    }

    // ============================================================
    // Admin Channel Discovery & Participant Checks
    // ============================================================

    private static Set<Long> parseIdSet(String raw) {
        HashSet<Long> set = new HashSet<>();
        if (TextUtils.isEmpty(raw)) {
            return set;
        }
        String[] parts = raw.split(",");
        for (int i = 0; i < parts.length; i++) {
            String p = parts[i].trim();
            if (p.isEmpty()) {
                continue;
            }
            try {
                set.add(Long.parseLong(p));
            } catch (Throwable ignored) {}
        }
        return set;
    }

    private static String serializeIdSet(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (Long id : ids) {
            if (id == null) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(id);
        }
        return sb.toString();
    }

    private static boolean isChannelAllowedByFilter(long channelId) {
        Set<Long> selected = cfgSelectedChannelIds;
        if (cfgChannelsFilterMode == CHANNELS_FILTER_ONLY_SELECTED) {
            return selected.contains(channelId);
        }
        return !selected.contains(channelId);
    }

    public static void pyOpenChannelPicker() {
        AndroidUtilities.runOnUIThread(new Runnable() {
            @Override
            public void run() {
                try {
                    BaseFragment last = LaunchActivity.getLastFragment();
                    if (last != null) {
                        last.presentFragment(new ChannelPickerFragment(last.getCurrentAccount()));
                    }
                } catch (Throwable t) {
                    Log.e(TAG, "pyOpenChannelPicker error", t);
                }
            }
        });
    }

    private static void mergeAdminChat(int account, Map<Long, Object> target, Object chat) {
        if (!isMyAdminChannel(chat)) {
            return;
        }
        long id = readLongField(chat, "id", 0L);
        Object prev = target.get(id);
        if (prev == null || getChannelSubscribersCount(account, chat) > getChannelSubscribersCount(account, prev)) {
            target.put(id, chat);
        }
    }

    private static List<Object> sortAdminChannels(final int account, Map<Long, Object> map) {
        ArrayList<Object> list = new ArrayList<>(map.values());
        Collections.sort(list, new Comparator<Object>() {
            @Override
            public int compare(Object a, Object b) {
                int ca = getChannelSubscribersCount(account, a);
                int cb = getChannelSubscribersCount(account, b);
                if (ca != cb) {
                    return cb - ca;
                }
                String ta = readStrField(a, "title");
                String tb = readStrField(b, "title");
                if (ta == null) ta = "";
                if (tb == null) tb = "";
                return ta.compareToIgnoreCase(tb);
            }
        });
        return list;
    }

    private static List<Object> getAllAdminChannels(final int account) {
        LinkedHashMap<Long, Object> result = new LinkedHashMap<>();
        MessagesController mc = MessagesController.getInstance(account);
        if (mc == null) {
            return new ArrayList<>();
        }
        try {
            Map<Long, ?> chatsMap = mc.getChats();
            if (chatsMap != null) {
                for (Object chat : chatsMap.values()) {
                    mergeAdminChat(account, result, chat);
                }
            }
        } catch (Throwable ignored) {}

        try {
            ArrayList<?> dialogs = mc.getAllDialogs();
            if (dialogs != null) {
                for (int i = 0; i < dialogs.size(); i++) {
                    Object d = dialogs.get(i);
                    long did = readLongField(d, "id", 0L);
                    if (d == null || did >= 0) {
                        continue;
                    }
                    long chatId = -did;
                    Object chat = getChatCompat(mc, chatId);
                    mergeAdminChat(account, result, chat);
                }
            }
        } catch (Throwable ignored) {}

        return sortAdminChannels(account, result);
    }

    private static void loadAllAdminChannelsWithStorage(final int account, final List<Object> seed, final ChannelsCallback callback) {
        try {
            final MessagesStorage ms = MessagesStorage.getInstance(account);
            Object sq = getStorageQueueCompat(ms);
            if (sq == null) {
                return;
            }
            postToQueueCompat(sq, new Runnable() {
                @Override
                public void run() {
                    final LinkedHashMap<Long, Object> merged = new LinkedHashMap<>();
                    if (seed != null) {
                        for (int i = 0; i < seed.size(); i++) {
                            mergeAdminChat(account, merged, seed.get(i));
                        }
                    }
                    SQLiteCursor cursor = null;
                    try {
                        SQLiteDatabase db = ms.getDatabase();
                        if (db != null) {
                            cursor = db.queryFinalized("SELECT data FROM chats");
                            while (cursor != null && cursor.next()) {
                                NativeByteBuffer data = null;
                                try {
                                    data = cursor.byteBufferValue(0);
                                    if (data != null) {
                                        Object chat = deserializeChatCompat(data);
                                        mergeAdminChat(account, merged, chat);
                                    }
                                } catch (Throwable ignored) {
                                } finally {
                                    if (data != null) {
                                        data.reuse();
                                    }
                                }
                            }
                        }
                    } catch (Throwable t) {
                        Log.w(TAG, "storage chats query failed", t);
                    } finally {
                        if (cursor != null) {
                            try {
                                cursor.dispose();
                            } catch (Throwable ignored) {}
                        }
                    }
                    final List<Object> sorted = sortAdminChannels(account, merged);
                    AndroidUtilities.runOnUIThread(new Runnable() {
                        @Override
                        public void run() {
                            callback.onLoaded(sorted);
                        }
                    });
                }
            });
        } catch (Throwable t) {
            Log.w(TAG, "loadAllAdminChannelsWithStorage failed", t);
        }
    }

    private interface ChannelsCallback {
        void onLoaded(List<Object> channels);
    }

    private static boolean hasAnyAdminChannel(int account) {
        MessagesController mc = MessagesController.getInstance(account);
        if (mc == null) {
            return false;
        }
        try {
            Map<Long, ?> chatsMap = mc.getChats();
            if (chatsMap != null) {
                for (Object chat : chatsMap.values()) {
                    if (isMyAdminChannel(chat) && isChannelAllowedByFilter(readLongField(chat, "id", 0L))) {
                        return true;
                    }
                }
            }
        } catch (Throwable ignored) {}
        try {
            ArrayList<?> dialogs = mc.getAllDialogs();
            if (dialogs != null) {
                for (int i = 0; i < dialogs.size(); i++) {
                    Object d = dialogs.get(i);
                    long did = readLongField(d, "id", 0L);
                    if (d == null || did >= 0) {
                        continue;
                    }
                    Object chat = getChatCompat(mc, -did);
                    if (isMyAdminChannel(chat) && isChannelAllowedByFilter(readLongField(chat, "id", 0L))) {
                        return true;
                    }
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }

    private static List<Object> getAdminChannels(int account) {
        List<Object> all = getAllAdminChannels(account);
        ArrayList<Object> filtered = new ArrayList<>(all.size());
        for (int i = 0; i < all.size(); i++) {
            Object ch = all.get(i);
            if (isChannelAllowedByFilter(readLongField(ch, "id", 0L))) {
                filtered.add(ch);
            }
        }
        return filtered;
    }

    private static boolean isMyAdminChannel(Object chat) {
        if (chat == null) {
            return false;
        }
        if (!chatStaticBool("isChannelAndNotMegaGroup", chat) || !readBoolField(chat, "broadcast") || chatStaticBool("isMegagroup", chat)) {
            return false;
        }
        if (chatStaticBool("isForum", chat) || readBoolField(chat, "forum") || chatStaticBool("isCommunity", chat) || chatStaticBool("isMonoForum", chat)) {
            return false;
        }
        if (chatStaticBool("isNotInChat", chat)) {
            return false;
        }
        return readBoolField(chat, "creator") || chatStaticBool("hasAdminRights", chat) || readObjField(chat, "admin_rights") != null;
    }

    private static boolean isPresentStatus(int status) {
        return status == STATUS_CREATOR || status == STATUS_ADMIN || status == STATUS_MEMBER;
    }

    private static boolean isAbsentStatus(int status) {
        return status == STATUS_LEFT || status == STATUS_NOT_MEMBER || status == STATUS_BANNED;
    }

    private static void ensureScanStarted(int account, long userId, boolean force) {
        if (!loaded || userId <= 0) {
            return;
        }
        String key = userKey(account, userId);
        UserScanState state = scanStates.get(key);
        if (state == null) {
            state = new UserScanState(account, userId);
            UserScanState prev = scanStates.putIfAbsent(key, state);
            if (prev != null) {
                state = prev;
            }
        }
        loadUserCacheIfNeeded(state);
        long now = System.currentTimeMillis();
        synchronized (state) {
            if (!force) {
                if (state.scanning) {
                    return;
                }
                if (state.finished && state.lastFinishedAt > 0L && (now - state.lastFinishedAt) < CACHE_TTL_MS) {
                    return;
                }
            }
            List<Object> adminChannels = getAdminChannels(account);
            int gen = state.generation.incrementAndGet();

            // Preserve cached items in-place so UI does not flicker while refreshing
            LinkedHashMap<Long, ChannelCheckItem> prevMap = new LinkedHashMap<>();
            for (int i = 0; i < state.items.size(); i++) {
                ChannelCheckItem old = state.items.get(i);
                if (old != null) {
                    prevMap.put(old.channelId, old);
                }
            }
            List<ChannelCheckItem> nextItems = new ArrayList<>();
            for (int i = 0; i < adminChannels.size(); i++) {
                Object ch = adminChannels.get(i);
                ChannelCheckItem existing = prevMap.get(readLongField(ch, "id", 0L));
                if (existing != null) {
                    ChannelCheckItem kept = new ChannelCheckItem(ch);
                    kept.status = existing.status;
                    kept.joinDate = existing.joinDate;
                    kept.errorText = existing.errorText;
                    nextItems.add(kept);
                } else {
                    nextItems.add(new ChannelCheckItem(ch));
                }
            }
            boolean hadItems = !state.items.isEmpty();
            state.items.clear();
            state.items.addAll(nextItems);
            state.checkedCount.set(0);
            state.inFlight.set(0);
            state.nextIndex.set(0);
            state.finished = hadItems;
            if (state.items.isEmpty()) {
                state.scanning = false;
                state.finished = true;
                state.lastFinishedAt = now;
                scheduleNotify(account, userId, state);
                return;
            }
            state.scanning = true;
            scheduleNotify(account, userId, state);
            pumpQueue(state, gen);
        }
    }

    private static void pumpQueue(final UserScanState state, final int gen) {
        if (!loaded || state.generation.get() != gen) {
            return;
        }
        final MessagesController mc = MessagesController.getInstance(state.account);
        final ConnectionsManager cm = ConnectionsManager.getInstance(state.account);
        if (mc == null || cm == null) {
            finishScan(state, gen);
            return;
        }
        final Object userPeer = getInputPeerCompat(mc, state.userId);
        String _upName = userPeer == null ? "" : userPeer.getClass().getSimpleName();
        if (userPeer == null || "TL_inputPeerEmpty".equals(_upName) || "TLGen_InputPeer_inputPeerEmpty".equals(_upName)) {
            finishScan(state, gen);
            return;
        }

        while (state.inFlight.get() < MAX_CONCURRENT_REQUESTS) {
            final int idx = state.nextIndex.getAndIncrement();
            final ChannelCheckItem item;
            synchronized (state) {
                if (idx >= state.items.size()) {
                    break;
                }
                item = state.items.get(idx);
            }
            sendCheckRequest(state, gen, item, mc, cm, userPeer);
        }

        if (state.inFlight.get() == 0 && state.nextIndex.get() >= state.items.size()) {
            finishScan(state, gen);
        }
    }

    private static void sendCheckRequest(
            final UserScanState state,
            final int gen,
            final ChannelCheckItem item,
            final MessagesController mc,
            final ConnectionsManager cm,
            final Object userPeer
    ) {
        ensureTlReflection();
        Object inputChannel = getInputChannelCompat(item.chat);
        if (inputChannel == null || "TL_inputChannelEmpty".equals(inputChannel.getClass().getSimpleName())) {
            item.status = STATUS_NO_ACCESS;
            state.checkedCount.incrementAndGet();
            scheduleNotify(state.account, state.userId, state);
            return;
        }
        if (clsReqGetParticipant == null || fldReqChannel == null || fldReqParticipant == null || cmSendRequestMethod == null) {
            item.status = STATUS_ERROR;
            item.errorText = str("api_unavailable");
            state.checkedCount.incrementAndGet();
            scheduleNotify(state.account, state.userId, state);
            return;
        }

        final TLObject req;
        try {
            req = (TLObject) clsReqGetParticipant.getDeclaredConstructor().newInstance();
            fldReqChannel.set(req, inputChannel);
            fldReqParticipant.set(req, userPeer);
        } catch (Throwable t) {
            item.status = STATUS_ERROR;
            item.errorText = t.getClass().getSimpleName();
            state.checkedCount.incrementAndGet();
            scheduleNotify(state.account, state.userId, state);
            return;
        }

        final Object delegateProxy = Proxy.newProxyInstance(
                RequestDelegate.class.getClassLoader(),
                new Class<?>[] { RequestDelegate.class },
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        if (!"run".equals(method.getName()) || args == null || args.length < 2) {
                            return null;
                        }
                        handleParticipantResponse(state, gen, item, mc, cm, userPeer, args[0], args[1]);
                        return null;
                    }
                }
        );

        state.inFlight.incrementAndGet();
        try {
            cmSendRequestMethod.invoke(cm, req, delegateProxy);
        } catch (Throwable t) {
            state.inFlight.decrementAndGet();
            item.status = STATUS_ERROR;
            item.errorText = t.getClass().getSimpleName();
            state.checkedCount.incrementAndGet();
            scheduleNotify(state.account, state.userId, state);
            pumpQueue(state, gen);
        }
    }

    private static void handleParticipantResponse(
            final UserScanState state,
            final int gen,
            final ChannelCheckItem item,
            final MessagesController mc,
            final ConnectionsManager cm,
            final Object userPeer,
            final Object response,
            final Object error
    ) {
        if (!loaded || state.generation.get() != gen) {
            return;
        }
        long retryDelayMs = 0L;
        String _respName = response == null ? "" : response.getClass().getSimpleName();
        if (error == null && response != null && ("TL_channels_channelParticipant".equals(_respName) || "TLGen_channels_ChannelParticipant".equals(_respName))) {
            Object p = null;
            try {
                p = fldResParticipant != null
                        ? fldResParticipant.get(response)
                        : response.getClass().getField("participant").get(response);
            } catch (Throwable ignored) {}
            if (p != null) {
                String pName = p.getClass().getSimpleName();
                int date = readIntField(p, "date", 0);
                if ("TL_channelParticipantCreator".equals(pName)) {
                    item.status = STATUS_CREATOR;
                    item.joinDate = date;
                } else if ("TL_channelParticipantAdmin".equals(pName) || readObjectField(p, "admin_rights") != null) {
                    item.status = STATUS_ADMIN;
                    item.joinDate = date;
                } else if ("TL_channelParticipantBanned".equals(pName)) {
                    item.status = STATUS_BANNED;
                    item.joinDate = date;
                } else if ("TL_channelParticipantLeft".equals(pName)) {
                    item.status = STATUS_LEFT;
                    item.joinDate = date;
                } else {
                    item.status = STATUS_MEMBER;
                    item.joinDate = date;
                }
            } else {
                item.status = STATUS_NOT_MEMBER;
            }
        } else if (error != null) {
            String err = readErrorText(error);
            if (!"USER_NOT_PARTICIPANT".equals(err)) {
                Log.w(TAG, "check cid=" + item.channelId + " err=" + err);
            }
            if ("USER_NOT_PARTICIPANT".equals(err)) {
                item.status = STATUS_NOT_MEMBER;
            } else if (err != null && (err.startsWith("CHAT_ADMIN_REQUIRED")
                    || err.startsWith("CHANNEL_PRIVATE")
                    || err.startsWith("CHANNEL_INVALID")
                    || err.startsWith("COMMUNITY_ID_INVALID"))) {
                item.status = STATUS_NO_ACCESS;
            } else if (err != null && err.startsWith("FLOOD_WAIT_") && !item.retriedFlood) {
                int waitSec = parseFloodWaitSeconds(err);
                if (waitSec > 0 && waitSec <= 30) {
                    item.retriedFlood = true;
                    retryDelayMs = waitSec * 1000L + 500L;
                } else {
                    item.status = STATUS_ERROR;
                    item.errorText = err;
                }
            } else {
                item.status = STATUS_ERROR;
                item.errorText = err;
            }
        } else {
            item.status = STATUS_ERROR;
        }

        if (retryDelayMs > 0L) {
            AndroidUtilities.runOnUIThread(new Runnable() {
                @Override
                public void run() {
                    state.inFlight.decrementAndGet();
                    if (!loaded || state.generation.get() != gen) {
                        return;
                    }
                    sendCheckRequest(state, gen, item, mc, cm, userPeer);
                }
            }, retryDelayMs);
            return;
        }

        state.inFlight.decrementAndGet();
        state.checkedCount.incrementAndGet();
        scheduleNotify(state.account, state.userId, state);
        pumpQueue(state, gen);
    }

    private static int parseFloodWaitSeconds(String err) {
        try {
            String num = err.substring("FLOOD_WAIT_".length()).trim();
            return Integer.parseInt(num);
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static void finishScan(UserScanState state, int gen) {
        synchronized (state) {
            if (state.generation.get() != gen) {
                return;
            }
            state.scanning = false;
            state.finished = true;
            state.lastFinishedAt = System.currentTimeMillis();
        }
        saveUserCacheAsync(state);
        scheduleNotify(state.account, state.userId, state);
    }

    private static void scheduleNotify(final int account, final long userId, final UserScanState state) {
        if (state.notifyScheduled) {
            return;
        }
        state.notifyScheduled = true;
        AndroidUtilities.runOnUIThread(new Runnable() {
            @Override
            public void run() {
                state.notifyScheduled = false;
                for (Map.Entry<SharedMediaLayout, ChannelsLayout> e : layouts.entrySet()) {
                    SharedMediaLayout sml = e.getKey();
                    ChannelsLayout layout = e.getValue();
                    if (layout != null && layout.account == account && layout.userId == userId) {
                        layout.refreshUi(false);
                        if (isOurTabActive(sml)) {
                            BaseFragment pa = getProfileActivity(sml);
                            if (pa instanceof ProfileActivity) {
                                updateProfileCounter((ProfileActivity) pa, sml, userId);
                            }
                        }
                    }
                }
            }
        }, 80);
    }

    // ============================================================
    // Xposed Hooks & Tab Delegate Interception
    // ============================================================

    private static final XC_MethodHook updateTabsHook = new XC_MethodHook() {
        @Override
        public void afterHookedMethod(MethodHookParam param) {
            if (!loaded) {
                return;
            }
            try {
                SharedMediaLayout sml = (SharedMediaLayout) param.thisObject;
                long dialogId = getDialogId(sml);
                if (dialogId <= 0 || UserObject.isService(dialogId) || UserObject.isReplyUser(dialogId)) {
                    return; // Private user profiles only, skip service/reply dialogs
                }
                int account = getAccount(sml);
                if (dialogId == UserConfig.getInstance(account).getClientUserId()) {
                    return; // Skip own profile
                }
                MessagesController mc = MessagesController.getInstance(account);
                if (mc == null) {
                    return;
                }
                ensureTlReflection();
                Object user = getUserCompat(mc, dialogId);
                if (user == null || readBoolField(user, fldUserDeleted, "deleted")) {
                    return;
                }
                if (cfgExcludeBots && readBoolField(user, fldUserBot, "bot")) {
                    return;
                }
                if (!hasAnyAdminChannel(account)) {
                    return;
                }

                ScrollSlidingTextTabStrip tabStrip = sml.scrollSlidingTextTabStrip;
                if (tabStrip != null) {
                    stripToSml.put(tabStrip, sml);
                    if (!tabStrip.hasTab(TAB_ID)) {
                        tabStrip.addTextTab(TAB_ID, str("tab_label"));
                        tabStrip.finishAddingTabs();
                    }
                    if (isOurTabActive(sml)) {
                        tabStrip.selectTabWithId(TAB_ID, 1.0f);
                        if (layouts.get(sml) == null) {
                            onOurTabSelected(sml);
                        } else {
                            BaseFragment pa = getProfileActivity(sml);
                            if (pa instanceof ProfileActivity) {
                                updateProfileCounter((ProfileActivity) pa, sml, dialogId);
                            }
                        }
                    }
                }

                if (cfgAutoScan) {
                    ensureScanStarted(account, dialogId, false);
                }
            } catch (Throwable t) {
                Log.e(TAG, "updateTabsHook error", t);
            }
        }
    };

    private static final XC_MethodHook switchToCurrentSelectedModeHook = new XC_MethodHook() {
        @Override
        public void beforeHookedMethod(MethodHookParam param) {
            if (!loaded) {
                return;
            }
            try {
                SharedMediaLayout sml = (SharedMediaLayout) param.thisObject;
                View[] pages = getMediaPages(sml);
                if (pages == null || pages.length == 0) {
                    return;
                }
                if (mediaPageSelectedTypeField == null) {
                    mediaPageSelectedTypeField = SharedMediaLayout.MediaPage.class.getDeclaredField("selectedType");
                    mediaPageSelectedTypeField.setAccessible(true);
                }
                boolean animated = param.args != null && param.args.length > 0 && Boolean.TRUE.equals(param.args[0]);
                int a = animated ? 1 : 0;
                if (a < pages.length && pages[a] != null) {
                    int st = mediaPageSelectedTypeField.getInt(pages[a]);
                    if (st == TAB_ID || st < 0) {
                        param.setResult(null);
                        return;
                    }
                }
                for (int i = 0; i < pages.length; i++) {
                    if (pages[i] != null && mediaPageSelectedTypeField.getInt(pages[i]) == TAB_ID) {
                        if (i == a || isOurTabActive(sml)) {
                            param.setResult(null);
                            return;
                        }
                        int safeType = (a < pages.length && pages[a] != null)
                                ? mediaPageSelectedTypeField.getInt(pages[a]) : 0;
                        if (safeType == TAB_ID || safeType < 0) safeType = 0;
                        mediaPageSelectedTypeField.setInt(pages[i], safeType);
                    }
                }
            } catch (Throwable ignored) {}
        }
    };

    private static final XC_MethodHook getCurrentListViewHook = new XC_MethodHook() {
        @Override
        public void beforeHookedMethod(MethodHookParam param) {
            if (!loaded) {
                return;
            }
            try {
                SharedMediaLayout sml = (SharedMediaLayout) param.thisObject;
                if (isOurTabActive(sml)) {
                    ChannelsLayout layout = layouts.get(sml);
                    if (layout != null) {
                        param.setResult(layout.listView);
                    }
                }
            } catch (Throwable ignored) {}
        }
    };

    private static final XC_MethodHook getNextPageIdHook = new XC_MethodHook() {
        @Override
        public void afterHookedMethod(MethodHookParam param) {
            if (!loaded) {
                return;
            }
            try {
                ScrollSlidingTextTabStrip strip = (ScrollSlidingTextTabStrip) param.thisObject;
                if (strip.getCurrentTabId() == TAB_ID) {
                    param.setResult(-1);
                } else {
                    Object res = param.getResult();
                    if (res instanceof Integer && ((Integer) res) == TAB_ID) {
                        param.setResult(-1);
                    }
                }
            } catch (Throwable ignored) {}
        }
    };

    private static final XC_MethodHook updateCounterHook = new XC_MethodHook() {
        @Override
        public void beforeHookedMethod(MethodHookParam param) {
            if (!loaded) {
                return;
            }
            try {
                ProfileActivity pa = (ProfileActivity) param.thisObject;
                SharedMediaLayout sml = pa.sharedMediaLayout;
                if (sml != null) {
                    smlToProfile.put(sml, pa);
                }
                if (isOurTabActive(sml)) {
                    long dialogId = getDialogId(sml);
                    updateProfileCounter(pa, sml, dialogId);
                    param.setResult(null);
                }
            } catch (Throwable ignored) {}
        }

        @Override
        public void afterHookedMethod(MethodHookParam param) {
            if (!loaded) {
                return;
            }
            try {
                ProfileActivity pa = (ProfileActivity) param.thisObject;
                SharedMediaLayout sml = pa.sharedMediaLayout;
                if (sml != null) {
                    smlToProfile.put(sml, pa);
                }
                if (isOurTabActive(sml)) {
                    long dialogId = getDialogId(sml);
                    updateProfileCounter(pa, sml, dialogId);
                }
            } catch (Throwable ignored) {}
        }
    };

    private static boolean isOurTabActive(SharedMediaLayout sml) {
        if (sml == null) {
            return false;
        }
        ChannelsLayout layout = layouts.get(sml);
        if (layout != null && layout.getVisibility() == View.VISIBLE) {
            return true;
        }
        return sml.scrollSlidingTextTabStrip != null && sml.scrollSlidingTextTabStrip.getCurrentTabId() == TAB_ID;
    }

    private static final XC_MethodHook scrollToHook = new XC_MethodHook() {
        @Override
        public void beforeHookedMethod(MethodHookParam param) {
            if (!loaded || param.args == null || param.args.length < 1 || !(param.args[0] instanceof Integer)) {
                return;
            }
            ScrollSlidingTextTabStrip strip = (ScrollSlidingTextTabStrip) param.thisObject;
            SharedMediaLayout sml = stripToSml.get(strip);
            if (sml == null) {
                return;
            }
            int id = (Integer) param.args[0];
            if (id == TAB_ID) {
                Log.d(TAG, "scrollTo intercepted id=" + id);
                onOurTabSelected(sml);
                param.setResult(null);
            } else {
                ChannelsLayout layout = layouts.get(sml);
                if (layout != null && layout.getVisibility() == View.VISIBLE) {
                    // When switching to ExteraWall (1099), let ExteraWall manage mediaPages visibility
                    onOtherTabSelected(sml, true, id != 1099);
                }
            }
        }
    };

    private static void hideOtherPluginOverlays(SharedMediaLayout sml, ChannelsLayout ourLayout) {
        if (sml == null) {
            return;
        }
        int count = sml.getChildCount();
        for (int i = 0; i < count; i++) {
            View child = sml.getChildAt(i);
            if (child == null || child == ourLayout || child == sml.scrollSlidingTextTabStrip) {
                continue;
            }
            String clsName = child.getClass().getName();
            if (clsName.startsWith("com.exteraplugins.") && child.getVisibility() == View.VISIBLE) {
                child.setVisibility(View.GONE);
            }
        }
    }

    private static void onOurTabSelected(final SharedMediaLayout sml) {
        Runnable r = new Runnable() {
            @Override
            public void run() {
                try {
                    sml.disableScroll(true);
                    final long userId = getDialogId(sml);
                    final int account = getAccount(sml);
                    BaseFragment pa = getProfileActivity(sml);

                    ChannelsLayout layout = layouts.get(sml);
                    boolean created = false;
                    if (layout == null) {
                        layout = new ChannelsLayout(sml.getContext(), userId, account, pa);
                        layouts.put(sml, layout);
                        sml.addView(layout, LayoutHelper.createFrameMatchParent());
                        created = true;
                    }

                    boolean wasVisible = !created && layout.getVisibility() == View.VISIBLE && layout.getAlpha() > 0.9f;
                    hideMediaPages(sml);
                    hideOtherPluginOverlays(sml, layout);
                    layout.animate().cancel();
                    layout.setVisibility(View.VISIBLE);
                    layout.bringToFront();
                    if (!wasVisible) {
                        layout.setAlpha(0f);
                        layout.setTranslationX(AndroidUtilities.dp(36));
                        layout.animate()
                                .alpha(1f)
                                .translationX(0f)
                                .setDuration(220)
                                .setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT)
                                .start();
                    } else {
                        layout.setAlpha(1f);
                        layout.setTranslationX(0f);
                    }
                    if (sml.scrollSlidingTextTabStrip != null) {
                        sml.scrollSlidingTextTabStrip.selectTabWithId(TAB_ID, 1.0f);
                        sml.scrollSlidingTextTabStrip.bringToFront();
                    }
                    layout.requestLayout();
                    sml.requestLayout();

                    Log.d(TAG, "onOurTabSelected uid=" + userId + " acc=" + account + " w=" + sml.getWidth() + " h=" + sml.getHeight() + " children=" + sml.getChildCount());
                    ensureScanStarted(account, userId, false);
                    layout.refreshUi(false);

                    if (pa instanceof ProfileActivity) {
                        final ProfileActivity profile = (ProfileActivity) pa;
                        profile.scrollToSharedMedia(true);
                        updateProfileCounter(profile, sml, userId);
                        AndroidUtilities.runOnUIThread(new Runnable() {
                            @Override
                            public void run() {
                                if (isOurTabActive(sml)) {
                                    if (sml.scrollSlidingTextTabStrip != null) {
                                        sml.scrollSlidingTextTabStrip.selectTabWithId(TAB_ID, 1.0f);
                                    }
                                    updateProfileCounter(profile, sml, userId);
                                }
                            }
                        }, 150);
                    }
                } catch (Throwable t) {
                    Log.e(TAG, "onOurTabSelected error", t);
                }
            }
        };
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            r.run();
        } else {
            AndroidUtilities.runOnUIThread(r);
        }
    }

    private static void onOtherTabSelected(final SharedMediaLayout sml, final boolean force, final boolean restoreMediaPages) {
        Runnable r = new Runnable() {
            @Override
            public void run() {
                try {
                    if (!force && sml.scrollSlidingTextTabStrip != null && sml.scrollSlidingTextTabStrip.getCurrentTabId() == TAB_ID) {
                        return;
                    }
                    sml.disableScroll(false);
                    if (restoreMediaPages) {
                        showMediaPages(sml);
                    }
                    final ChannelsLayout layout = layouts.get(sml);
                    if (layout != null && layout.getVisibility() == View.VISIBLE) {
                        layout.animate().cancel();
                        layout.animate()
                                .alpha(0f)
                                .translationX(AndroidUtilities.dp(28))
                                .setDuration(160)
                                .setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT)
                                .withEndAction(new Runnable() {
                                    @Override
                                    public void run() {
                                        if (sml.scrollSlidingTextTabStrip == null || sml.scrollSlidingTextTabStrip.getCurrentTabId() != TAB_ID) {
                                            layout.setVisibility(View.GONE);
                                            layout.setAlpha(1f);
                                            layout.setTranslationX(0f);
                                        }
                                    }
                                })
                                .start();
                    }
                    BaseFragment pa = getProfileActivity(sml);
                    if (pa instanceof ProfileActivity) {
                        ((ProfileActivity) pa).updateSelectedMediaTabText();
                    }
                } catch (Throwable t) {
                    Log.e(TAG, "onOtherTabSelected error", t);
                }
            }
        };
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            r.run();
        } else {
            AndroidUtilities.runOnUIThread(r);
        }
    }

    // ============================================================
    // Shape Helpers
    // ============================================================

    private static Drawable makeRipple(int bgColor, int rippleColor, float radiusDp, int strokeColor) {
        float r = AndroidUtilities.dp(radiusDp);
        GradientDrawable content = new GradientDrawable();
        content.setColor(bgColor);
        content.setCornerRadius(r);
        if (strokeColor != 0) {
            content.setStroke(AndroidUtilities.dp(1), strokeColor);
        }
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(0xFFFFFFFF);
        mask.setCornerRadius(r);
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, mask);
    }

    // ============================================================
    // UI: ChannelsLayout
    // ============================================================

    public static class ChannelsLayout extends FrameLayout {
        public final long userId;
        public final int account;
        public final BaseFragment parentFragment;
        public final RecyclerListView listView;

        private final LinearLayout cardView;
        private final LinearLayout headerBar;
        private final View headerDivider;
        private final TextView pillAll;
        private final TextView pillPresent;
        private final TextView pillAbsent;
        private final View indAll;
        private final View indPresent;
        private final View indAbsent;
        private final FrameLayout refreshContainer;
        private final RefreshProgressRingView refreshRing;
        private final ImageView refreshBtn;
        private final FrameLayout emptyContainer;
        private final TextView emptyTitle;
        private final TextView emptySubtitle;
        private final TextView emptyAction;
        private final ChannelsAdapter adapter;
        private final GestureDetector swipeDetector;

        private int activeFilter;
        private int lastTopInset = 0;
        private final List<ChannelCheckItem> visibleItems = new ArrayList<>();

        private int computeTopInset() {
            int top = 0;
            try {
                if (getParent() instanceof SharedMediaLayout) {
                    SharedMediaLayout sml = (SharedMediaLayout) getParent();
                    View strip = sml.scrollSlidingTextTabStrip;
                    if (strip != null) {
                        if (strip.getBottom() > 0) {
                            top = strip.getBottom() + Math.round(strip.getTranslationY());
                        } else if (strip.getMeasuredHeight() > 0) {
                            top = strip.getMeasuredHeight();
                        }
                    }
                }
            } catch (Throwable ignored) {}
            return Math.max(AndroidUtilities.dp(48), top);
        }

        public ChannelsLayout(Context context, long userId, int account, BaseFragment parentFragment) {
            super(context);
            this.userId = userId;
            this.account = account;
            this.parentFragment = parentFragment;
            this.activeFilter = FILTER_ALL;

            int bgGray = Theme.getColor(Theme.key_windowBackgroundGray);
            int bgCard = Theme.getColor(Theme.key_windowBackgroundWhite);
            setBackgroundColor(bgGray);
            int topTabOffset = AndroidUtilities.dp(50);
            int sideMargin = AndroidUtilities.dp(12);
            int cardRadius = AndroidUtilities.dp(16);
            int bottomMargin = AndroidUtilities.navigationBarHeight + AndroidUtilities.dp(16);

            cardView = new LinearLayout(context);
            cardView.setOrientation(LinearLayout.VERTICAL);
            GradientDrawable cardBg = new GradientDrawable();
            cardBg.setColor(bgCard);
            cardBg.setCornerRadius(cardRadius);
            cardView.setBackground(cardBg);
            cardView.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), AndroidUtilities.dp(16));
                }
            });
            cardView.setClipToOutline(true);

            headerBar = new LinearLayout(context);
            headerBar.setOrientation(LinearLayout.HORIZONTAL);
            headerBar.setGravity(Gravity.CENTER_VERTICAL);
            headerBar.setPadding(AndroidUtilities.dp(8), 0, AndroidUtilities.dp(8), 0);

            pillAll = makeFilterTab(context, FILTER_ALL);
            pillPresent = makeFilterTab(context, FILTER_PRESENT);
            pillAbsent = makeFilterTab(context, FILTER_ABSENT);
            indAll = makeFilterIndicator(context);
            indPresent = makeFilterIndicator(context);
            indAbsent = makeFilterIndicator(context);

            headerBar.addView(wrapFilterTab(context, pillAll, indAll, FILTER_ALL), LayoutHelper.createLinear(0, 44, 1.0f));
            headerBar.addView(wrapFilterTab(context, pillPresent, indPresent, FILTER_PRESENT), LayoutHelper.createLinear(0, 44, 1.0f));
            headerBar.addView(wrapFilterTab(context, pillAbsent, indAbsent, FILTER_ABSENT), LayoutHelper.createLinear(0, 44, 1.0f));

            refreshContainer = new FrameLayout(context);
            refreshBtn = new ImageView(context);
            refreshBtn.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            int pad = AndroidUtilities.dp(7);
            refreshBtn.setPadding(pad, pad, pad, pad);
            try {
                int resId = context.getResources().getIdentifier("msg_retry", "drawable", context.getPackageName());
                if (resId != 0) {
                    refreshBtn.setImageResource(resId);
                }
            } catch (Throwable ignored) {}
            refreshBtn.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    ensureScanStarted(ChannelsLayout.this.account, ChannelsLayout.this.userId, true);
                    refreshUi(false);
                }
            });
            refreshContainer.addView(refreshBtn, LayoutHelper.createFrameMatchParent());
            refreshRing = new RefreshProgressRingView(context);
            refreshContainer.addView(refreshRing, LayoutHelper.createFrameMatchParent());
            headerBar.addView(refreshContainer, LayoutHelper.createLinear(34, 34, Gravity.CENTER_VERTICAL, 4, 0, 2, 0));
            cardView.addView(headerBar, LayoutHelper.createLinear(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

            headerDivider = new View(context);
            cardView.addView(headerDivider, LayoutHelper.createLinear(LayoutParams.MATCH_PARENT, 1));

            listView = new RecyclerListView(context);
            listView.setBackgroundColor(bgCard);
            listView.setLayoutManager(new LinearLayoutManager(context));
            listView.setClipToPadding(false);
            listView.setNestedScrollingEnabled(true);
            adapter = new ChannelsAdapter(context);
            adapter.setHasStableIds(true);
            listView.setAdapter(adapter);
            swipeDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
                @Override
                public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                    if (e1 == null || e2 == null) {
                        return false;
                    }
                    float dx = e2.getX() - e1.getX();
                    float dy = e2.getY() - e1.getY();
                    if (Math.abs(dx) > AndroidUtilities.dp(56)
                            && Math.abs(dx) > Math.abs(dy) * 1.4f
                            && Math.abs(velocityX) > AndroidUtilities.dp(180)) {
                        int curIdx = filterIndex(activeFilter);
                        int nextIdx = dx < 0 ? curIdx + 1 : curIdx - 1;
                        if (nextIdx >= 0 && nextIdx < FILTER_ORDER.length) {
                            switchFilterAnimated(FILTER_ORDER[nextIdx], dx < 0);
                            return true;
                        }
                    }
                    return false;
                }
            });
            listView.setOnItemClickListener(new RecyclerListView.OnItemClickListener() {
                @Override
                public void onItemClick(View view, int position) {
                    if (position < 0 || position >= visibleItems.size()) {
                        return;
                    }
                    ChannelCheckItem item = visibleItems.get(position);
                    if (item != null && ChannelsLayout.this.parentFragment != null) {
                        Bundle args = new Bundle();
                        args.putLong("chat_id", item.channelId);
                        ChannelsLayout.this.parentFragment.presentFragment(new ChatActivity(args));
                    }
                }
            });
            cardView.addView(listView, LayoutHelper.createLinear(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

            emptyContainer = new FrameLayout(context);
            emptyContainer.setPadding(AndroidUtilities.dp(24), AndroidUtilities.dp(32), AndroidUtilities.dp(24), AndroidUtilities.dp(32));
            LinearLayout emptyBox = new LinearLayout(context);
            emptyBox.setOrientation(LinearLayout.VERTICAL);
            emptyBox.setGravity(Gravity.CENTER_HORIZONTAL);

            emptyTitle = new TextView(context);
            emptyTitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17);
            emptyTitle.setTypeface(AndroidUtilities.bold());
            emptyTitle.setGravity(Gravity.CENTER);
            emptyBox.addView(emptyTitle, LayoutHelper.createLinear(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, 0, 0, 0, 6));

            emptySubtitle = new TextView(context);
            emptySubtitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            emptySubtitle.setGravity(Gravity.CENTER);
            emptyBox.addView(emptySubtitle, LayoutHelper.createLinear(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, 0, 0, 0, 16));

            emptyAction = new TextView(context);
            emptyAction.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            emptyAction.setTypeface(AndroidUtilities.bold());
            emptyAction.setPadding(AndroidUtilities.dp(20), AndroidUtilities.dp(9), AndroidUtilities.dp(20), AndroidUtilities.dp(9));
            emptyAction.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (activeFilter != FILTER_ALL) {
                        activeFilter = FILTER_ALL;
                        refreshUi(false);
                    } else {
                        ensureScanStarted(ChannelsLayout.this.account, ChannelsLayout.this.userId, true);
                        refreshUi(false);
                    }
                }
            });
            emptyBox.addView(emptyAction, LayoutHelper.createLinear(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
            emptyContainer.addView(emptyBox, LayoutHelper.createFrame(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.TOP));
            emptyContainer.setVisibility(GONE);
            cardView.addView(emptyContainer, LayoutHelper.createLinear(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

            FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(
                    LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.TOP);
            cardLp.leftMargin = sideMargin;
            cardLp.rightMargin = sideMargin;
            cardLp.topMargin = topTabOffset + AndroidUtilities.dp(8);
            cardLp.bottomMargin = bottomMargin;
            addView(cardView, cardLp);

            refreshUi(false);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int pmh = 0;
            int ph = 0;
            if (getParent() instanceof View) {
                View p = (View) getParent();
                pmh = p.getMeasuredHeight();
                ph = p.getHeight();
            }
            int dispH = getResources().getDisplayMetrics().heightPixels;
            int specH = MeasureSpec.getSize(heightMeasureSpec);
            int targetH = Math.max(pmh, ph);
            if (targetH <= 0) {
                targetH = specH > 0 ? specH : dispH;
            }
            super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(targetH, MeasureSpec.EXACTLY));
        }

        @Override
        protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
            int topInset = computeTopInset();
            if (topInset != lastTopInset) {
                lastTopInset = topInset;
                FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) cardView.getLayoutParams();
                if (lp != null) {
                    lp.topMargin = topInset + AndroidUtilities.dp(8);
                    cardView.setLayoutParams(lp);
                }
            }
            super.onLayout(changed, left, top, right, bottom);
        }

        @Override
        public boolean dispatchTouchEvent(MotionEvent ev) {
            if (swipeDetector != null) {
                swipeDetector.onTouchEvent(ev);
            }
            return super.dispatchTouchEvent(ev);
        }

        private int filterIndex(int mode) {
            for (int i = 0; i < FILTER_ORDER.length; i++) {
                if (FILTER_ORDER[i] == mode) {
                    return i;
                }
            }
            return 0;
        }

        private void switchFilterAnimated(int mode, boolean forward) {
            if (activeFilter == mode) {
                return;
            }
            activeFilter = mode;
            float offset = AndroidUtilities.dp(forward ? 24 : -24);
            listView.setAlpha(0.35f);
            listView.setTranslationX(offset);
            refreshUi(false);
            listView.animate().alpha(1f).translationX(0f).setDuration(180).start();
        }

        private TextView makeFilterTab(Context ctx, final int mode) {
            TextView tv = new TextView(ctx);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            tv.setTypeface(AndroidUtilities.bold());
            tv.setSingleLine(true);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(AndroidUtilities.dp(4), 0, AndroidUtilities.dp(4), 0);
            return tv;
        }

        private View makeFilterIndicator(Context ctx) {
            View v = new View(ctx);
            GradientDrawable gd = new GradientDrawable();
            gd.setCornerRadii(new float[] {
                    AndroidUtilities.dp(2), AndroidUtilities.dp(2),
                    AndroidUtilities.dp(2), AndroidUtilities.dp(2),
                    0, 0, 0, 0
            });
            v.setBackground(gd);
            return v;
        }

        private FrameLayout wrapFilterTab(Context ctx, TextView tv, View indicator, final int mode) {
            FrameLayout box = new FrameLayout(ctx);
            box.addView(tv, LayoutHelper.createFrame(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT, Gravity.CENTER));
            box.addView(indicator, LayoutHelper.createFrame(LayoutParams.MATCH_PARENT, 3, Gravity.BOTTOM, 16, 0, 16, 0));
            box.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (activeFilter != mode) {
                        boolean forward = filterIndex(mode) > filterIndex(activeFilter);
                        switchFilterAnimated(mode, forward);
                    }
                }
            });
            return box;
        }

        private void styleTab(TextView tv, View indicator, String text, boolean selected) {
            int accent = Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4);
            int grayText = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2);
            int ripple = Theme.getColor(Theme.key_listSelector);
            tv.setText(text);
            tv.setTextColor(selected ? accent : grayText);
            if (tv.getParent() instanceof View) {
                ((View) tv.getParent()).setBackground(Theme.createSelectorDrawable(ripple, 2));
            }
            if (indicator != null) {
                if (indicator.getBackground() instanceof GradientDrawable) {
                    ((GradientDrawable) indicator.getBackground()).setColor(accent);
                }
                indicator.setVisibility(selected ? VISIBLE : INVISIBLE);
            }
        }

        public void refreshUi(boolean resetFilter) {
            if (resetFilter) {
                activeFilter = FILTER_ALL;
            }
            int bgGray = Theme.getColor(Theme.key_windowBackgroundGray);
            int bgCard = Theme.getColor(Theme.key_windowBackgroundWhite);
            int textPrimary = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
            int textGray = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2);
            int dividerColor = Theme.getColor(Theme.key_divider);
            int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
            int accentText = Theme.getColor(Theme.key_featuredStickers_buttonText);
            int ripple = Theme.getColor(Theme.key_listSelector);

            setBackgroundColor(bgGray);
            if (cardView.getBackground() instanceof GradientDrawable) {
                ((GradientDrawable) cardView.getBackground()).setColor(bgCard);
            }
            listView.setBackgroundColor(bgCard);
            emptyContainer.setBackgroundColor(bgCard);
            headerBar.setBackgroundColor(bgCard);
            headerDivider.setBackgroundColor(dividerColor);
            emptyTitle.setTextColor(textPrimary);
            emptySubtitle.setTextColor(textGray);
            emptyAction.setTextColor(accentText);
            emptyAction.setBackground(makeRipple(accent, ripple, 18, 0));
            refreshBtn.setBackground(Theme.createSelectorDrawable(ripple, 1));

            UserScanState state = scanStates.get(userKey(account, userId));
            int total = 0;
            int present = 0;
            int absent = 0;
            int checked = 0;
            boolean scanning = false;

            List<ChannelCheckItem> filtered = new ArrayList<>();
            if (state != null) {
                List<ChannelCheckItem> snapshot;
                synchronized (state) {
                    snapshot = new ArrayList<>(state.items);
                    scanning = state.scanning;
                    checked = state.checkedCount.get();
                }
                for (int i = 0; i < snapshot.size(); i++) {
                    ChannelCheckItem it = snapshot.get(i);
                    if (it.status == STATUS_NO_ACCESS || !isChannelAllowedByFilter(it.channelId)) {
                        continue;
                    }
                    total++;
                    boolean isP = isPresentStatus(it.status);
                    boolean isA = isAbsentStatus(it.status);
                    if (isP) {
                        present++;
                    } else if (isA) {
                        absent++;
                    }
                    if (activeFilter == FILTER_ALL) {
                        filtered.add(it);
                    } else if (activeFilter == FILTER_PRESENT && isP) {
                        filtered.add(it);
                    } else if (activeFilter == FILTER_ABSENT && isA) {
                        filtered.add(it);
                    }
                }
            }

            Collections.sort(filtered, new Comparator<ChannelCheckItem>() {
                @Override
                public int compare(ChannelCheckItem a, ChannelCheckItem b) {
                    int ra = statusRank(a.status);
                    int rb = statusRank(b.status);
                    if (ra != rb) {
                        return ra - rb;
                    }
                    int ca = getChannelSubscribersCount(account, a.chat);
                    int cb = getChannelSubscribersCount(account, b.chat);
                    if (ca != cb) {
                        return cb - ca;
                    }
                    String ta = readStrField(a.chat, "title");
                    String tb = readStrField(b.chat, "title");
                    if (ta == null) ta = "";
                    if (tb == null) tb = "";
                    return ta.compareToIgnoreCase(tb);
                }
            });

            styleTab(pillAll, indAll, str("filter_all") + " " + total, activeFilter == FILTER_ALL);
            styleTab(pillPresent, indPresent, str("filter_present") + " " + present, activeFilter == FILTER_PRESENT);
            styleTab(pillAbsent, indAbsent, str("filter_absent") + " " + absent, activeFilter == FILTER_ABSENT);

            int denom = state != null ? state.items.size() : 0;
            float progress = denom > 0 ? Math.min(1f, Math.max(0f, (float) checked / denom)) : 0f;
            refreshRing.setColors(accent, Theme.multAlpha(textGray, 0.16f));
            refreshRing.setState(scanning, progress);
            refreshBtn.setColorFilter(new PorterDuffColorFilter(scanning ? accent : textGray, PorterDuff.Mode.MULTIPLY));

            int topInset = computeTopInset();
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) cardView.getLayoutParams();
            if (lp != null) {
                int targetTop = topInset + AndroidUtilities.dp(8);
                if (lp.topMargin != targetTop) {
                    lp.topMargin = targetTop;
                    cardView.setLayoutParams(lp);
                }
            }

            visibleItems.clear();
            visibleItems.addAll(filtered);
            adapter.notifyDataSetChanged();

            if (visibleItems.isEmpty()) {
                listView.setVisibility(GONE);
                emptyContainer.setVisibility(VISIBLE);
                if (scanning) {
                    emptyTitle.setText(str("empty_scanning"));
                    emptySubtitle.setText(str("empty_scanning_sub"));
                    emptyAction.setVisibility(GONE);
                } else if (total == 0 && state != null && state.finished) {
                    emptyTitle.setText(str("empty_no_admin"));
                    emptySubtitle.setText(str("empty_no_admin_sub"));
                    emptyAction.setText(str("refresh"));
                    emptyAction.setVisibility(VISIBLE);
                } else if (activeFilter == FILTER_PRESENT) {
                    emptyTitle.setText(str("empty_no_common"));
                    emptySubtitle.setText(str("empty_no_common_sub"));
                    emptyAction.setText(str("show_all"));
                    emptyAction.setVisibility(VISIBLE);
                } else if (activeFilter == FILTER_ABSENT) {
                    emptyTitle.setText(str("empty_no_absent"));
                    emptySubtitle.setText(str("empty_no_absent_sub"));
                    emptyAction.setText(str("show_all"));
                    emptyAction.setVisibility(VISIBLE);
                } else {
                    emptyTitle.setText(str("empty_tap_refresh"));
                    emptySubtitle.setText(str("empty_tap_refresh_sub"));
                    emptyAction.setText(str("refresh"));
                    emptyAction.setVisibility(VISIBLE);
                }
            } else {
                emptyContainer.setVisibility(GONE);
                listView.setVisibility(VISIBLE);
                listView.requestLayout();
            }
        }

        private class ChannelsAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
            private final Context context;

            ChannelsAdapter(Context context) {
                this.context = context;
            }

            @Override
            public int getItemCount() {
                return visibleItems.size();
            }

            @Override
            public long getItemId(int position) {
                if (position < 0 || position >= visibleItems.size()) {
                    return RecyclerView.NO_ID;
                }
                return visibleItems.get(position).channelId;
            }

            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
                ChannelRow row = new ChannelRow(context);
                row.setLayoutParams(new RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                ));
                return new RecyclerView.ViewHolder(row) {};
            }

            @Override
            public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
                ChannelRow row = (ChannelRow) holder.itemView;
                row.bind(account, visibleItems.get(position), position < visibleItems.size() - 1);
            }
        }
    }

    private static class RefreshProgressRingView extends View {
        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF bounds = new RectF();
        private boolean active = false;
        private float targetProgress = 0f;
        private float displayProgress = 0f;

        RefreshProgressRingView(Context context) {
            super(context);
            float stroke = AndroidUtilities.dpf2(2.2f);
            trackPaint.setStyle(Paint.Style.STROKE);
            trackPaint.setStrokeWidth(stroke);
            arcPaint.setStyle(Paint.Style.STROKE);
            arcPaint.setStrokeWidth(stroke);
            arcPaint.setStrokeCap(Paint.Cap.ROUND);
        }

        void setColors(int arcColor, int trackColor) {
            arcPaint.setColor(arcColor);
            trackPaint.setColor(trackColor);
        }

        void setState(boolean scanning, float progress) {
            if (scanning) {
                if (!active) {
                    active = true;
                    displayProgress = 0f;
                }
                targetProgress = Math.min(1f, Math.max(0f, progress));
                invalidate();
            } else if (active) {
                active = false;
                targetProgress = 0f;
                displayProgress = 0f;
                invalidate();
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (!active) {
                return;
            }
            float half = arcPaint.getStrokeWidth() * 0.5f + AndroidUtilities.dpf2(0.5f);
            bounds.set(half, half, getWidth() - half, getHeight() - half);
            canvas.drawOval(bounds, trackPaint);
            float diff = targetProgress - displayProgress;
            if (Math.abs(diff) > 0.005f) {
                displayProgress += diff * 0.25f;
                postInvalidateOnAnimation();
            } else {
                displayProgress = targetProgress;
            }
            float sweep = Math.max(8f, 360f * displayProgress);
            canvas.drawArc(bounds, -90f, sweep, false, arcPaint);
        }
    }

    // Native Telegram-style channel row matching UserCell / Groups in Common
    private static class ChannelRow extends FrameLayout {
        private final BackupImageView avatarView;
        private final AvatarDrawable avatarDrawable;
        private final TextView titleView;
        private final TextView subtitleView;
        private final TextView statusView;
        private final View divider;

        ChannelRow(Context context) {
            super(context);
            setMinimumHeight(AndroidUtilities.dp(64));

            LinearLayout content = new LinearLayout(context);
            content.setOrientation(LinearLayout.HORIZONTAL);
            content.setGravity(Gravity.CENTER_VERTICAL);
            content.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(9), AndroidUtilities.dp(16), AndroidUtilities.dp(9));

            avatarDrawable = new AvatarDrawable();
            avatarView = new BackupImageView(context);
            avatarView.setRoundRadius(AndroidUtilities.dp(23));
            content.addView(avatarView, LayoutHelper.createLinear(46, 46, 0, 0, 12, 0));

            LinearLayout textCol = new LinearLayout(context);
            textCol.setOrientation(LinearLayout.VERTICAL);

            LinearLayout titleRow = new LinearLayout(context);
            titleRow.setOrientation(LinearLayout.HORIZONTAL);
            titleRow.setGravity(Gravity.CENTER_VERTICAL);

            titleView = new TextView(context);
            titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
            titleView.setTypeface(AndroidUtilities.bold());
            titleView.setSingleLine(true);
            titleView.setEllipsize(TextUtils.TruncateAt.END);
            titleRow.addView(titleView, LayoutHelper.createLinear(0, LayoutParams.WRAP_CONTENT, 1.0f, 0, 0, 8, 0));

            statusView = new TextView(context);
            statusView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            statusView.setSingleLine(true);
            titleRow.addView(statusView, LayoutHelper.createLinear(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));

            textCol.addView(titleRow, LayoutHelper.createLinear(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

            subtitleView = new TextView(context);
            subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            subtitleView.setSingleLine(true);
            subtitleView.setEllipsize(TextUtils.TruncateAt.END);
            textCol.addView(subtitleView, LayoutHelper.createLinear(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, 0, 2, 0, 0));

            content.addView(textCol, LayoutHelper.createLinear(0, LayoutParams.WRAP_CONTENT, 1.0f));

            addView(content, LayoutHelper.createFrameMatchParent());

            divider = new View(context);
            FrameLayout.LayoutParams divLp = new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, 1, Gravity.BOTTOM);
            divLp.leftMargin = AndroidUtilities.dp(74);
            addView(divider, divLp);
        }

        void bind(int account, ChannelCheckItem item, boolean needDivider) {
            setBackground(Theme.getSelectorDrawable(false));

            try {
                for (Method m : avatarDrawable.getClass().getMethods()) {
                    if ("setInfo".equals(m.getName()) && m.getParameterTypes().length == 1
                            && m.getParameterTypes()[0].isInstance(item.chat)) {
                        m.invoke(avatarDrawable, item.chat);
                        break;
                    }
                }
            } catch (Throwable ignored) {}
            avatarView.setForUserOrChat((TLObject) item.chat, avatarDrawable);

            titleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            String chatTitle = readStrField(item.chat, "title");
            titleView.setText(chatTitle != null ? chatTitle : String.valueOf(item.channelId));

            int subsCount = getChannelSubscribersCount(account, item.chat);
            StringBuilder sub = new StringBuilder();
            if (subsCount > 0) {
                sub.append(formatSubscribers(subsCount));
            }
            if (item.joinDate > 0 && (item.status == STATUS_CREATOR || item.status == STATUS_ADMIN || item.status == STATUS_MEMBER)) {
                if (sub.length() > 0) {
                    sub.append(" · ");
                }
                sub.append(str("joined_prefix")).append(formatDate(item.joinDate));
            } else if (item.status == STATUS_ERROR && !TextUtils.isEmpty(item.errorText)) {
                if (sub.length() > 0) {
                    sub.append(" · ");
                }
                sub.append(item.errorText);
            }
            if (sub.length() == 0) {
                sub.append(str("channel_label"));
            }
            subtitleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
            subtitleView.setText(sub.toString());

            int fg;
            String label;
            boolean asTag;
            switch (item.status) {
                case STATUS_CREATOR:
                    fg = Theme.getColor(Theme.key_color_purple);
                    label = str("st_creator");
                    asTag = true;
                    break;
                case STATUS_ADMIN:
                    fg = Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4);
                    label = str("st_admin");
                    asTag = true;
                    break;
                case STATUS_MEMBER:
                    fg = Theme.getColor(Theme.key_windowBackgroundWhiteGreenText2);
                    label = str("st_member");
                    asTag = true;
                    break;
                case STATUS_BANNED:
                    fg = Theme.getColor(Theme.key_text_RedRegular);
                    label = str("st_banned");
                    asTag = true;
                    break;
                case STATUS_LEFT:
                    fg = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2);
                    label = str("st_left");
                    asTag = false;
                    break;
                case STATUS_NOT_MEMBER:
                    fg = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2);
                    label = str("st_absent");
                    asTag = false;
                    break;
                case STATUS_ERROR:
                    fg = Theme.getColor(Theme.key_text_RedRegular);
                    label = str("st_error");
                    asTag = false;
                    break;
                default:
                    fg = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2);
                    label = "...";
                    asTag = false;
                    break;
            }
            statusView.setText(label);
            statusView.setTextColor(fg);
            if (asTag) {
                statusView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
                statusView.setTypeface(AndroidUtilities.bold());
                statusView.setPadding(AndroidUtilities.dp(8), AndroidUtilities.dp(2), AndroidUtilities.dp(8), AndroidUtilities.dp(2));
                GradientDrawable tagBg = new GradientDrawable();
                tagBg.setColor(Theme.multAlpha(fg, 0.16f));
                tagBg.setCornerRadius(AndroidUtilities.dp(12));
                statusView.setBackground(tagBg);
            } else {
                statusView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
                statusView.setTypeface(Typeface.DEFAULT);
                statusView.setPadding(0, 0, 0, 0);
                statusView.setBackground(null);
            }

            divider.setBackgroundColor(Theme.getColor(Theme.key_divider));
            divider.setVisibility(needDivider ? VISIBLE : GONE);
        }
    }

    private static int statusRank(int status) {
        switch (status) {
            case STATUS_CREATOR: return 0;
            case STATUS_ADMIN: return 1;
            case STATUS_MEMBER: return 2;
            case STATUS_BANNED: return 3;
            case STATUS_LEFT: return 4;
            case STATUS_NOT_MEMBER: return 5;
            case STATUS_PENDING: return 6;
            case STATUS_ERROR: return 7;
            default: return 8;
        }
    }

    private static String formatDate(int unixSec) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
        return sdf.format(new Date(unixSec * 1000L));
    }

    private static int getChannelSubscribersCount(int account, Object chat) {
        if (chat == null) {
            return 0;
        }
        int pc = readIntField(chat, "participants_count", 0);
        if (pc > 0) {
            return pc;
        }
        try {
            MessagesController mc = MessagesController.getInstance(account);
            if (mc != null) {
                Object full = getChatFullCompat(mc, readLongField(chat, "id", 0L));
                int fpc = readIntField(full, "participants_count", 0);
                if (fpc > 0) {
                    return fpc;
                }
            }
        } catch (Throwable ignored) {}
        return 0;
    }

    private static String formatSubscribers(int count) {
        if ("ru".equals(cfgLang)) {
            int n = Math.abs(count) % 100;
            int n1 = n % 10;
            if (n > 10 && n < 20) return count + " подписчиков";
            if (n1 > 1 && n1 < 5) return count + " подписчика";
            if (n1 == 1) return count + " подписчик";
            return count + " подписчиков";
        }
        return count == 1 ? "1 subscriber" : count + " subscribers";
    }

    private static String formatChannelsCount(int count) {
        if ("ru".equals(cfgLang)) {
            int n = Math.abs(count) % 100;
            int n1 = n % 10;
            if (n > 10 && n < 20) return count + " каналов";
            if (n1 > 1 && n1 < 5) return count + " канала";
            if (n1 == 1) return count + " канал";
            return count + " каналов";
        }
        return count == 1 ? "1 channel" : count + " channels";
    }

    // ============================================================
    // Reflection Helpers for SharedMediaLayout / ProfileActivity
    // ============================================================

    private static View[] getMediaPages(SharedMediaLayout sml) {
        try {
            if (smlMediaPagesField == null) {
                smlMediaPagesField = SharedMediaLayout.class.getDeclaredField("mediaPages");
                smlMediaPagesField.setAccessible(true);
            }
            return (View[]) smlMediaPagesField.get(sml);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void hideMediaPages(SharedMediaLayout sml) {
        View[] pages = getMediaPages(sml);
        if (pages != null) {
            for (View p : pages) {
                if (p != null) {
                    p.setVisibility(View.INVISIBLE);
                }
            }
        }
    }

    private static void showMediaPages(SharedMediaLayout sml) {
        View[] pages = getMediaPages(sml);
        if (pages != null && pages.length > 0 && pages[0] != null) {
            pages[0].setVisibility(View.VISIBLE);
        }
    }

    private static long getDialogId(SharedMediaLayout sml) {
        try {
            if (smlDialogIdField == null) {
                smlDialogIdField = SharedMediaLayout.class.getDeclaredField("dialog_id");
                smlDialogIdField.setAccessible(true);
            }
            return smlDialogIdField.getLong(sml);
        } catch (Throwable ignored) {
            return 0L;
        }
    }

    private static int getAccount(SharedMediaLayout sml) {
        BaseFragment pa = getProfileActivity(sml);
        if (pa != null) {
            return pa.getCurrentAccount();
        }
        return UserConfig.selectedAccount;
    }

    private static BaseFragment getProfileActivity(SharedMediaLayout sml) {
        if (sml == null) {
            return null;
        }
        ProfileActivity mapped = smlToProfile.get(sml);
        if (mapped != null) {
            return mapped;
        }
        try {
            if (smlProfileActivityField == null) {
                smlProfileActivityField = SharedMediaLayout.class.getDeclaredField("profileActivity");
                smlProfileActivityField.setAccessible(true);
            }
            return (BaseFragment) smlProfileActivityField.get(sml);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void updateProfileCounter(ProfileActivity pa, SharedMediaLayout sml, long userId) {
        if (pa == null) {
            return;
        }
        int account = pa.getCurrentAccount();
        UserScanState state = scanStates.get(userKey(account, userId));
        String counterText;
        if (state == null) {
            counterText = str("tab_label");
        } else if (state.scanning) {
            counterText = str("checking") + " " + state.checkedCount.get() + "/" + state.items.size();
        } else {
            int present = 0;
            synchronized (state) {
                for (int i = 0; i < state.items.size(); i++) {
                    if (isPresentStatus(state.items.get(i).status)) {
                        present++;
                    }
                }
            }
            counterText = present > 0 ? formatChannelsCount(present) : str("no_common_short");
        }

        if (!paSetMediaCounterTextChecked) {
            paSetMediaCounterTextChecked = true;
            try {
                paSetMediaCounterTextMethod = ProfileActivity.class.getDeclaredMethod("setMediaCounterText", CharSequence.class);
                paSetMediaCounterTextMethod.setAccessible(true);
            } catch (Throwable ignored) {
                paSetMediaCounterTextMethod = null;
            }
        }
        if (paSetMediaCounterTextMethod != null) {
            try {
                paSetMediaCounterTextMethod.invoke(pa, counterText);
                return;
            } catch (Throwable ignored) {}
        }
        if (!paMediaCounterFieldChecked) {
            paMediaCounterFieldChecked = true;
            try {
                paMediaCounterField = ProfileActivity.class.getDeclaredField("mediaCounterTextView");
                paMediaCounterField.setAccessible(true);
            } catch (Throwable ignored) {
                paMediaCounterField = null;
            }
        }
        if (paMediaCounterField != null) {
            try {
                AudioPlayerAlert.ClippingTextViewSwitcher tv =
                        (AudioPlayerAlert.ClippingTextViewSwitcher) paMediaCounterField.get(pa);
                if (tv != null) {
                    tv.setText(counterText);
                }
            } catch (Throwable ignored) {}
        }
    }

    // ============================================================
    // Localization
    // ============================================================

    private static String str(String key) {
        if ("ru".equals(cfgLang)) {
            if ("tab_label".equals(key)) return "Каналы";
            if ("filter_all".equals(key)) return "Все";
            if ("filter_present".equals(key)) return "Есть";
            if ("filter_absent".equals(key)) return "Нет";
            if ("checking".equals(key)) return "Проверка";
            if ("refresh".equals(key)) return "Обновить";
            if ("show_all".equals(key)) return "Показать все";
            if ("joined_prefix".equals(key)) return "с ";
            if ("no_common_short".equals(key)) return "Нет общих каналов";
            if ("st_creator".equals(key)) return "Владелец";
            if ("st_admin".equals(key)) return "Админ";
            if ("st_member".equals(key)) return "Подписчик";
            if ("st_banned".equals(key)) return "Бан";
            if ("st_left".equals(key)) return "Вышел";
            if ("st_absent".equals(key)) return "Нет";
            if ("st_error".equals(key)) return "Ошибка";
            if ("empty_scanning".equals(key)) return "Проверяем ваши каналы...";
            if ("empty_scanning_sub".equals(key)) return "Результаты появятся по мере проверки";
            if ("empty_no_admin".equals(key)) return "Нет каналов с правами админа";
            if ("empty_no_admin_sub".equals(key)) return "Вы не являетесь администратором ни в одном канале";
            if ("empty_no_common".equals(key)) return "Общих каналов не найдено";
            if ("empty_no_common_sub".equals(key)) return "Пользователя нет ни в одном из ваших каналов";
            if ("empty_no_absent".equals(key)) return "Пользователь есть во всех каналах";
            if ("empty_no_absent_sub".equals(key)) return "В каждом из ваших каналов этот пользователь найден";
            if ("empty_tap_refresh".equals(key)) return "Нажмите «Обновить»";
            if ("empty_tap_refresh_sub".equals(key)) return "Для проверки участия пользователя в ваших каналах";
            if ("picker_title".equals(key)) return "Выбор каналов";
            if ("picker_selected".equals(key)) return "Выбрано: ";
            if ("picker_empty".equals(key)) return "Нет каналов с правами администратора";
            if ("channel_label".equals(key)) return "Канал";
            if ("api_unavailable".equals(key)) return "API недоступно";
        } else {
            if ("tab_label".equals(key)) return "Channels";
            if ("filter_all".equals(key)) return "All";
            if ("filter_present".equals(key)) return "Yes";
            if ("filter_absent".equals(key)) return "No";
            if ("checking".equals(key)) return "Checking";
            if ("refresh".equals(key)) return "Refresh";
            if ("show_all".equals(key)) return "Show all";
            if ("joined_prefix".equals(key)) return "joined ";
            if ("no_common_short".equals(key)) return "No common channels";
            if ("st_creator".equals(key)) return "Creator";
            if ("st_admin".equals(key)) return "Admin";
            if ("st_member".equals(key)) return "Member";
            if ("st_banned".equals(key)) return "Banned";
            if ("st_left".equals(key)) return "Left";
            if ("st_absent".equals(key)) return "Absent";
            if ("st_error".equals(key)) return "Error";
            if ("empty_scanning".equals(key)) return "Checking your channels...";
            if ("empty_scanning_sub".equals(key)) return "Results will appear as each channel is checked";
            if ("empty_no_admin".equals(key)) return "No admin channels found";
            if ("empty_no_admin_sub".equals(key)) return "You are not an admin in any broadcast channel";
            if ("empty_no_common".equals(key)) return "No common channels found";
            if ("empty_no_common_sub".equals(key)) return "This user is not a member of any of your channels";
            if ("empty_no_absent".equals(key)) return "User is in all channels";
            if ("empty_no_absent_sub".equals(key)) return "This user was found in all of your admin channels";
            if ("empty_tap_refresh".equals(key)) return "Tap Refresh";
            if ("empty_tap_refresh_sub".equals(key)) return "To check if this user is subscribed to your channels";
            if ("picker_title".equals(key)) return "Select channels";
            if ("picker_selected".equals(key)) return "Selected: ";
            if ("picker_empty".equals(key)) return "No admin channels found";
            if ("channel_label".equals(key)) return "Channel";
            if ("api_unavailable".equals(key)) return "API unavailable";
        }
        return key;
    }

    // Native Telegram fragment for selecting admin broadcast channels
    public static class ChannelPickerFragment extends BaseFragment {
        private final int account;
        private final List<Object> channels;
        private final Set<Long> selected;
        private RecyclerListView listView;
        private TextView emptyView;
        private PickerAdapter adapter;

        public ChannelPickerFragment(int account) {
            this.account = account;
            this.channels = new ArrayList<>(getAllAdminChannels(account));
            this.selected = new HashSet<>(cfgSelectedChannelIds);
            loadAllAdminChannelsWithStorage(account, new ArrayList<>(this.channels), new ChannelsCallback() {
                @Override
                public void onLoaded(List<Object> loadedChannels) {
                    channels.clear();
                    channels.addAll(loadedChannels);
                    if (emptyView != null) {
                        emptyView.setVisibility(channels.isEmpty() ? View.VISIBLE : View.GONE);
                    }
                    if (listView != null) {
                        listView.setVisibility(channels.isEmpty() ? View.GONE : View.VISIBLE);
                    }
                    if (adapter != null) {
                        adapter.notifyDataSetChanged();
                    }
                }
            });
        }

        private void updateSubtitle() {
            if (actionBar != null) {
                actionBar.setSubtitle(str("picker_selected") + selected.size());
            }
        }

        private void saveAndFinish() {
            cfgSelectedChannelIds = new HashSet<>(selected);
            try {
                Context ctx = ApplicationLoader.applicationContext;
                if (ctx != null) {
                    ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                            .edit()
                            .putString(SELECTED_CHANNELS_KEY, serializeIdSet(cfgSelectedChannelIds))
                            .apply();
                }
            } catch (Throwable t) {
                Log.e(TAG, "save selected channels error", t);
            }
            AndroidUtilities.runOnUIThread(new Runnable() {
                @Override
                public void run() {
                    for (Map.Entry<SharedMediaLayout, ChannelsLayout> e : layouts.entrySet()) {
                        ChannelsLayout layout = e.getValue();
                        if (layout != null) {
                            layout.refreshUi(false);
                        }
                    }
                }
            });
            finishFragment();
        }

        @Override
        public View createView(Context context) {
            int backRes = context.getResources().getIdentifier("ic_ab_back", "drawable", context.getPackageName());
            if (backRes != 0) {
                actionBar.setBackButtonImage(backRes);
            }
            actionBar.setAllowOverlayTitle(true);
            actionBar.setTitle(str("picker_title"));
            updateSubtitle();

            ActionBarMenu menu = actionBar.createMenu();
            int doneRes = context.getResources().getIdentifier("ic_ab_done", "drawable", context.getPackageName());
            if (doneRes != 0) {
                menu.addItem(1, doneRes);
            } else {
                menu.addItem(1, "OK");
            }
            actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
                @Override
                public void onItemClick(int id) {
                    if (id == -1) {
                        finishFragment();
                    } else if (id == 1) {
                        saveAndFinish();
                    }
                }
            });

            FrameLayout root = new FrameLayout(context);
            root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));

            emptyView = new TextView(context);
            emptyView.setText(str("picker_empty"));
            emptyView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            emptyView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
            emptyView.setGravity(Gravity.CENTER);
            emptyView.setVisibility(channels.isEmpty() ? View.VISIBLE : View.GONE);
            root.addView(emptyView, LayoutHelper.createFrame(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER, 32, 0, 32, 0));

            FrameLayout card = new FrameLayout(context);
            int bgCard = Theme.getColor(Theme.key_windowBackgroundWhite);
            GradientDrawable cardBg = new GradientDrawable();
            cardBg.setColor(bgCard);
            cardBg.setCornerRadius(AndroidUtilities.dp(16));
            card.setBackground(cardBg);
            card.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), AndroidUtilities.dp(16));
                }
            });
            card.setClipToOutline(true);

            listView = new RecyclerListView(context);
            listView.setLayoutManager(new LinearLayoutManager(context));
            listView.setBackgroundColor(bgCard);
            listView.setClipToPadding(false);
            adapter = new PickerAdapter(context);
            listView.setAdapter(adapter);
            listView.setVisibility(channels.isEmpty() ? View.GONE : View.VISIBLE);
            listView.setOnItemClickListener(new RecyclerListView.OnItemClickListener() {
                @Override
                public void onItemClick(View view, int position) {
                    if (position < 0 || position >= channels.size()) {
                        return;
                    }
                    Object chat = channels.get(position);
                    long cid = readLongField(chat, "id", 0L);
                    boolean checked;
                    if (selected.contains(cid)) {
                        selected.remove(cid);
                        checked = false;
                    } else {
                        selected.add(cid);
                        checked = true;
                    }
                    if (view instanceof UserCell) {
                        ((UserCell) view).setChecked(checked, true);
                    }
                    updateSubtitle();
                }
            });
            card.addView(listView, LayoutHelper.createFrame(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP
            );
            cardLp.leftMargin = AndroidUtilities.dp(12);
            cardLp.rightMargin = AndroidUtilities.dp(12);
            cardLp.topMargin = AndroidUtilities.dp(12);
            cardLp.bottomMargin = AndroidUtilities.navigationBarHeight + AndroidUtilities.dp(16);
            root.addView(card, cardLp);

            fragmentView = root;
            return fragmentView;
        }

        private class PickerAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
            private final Context context;

            PickerAdapter(Context context) {
                this.context = context;
            }

            @Override
            public int getItemCount() {
                return channels.size();
            }

            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
                UserCell cell = new UserCell(context, 6, 1, false);
                cell.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                cell.setLayoutParams(new RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                ));
                return new RecyclerView.ViewHolder(cell) {};
            }

            @Override
            public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
                Object chat = channels.get(position);
                long cid = readLongField(chat, "id", 0L);
                String title = readStrField(chat, "title");
                UserCell cell = (UserCell) holder.itemView;
                int subsCount = getChannelSubscribersCount(account, chat);
                CharSequence status = subsCount > 0 ? formatSubscribers(subsCount) : str("channel_label");
                cell.setData(chat, title != null ? title : String.valueOf(cid), status, 0, position < channels.size() - 1);
                cell.setChecked(selected.contains(cid), false);
            }
        }
    }
}
