package com.github.eggs.localrename;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import androidx.core.widget.NestedScrollView;

import com.aliucord.Utils;
import com.aliucord.annotations.AliucordPlugin;
import com.aliucord.entities.Plugin;
import com.aliucord.fragments.InputDialog;
import com.aliucord.patcher.Hook;
import com.aliucord.patcher.PreHook;
import com.discord.models.message.Message;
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
public class LocalRename extends Plugin {

    public static LocalRename INSTANCE;

    public Map<Long, RenameData> renames = settings.getObject(
            "renames",
            new HashMap<Long, RenameData>(),
            TypeToken.getParameterized(HashMap.class, Long.class, RenameData.class).getType()
    );

    private final int menuItemId = View.generateViewId();
    private Drawable editIcon;

    @Override
    public void start(Context context) throws Throwable {
        INSTANCE = this;
        editIcon = ContextCompat.getDrawable(context, com.lytefast.flexinput.R.e.ic_edit_24dp);
        settingsTab = new SettingsTab(PluginSettings.class, SettingsTab.Type.BOTTOM_SHEET).withArgs(settings);

        logger.info("LR p1");
        patcher.patch(CoreUser.class.getDeclaredMethod("getUsername"), new PreHook(cf -> {
            CoreUser user = (CoreUser) cf.thisObject;
            RenameData data = renames.get(user.getId());
            if (data != null && data.displayName != null && !data.displayName.isEmpty()) {
                cf.setResult(data.displayName);
            }
        }));

        logger.info("LR p2");
        patcher.patch(MessageEntry.class.getDeclaredMethod("getNickOrUsernames"), new Hook(cf -> {
            Object result = cf.getResult();
            if (!(result instanceof Map)) return;
            Map<Long, String> names = new HashMap<>((Map<Long, String>) result);
            boolean changed = false;
            for (Map.Entry<Long, String> entry : names.entrySet()) {
                RenameData data = renames.get(entry.getKey());
                if (data != null && data.displayName != null && !data.displayName.isEmpty()) {
                    names.put(entry.getKey(), data.displayName);
                    changed = true;
                }
            }
            if (changed) cf.setResult(names);
        }));

        logger.info("LR p3");
        patcher.patch(WidgetChatListActions.class.getDeclaredMethod("configureUI", WidgetChatListActions.Model.class), new Hook(cf -> {
            WidgetChatListActions.Model model = (WidgetChatListActions.Model) cf.args[0];
            Message message = model.getMessage();
            WidgetChatListActions actions = (WidgetChatListActions) cf.thisObject;
            logger.info("LR hook fired");
            NestedScrollView scrollView = (NestedScrollView) actions.getView();
            LinearLayout lay = (LinearLayout) scrollView.getChildAt(0);

            if (lay.findViewById(menuItemId) != null) return;

            TextView tw = new TextView(lay.getContext(), null, 0, com.lytefast.flexinput.R.i.UiKit_Settings_Item_Icon);
            tw.setId(menuItemId);
            tw.setText("Rename User");
            if (editIcon != null) {
                editIcon.mutate().setTint(ColorCompat.getThemedColor(lay.getContext(), com.lytefast.flexinput.R.b.colorInteractiveNormal));
            }
            tw.setCompoundDrawablesRelativeWithIntrinsicBounds(editIcon, null, null, null);
            lay.addView(tw, 8);

            tw.setOnClickListener(v -> {
                actions.dismiss();
                promptRename(message);
            });
        }));
    }

    private void promptRename(Message message) {
        CoreUser author = new CoreUser(message.getAuthor());
        long userId = author.getId();

        RenameData data = renames.get(userId);
        if (data == null) {
            data = new RenameData(userId, null, author.getUsername());
            renames.put(userId, data);
        }
        final RenameData rd = data;

        InputDialog dialog = new InputDialog()
                .setTitle("Rename User Locally")
                .setPlaceholderText(data.originalName)
                .setDescription("Visible only to you. Leave empty to reset.");

        dialog.setOnDialogShownListener(v -> {
            if (rd.displayName != null) {
                dialog.getInputLayout().getEditText().setText(rd.displayName);
            }
        });
        dialog.setOnOkListener(v -> {
            String input = dialog.getInput();
            if (input == null) input = "";
            input = input.trim();
            if (input.isEmpty()) {
                renames.remove(userId);
            } else {
                rd.displayName = input;
            }
            save();
            WidgetChatList chatList = Utils.widgetChatList;
            if (chatList != null) {
                Object adapterObj = WidgetChatList.access$getAdapter$p(chatList);
                if (adapterObj instanceof WidgetChatListAdapter) {
                    ((WidgetChatListAdapter) adapterObj).notifyDataSetChanged();
                }
            }
            dialog.dismiss();
        });
        dialog.show(Utils.appActivity.getSupportFragmentManager(), "local-rename");
    }

    public void save() {
        settings.setObject("renames", renames);
    }


    @Override
    public void stop(Context context) {
        patcher.unpatchAll();
    }
}
