package com.github.eggs.localrename;

import android.view.Gravity;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.res.ResourcesCompat;

import com.aliucord.Constants;
import com.aliucord.api.SettingsAPI;
import com.aliucord.fragments.ConfirmDialog;
import com.aliucord.fragments.InputDialog;
import com.aliucord.utils.DimenUtils;
import com.aliucord.views.Button;
import com.aliucord.views.DangerButton;
import com.aliucord.widgets.BottomSheet;
import com.lytefast.flexinput.R;

public class PluginSettings extends BottomSheet {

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
        title.setText("Local Rename");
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
        LocalRename plugin = LocalRename.INSTANCE;
        if (plugin == null || plugin.renames.isEmpty()) {
            TextView empty = new TextView(ctx);
            empty.setText("No local renames yet.\nLong-press a message, then tap \"Rename User\".");
            empty.setPadding(DimenUtils.dpToPx(16), DimenUtils.dpToPx(10), 0, 0);
            list.addView(empty);
            return;
        }

        for (var entry : plugin.renames.entrySet()) {
            RenameData data = entry.getValue();
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);

            TextView label = new TextView(ctx);
            label.setText(data.displayName != null ? data.displayName : data.originalName);
            android.util.TypedValue tValue = new android.util.TypedValue();
            int textAttr = com.aliucord.Utils.getResId("colorTextNormal", "attr");
            if (textAttr != 0 && ctx.getTheme().resolveAttribute(textAttr, tValue, true)) {
                label.setTextColor(tValue.data);
            }
            label.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(label);

            Button edit = new Button(ctx);
            edit.setText("Edit");
            edit.setOnClickListener(v -> showEdit(data));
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
        resetAll.setText("Reset All Renames");
        resetAll.setOnClickListener(v -> {
            ConfirmDialog confirm = new ConfirmDialog().setTitle("Reset All Renames?").setDescription("Remove every local rename.");
            confirm.setIsDangerous(true);
            confirm.setOnOkListener(ok -> {
                plugin.renames.clear();
                plugin.save();
                confirm.dismiss();
                rebuild();
            });
            confirm.setOnCancelListener(c -> confirm.dismiss());
            confirm.show(getParentFragmentManager(), "reset-all-renames");
        });
        list.addView(resetAll);
    }

    private void showEdit(RenameData data) {
        InputDialog dialog = new InputDialog().setTitle("Edit Local Name").setPlaceholderText(data.originalName);
        dialog.setOnDialogShownListener(v -> {
            if (data.displayName != null) dialog.getInputLayout().getEditText().setText(data.displayName);
        });
        dialog.setOnOkListener(v -> {
            String input = dialog.getInput();
            if (input == null) input = "";
            input = input.trim();
            LocalRename plugin = LocalRename.INSTANCE;
            if (input.isEmpty()) {
                plugin.renames.remove(data.userId);
            } else {
                data.displayName = input;
            }
            plugin.save();
            dialog.dismiss();
            rebuild();
        });
        dialog.show(getParentFragmentManager(), "edit-rename");
    }

    private void confirmDelete(RenameData data) {
        ConfirmDialog confirm = new ConfirmDialog().setTitle("Delete Local Name?").setDescription("Reset to \"" + data.originalName + "\"?");
        confirm.setIsDangerous(true);
        confirm.setOnOkListener(ok -> {
            LocalRename.INSTANCE.renames.remove(data.userId);
            LocalRename.INSTANCE.save();
            confirm.dismiss();
            rebuild();
        });
        confirm.setOnCancelListener(c -> confirm.dismiss());
        confirm.show(getParentFragmentManager(), "delete-rename");
    }
}
