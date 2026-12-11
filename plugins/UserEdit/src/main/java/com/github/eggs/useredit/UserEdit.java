package com.github.eggs.useredit;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;

import com.aliucord.Utils;
import com.aliucord.annotations.AliucordPlugin;
import com.aliucord.entities.Plugin;
import com.aliucord.fragments.InputDialog;
import com.aliucord.patcher.PreHook;
import com.aliucord.patcher.Hook;
import com.discord.models.message.Message;
import com.discord.widgets.chat.list.adapter.WidgetChatListAdapterItemMessage;
import com.aliucord.Http;
import com.aliucord.utils.ReflectUtils;
import android.widget.ImageView;
import com.discord.models.user.CoreUser;
import com.discord.utilities.color.ColorCompat;
import com.discord.widgets.chat.list.actions.WidgetChatListActions;
import com.discord.widgets.chat.list.WidgetChatList;
import com.discord.widgets.chat.list.adapter.WidgetChatListAdapter;
import com.discord.widgets.chat.list.entries.MessageEntry;
import com.google.gson.reflect.TypeToken;

import java.util.HashMap;
import java.util.Map;

@SuppressWarnings("unused")
@AliucordPlugin
public class UserEdit extends Plugin {

    public static UserEdit INSTANCE;


    public Map<Long, UserData> users = settings.getObject(
            "users",
            new HashMap<Long, UserData>(),
            TypeToken.getParameterized(HashMap.class, Long.class, UserData.class).getType()
    );

    private final int menuItemId = View.generateViewId();
    private Drawable editIcon;

    @Override
    public void start(Context context) throws Throwable {
        INSTANCE = this;
        editIcon = ContextCompat.getDrawable(context, com.lytefast.flexinput.R.e.ic_edit_24dp);
        settingsTab = new SettingsTab(PluginSettings.class, SettingsTab.Type.BOTTOM_SHEET).withArgs(settings);

        patcher.patch(CoreUser.class.getDeclaredMethod("getUsername"), new PreHook(cf -> {
            CoreUser user = (CoreUser) cf.thisObject;
            UserData data = users.get(user.getId());
            if (data != null && data.displayName != null && !data.displayName.trim().isEmpty()) {
                cf.setResult(data.displayName.trim());
            }
        }));

        patcher.patch(MessageEntry.class.getDeclaredMethod("getNickOrUsernames"), new Hook(cf -> {
            Object result = cf.getResult();
            if (!(result instanceof Map)) return;
            Map<Long, String> names = new HashMap<>((Map<Long, String>) result);
            boolean changed = false;
            for (Map.Entry<Long, String> entry : names.entrySet()) {
                UserData data = users.get(entry.getKey());
                if (data != null && data.displayName != null && !data.displayName.trim().isEmpty()) {
                    names.put(entry.getKey(), data.displayName.trim());
                    changed = true;
                }
            }
            if (changed) cf.setResult(names);
        }));

        patcher.patch(WidgetChatListAdapterItemMessage.class.getDeclaredMethod("configureItemTag", Message.class, boolean.class), new Hook(cf -> {
            try {
                Message m = (Message) cf.args[0];
                if (m.getAuthor() == null) return;
                CoreUser au = new CoreUser(m.getAuthor());
                UserData data = users.get(au.getId());
                if (data != null && data.avatarUrl != null && !data.avatarUrl.trim().isEmpty()) {
                    View av = (View) ReflectUtils.getField(cf.thisObject, "itemAvatar");
                    if (av instanceof ImageView) {
                        ImageView avatar = (ImageView) av;
                        String url = data.avatarUrl.trim();
                        Thread t = new Thread(() -> {
                            try {
                                java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                                new Http.Request(url).execute().pipe(baos);
                                byte[] bytes = baos.toByteArray();
                                android.graphics.Bitmap bmp = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                                if (bmp != null) Utils.mainThread.post(() -> avatar.setImageBitmap(bmp));
                            } catch (Throwable ignored) { }
                        });
                        t.start();
                    }
                }
            } catch (Throwable ignored) { }
        }));

        patcher.patch(WidgetChatListActions.class.getDeclaredMethod("configureUI", WidgetChatListActions.Model.class), new Hook(cf -> {
            WidgetChatListActions.Model model = (WidgetChatListActions.Model) cf.args[0];
            Message message = model.getMessage();
            WidgetChatListActions actions = (WidgetChatListActions) cf.thisObject;
            NestedScrollView scrollView = (NestedScrollView) actions.getView();
            LinearLayout lay = (LinearLayout) scrollView.getChildAt(0);

            if (lay.findViewById(menuItemId) != null) return;

            TextView tw = new TextView(lay.getContext(), null, 0, com.lytefast.flexinput.R.i.UiKit_Settings_Item_Icon);
            tw.setId(menuItemId);
            tw.setText("Edit User");
            if (editIcon != null) {
                editIcon.mutate().setTint(ColorCompat.getThemedColor(lay.getContext(), com.lytefast.flexinput.R.b.colorInteractiveNormal));
            }
            tw.setCompoundDrawablesRelativeWithIntrinsicBounds(editIcon, null, null, null);
            lay.addView(tw, 8);

            tw.setOnClickListener(v -> {
                actions.dismiss();
                promptEdit(message);
            });
        }));
    }

        private void promptEdit(Message message) {
        CoreUser author = new CoreUser(message.getAuthor());
        UserEditSheet sheet = new UserEditSheet(author.getId(), author.getUsername());
        sheet.show(Utils.appActivity.getSupportFragmentManager(), "useredit-sheet");
    }

    public void save() {
        settings.setObject("users", users);
    }

    @Override
    public void stop(Context context) {
        patcher.unpatchAll();
    }
}
