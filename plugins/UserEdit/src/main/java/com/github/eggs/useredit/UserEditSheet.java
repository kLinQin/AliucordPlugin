package com.github.eggs.useredit;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.content.res.ColorStateList;
import android.util.TypedValue;

import androidx.core.content.res.ResourcesCompat;

import com.aliucord.Constants;
import com.aliucord.Utils;
import com.aliucord.utils.DimenUtils;
import com.aliucord.views.Button;
import com.aliucord.views.DangerButton;
import com.aliucord.widgets.BottomSheet;
import com.discord.widgets.chat.list.WidgetChatList;
import com.discord.widgets.chat.list.adapter.WidgetChatListAdapter;
import com.lytefast.flexinput.R;

public class UserEditSheet extends BottomSheet {

    private final long userId;
    private final String originalName;

    public UserEditSheet(long userId, String originalName) {
        this.userId = userId;
        this.originalName = originalName;
    }

    @Override
    public void onViewCreated(View view, Bundle bundle) {
        super.onViewCreated(view, bundle);
        setPadding(20);
        var ctx = requireContext();

        ScrollView scroll = new ScrollView(ctx);
        LinearLayout list = new LinearLayout(ctx);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);

        TextView title = new TextView(ctx, null, 0, R.i.UiKit_Settings_Item_Header);
        title.setText("Edit User");
        title.setGravity(Gravity.START);
        title.setTextColor(themedTextColor(ctx));
        list.addView(title);

        UserEdit plugin = UserEdit.INSTANCE;
        UserData data = plugin.users.get(userId);
        if (data == null) {
            data = new UserData(userId);
            plugin.users.put(userId, data);
        }
        final UserData current = data;

        list.addView(field(ctx, "Display Name (empty = reset)", current.displayName));
        final EditText nameInput = lastField;
        list.addView(field(ctx, "Avatar URL", current.avatarUrl));
        final EditText avatarInput = lastField;

        Button save = new Button(ctx);
        save.setText("Save");
        save.setOnClickListener(v -> {
            current.displayName = emptyToNull(nameInput.getText().toString());
            current.avatarUrl = emptyToNull(avatarInput.getText().toString());
            if (current.isEmpty()) {
                plugin.users.remove(userId);
            }
            plugin.save();
            WidgetChatList chatList = Utils.widgetChatList;
            if (chatList != null) {
                Object adapterObj = WidgetChatList.access$getAdapter$p(chatList);
                if (adapterObj instanceof WidgetChatListAdapter) {
                    ((WidgetChatListAdapter) adapterObj).notifyDataSetChanged();
                }
            }
            dismiss();
        });
        LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        saveLp.topMargin = DimenUtils.dpToPx(12);
        save.setLayoutParams(saveLp);
        list.addView(save);

        DangerButton reset = new DangerButton(ctx);
        reset.setText("Reset All");
        reset.setOnClickListener(v -> {
            plugin.users.remove(userId);
            plugin.save();
            dismiss();
        });
        LinearLayout.LayoutParams resetLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        resetLp.topMargin = DimenUtils.dpToPx(8);
        reset.setLayoutParams(resetLp);
        list.addView(reset);

        addView(scroll);
    }

    private EditText lastField;

    private static int themedColor(android.content.Context ctx, String attr) {
        TypedValue tValue = new TypedValue();
        int id = com.aliucord.Utils.getResId(attr, "attr");
        if (id != 0 && ctx.getTheme().resolveAttribute(id, tValue, true)) {
            return tValue.data;
        }
        return 0;
    }

    private static int themedTextColor(android.content.Context ctx) {
        TypedValue tValue = new TypedValue();
        int attr = com.aliucord.Utils.getResId("colorTextNormal", "attr");
        if (attr != 0 && ctx.getTheme().resolveAttribute(attr, tValue, true)) {
            return tValue.data;
        }
        return ctx.getResources().getColor(android.R.color.white);
    }

    private LinearLayout field(android.content.Context ctx, String label, String value) {
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);
        TextView labelView = new TextView(ctx);
        labelView.setText(label);
        labelView.setTextSize(14);
        labelView.setTextColor(themedTextColor(ctx));
        labelView.setTypeface(ResourcesCompat.getFont(ctx, Constants.Fonts.whitney_medium));
        wrap.addView(labelView);

        EditText input = new EditText(ctx);
        input.setSingleLine(true);
        input.setTypeface(ResourcesCompat.getFont(ctx, Constants.Fonts.whitney_medium));

        input.setHint(originalName);
        int textColor = themedTextColor(ctx);
        input.setTextColor(textColor);
        int accent = themedColor(ctx, "colorMuted");
        if (accent == 0) accent = (textColor & 0x00FFFFFF) | 0x80000000;
        input.setHintTextColor(accent);
        input.setBackgroundTintList(ColorStateList.valueOf(accent));

        if (value != null) input.setText(value);
        int pad = DimenUtils.dpToPx(8);
        input.setPadding(pad, pad, pad, pad);
        wrap.addView(input);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = DimenUtils.dpToPx(4);
        lp.bottomMargin = DimenUtils.dpToPx(10);
        wrap.setLayoutParams(lp);
        lastField = input;
        return wrap;
    }

    private static String emptyToNull(String s) {
        String t = s == null ? "" : s.trim();
        return t.isEmpty() ? null : t;
    }
}
