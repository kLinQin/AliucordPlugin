package com.github.eggs.useredit;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.util.TypedValue;

import androidx.core.content.res.ResourcesCompat;

import com.aliucord.Constants;
import com.aliucord.api.SettingsAPI;
import com.aliucord.fragments.ConfirmDialog;
import com.aliucord.utils.DimenUtils;
import com.aliucord.views.Button;
import com.aliucord.views.DangerButton;
import com.aliucord.widgets.BottomSheet;
import com.lytefast.flexinput.R;

public class PluginSettings extends BottomSheet {
    private static int themedTextColor(android.content.Context ctx) {
        TypedValue tValue = new TypedValue();
        int attr = com.aliucord.Utils.getResId("colorTextNormal", "attr");
        if (attr != 0 && ctx.getTheme().resolveAttribute(attr, tValue, true)) {
            return tValue.data;
        }
        return ctx.getResources().getColor(android.R.color.white);
    }



    private final SettingsAPI settings;
    private LinearLayout list;

    public PluginSettings(SettingsAPI settings) {
        this.settings = settings;
    }

    @Override
    public void onViewCreated(View view, Bundle bundle) {
        super.onViewCreated(view, bundle);
        setPadding(20);
        var ctx = requireContext();

        TextView title = new TextView(ctx, null, 0, R.i.UiKit_Settings_Item_Header);
        title.setText("User Edit");
        title.setTypeface(ResourcesCompat.getFont(ctx, Constants.Fonts.whitney_semibold));
        title.setGravity(Gravity.START);
        addView(title);

        list = new LinearLayout(ctx);
        list.setOrientation(LinearLayout.VERTICAL);
        addView(list);

        rebuild();
    }

    private void rebuild() {
        list.removeAllViews();
        var ctx = list.getContext();
        UserEdit plugin = UserEdit.INSTANCE;
        if (plugin == null || plugin.users.isEmpty()) {
            TextView empty = new TextView(ctx);
            empty.setTextColor(themedTextColor(ctx));
            empty.setText("No edited users yet.\nTap \"Edit User\" on a message to customize how that user appears.");
            empty.setPadding(DimenUtils.dpToPx(16), DimenUtils.dpToPx(10), 0, 0);
            list.addView(empty);
            return;
        }

        for (var entry : plugin.users.entrySet()) {
            UserData data = entry.getValue();
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);

            TextView label = new TextView(ctx);
            label.setTextColor(themedTextColor(ctx));
            label.setText(data.displayName != null ? data.displayName : String.valueOf(data.userId));
            label.setSingleLine(true);
            label.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(label);

            Button edit = new Button(ctx);
            edit.setText("Edit");
            edit.setOnClickListener(v -> {
                UserEditSheet sheet = new UserEditSheet(data.userId, null);
                sheet.show(getParentFragmentManager(), "useredit-edit");
            });
            LinearLayout.LayoutParams editLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            editLp.setMargins(0, 0, DimenUtils.dpToPx(4), 0);
            edit.setLayoutParams(editLp);
            row.addView(edit);

            DangerButton delete = new DangerButton(ctx);
            delete.setText("Delete");
            delete.setOnClickListener(v -> confirmDelete(data));
            LinearLayout.LayoutParams deleteLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            deleteLp.setMargins(DimenUtils.dpToPx(4), 0, 0, 0);
            delete.setLayoutParams(deleteLp);
            row.addView(delete);

            list.addView(row);
        }

        DangerButton resetAll = new DangerButton(ctx);
        resetAll.setText("Reset All");
        resetAll.setOnClickListener(v -> {
            ConfirmDialog confirm = new ConfirmDialog().setTitle("Reset All?").setDescription("Remove every local user edit.");
            confirm.setIsDangerous(true);
            confirm.setOnOkListener(ok -> {
                plugin.users.clear();
                plugin.save();
                confirm.dismiss();
                rebuild();
            });
            confirm.setOnCancelListener(c -> confirm.dismiss());
            confirm.show(getParentFragmentManager(), "useredit-reset-all");
        });
        list.addView(resetAll);
    }

    private void confirmDelete(UserData data) {
        ConfirmDialog confirm = new ConfirmDialog().setTitle("Delete?").setDescription("Remove this user's edits?");
        confirm.setIsDangerous(true);
        confirm.setOnOkListener(ok -> {
            UserEdit.INSTANCE.users.remove(data.userId);
            UserEdit.INSTANCE.save();
            confirm.dismiss();
            rebuild();
        });
        confirm.setOnCancelListener(c -> confirm.dismiss());
        confirm.show(getParentFragmentManager(), "useredit-delete");
    }
}
