/*
 * This is the source code of Telegram for Android v. 5.x.x.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 */

package org.telegram.ui.Cells;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RadioButton;

import java.util.ArrayList;

public class DialogRadioCell extends FrameLayout {

    public int itemId;

    private TextView textView;
    private TextView valueTextView;
    private RadioButton radioButton;
    private boolean needDivider;
    private int padding = 23;

    private boolean isM3Expressive() {
        return xyz.nextalone.nagram.ui.UIStyleEngine.isMaterial3Expressive();
    }

    public DialogRadioCell(Context context) {
        this(context, false);
    }

    public DialogRadioCell(Context context, boolean dialog) {
        super(context);

        textView = new TextView(context);
        if (dialog) {
            ThemeBind.textColor(textView, Theme.key_dialogTextBlack);
        } else {
            ThemeBind.textColor(textView, Theme.key_windowBackgroundWhiteBlackText);
        }
        textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        textView.setLines(1);
        textView.setMaxLines(1);
        textView.setSingleLine(true);
        textView.setEllipsize(TextUtils.TruncateAt.END);
        textView.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL);
        addView(textView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP, LocaleController.isRTL ? 61 : 23, 0, LocaleController.isRTL ? 23 : 61, 0));

        valueTextView = new TextView(context);
        if (dialog) {
            ThemeBind.textColor(valueTextView, Theme.key_dialogTextBlue2);
        } else {
            ThemeBind.textColor(valueTextView, Theme.key_windowBackgroundWhiteValueText);
        }
        valueTextView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        valueTextView.setLines(1);
        valueTextView.setMaxLines(1);
        valueTextView.setSingleLine(true);
        valueTextView.setEllipsize(TextUtils.TruncateAt.END);
        valueTextView.setGravity((LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT) | Gravity.CENTER_VERTICAL);
        valueTextView.setVisibility(View.GONE);
        addView(valueTextView, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.MATCH_PARENT, (LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT) | Gravity.TOP, 23, 0, 23, 0));

        radioButton = new RadioButton(context);
        radioButton.setSize(dp(isM3Expressive() ? 22 : 20));
        if (dialog) {
            ThemeBind.radioColors(radioButton, Theme.key_dialogRadioBackground, Theme.key_dialogRadioBackgroundChecked);
        } else {
            ThemeBind.radioColors(radioButton, Theme.key_radioBackground, Theme.key_radioBackgroundChecked);
        }
        addView(radioButton, LayoutHelper.createFrame(isM3Expressive() ? 24 : 22, isM3Expressive() ? 24 : 22, (LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT) | (isM3Expressive() ? Gravity.CENTER_VERTICAL : Gravity.TOP), 20, isM3Expressive() ? 0 : 15, 20, 0));

        updateLayout();
    }

    /** Horizontal text padding: 23 in dialogs, 21 in settings lists to line up with headers and switches. */
    public void setHorizontalPadding(int paddingDp) {
        if (padding != paddingDp) {
            padding = paddingDp;
            ((MarginLayoutParams) valueTextView.getLayoutParams()).leftMargin = dp(paddingDp);
            ((MarginLayoutParams) valueTextView.getLayoutParams()).rightMargin = dp(paddingDp);
            updateLayout();
        }
    }

    private void updateLayout() {
        textView.setLayoutParams(
            valueTextView.getVisibility() == View.VISIBLE ?
                LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP, LocaleController.isRTL ? padding : 61, 0, LocaleController.isRTL ? 61 : padding, 0) :
                LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP, LocaleController.isRTL ? 61 : padding, 0, LocaleController.isRTL ? padding : 61, 0)
        );
        radioButton.setLayoutParams(
            valueTextView.getVisibility() == View.VISIBLE ?
                LayoutHelper.createFrame(isM3Expressive() ? 24 : 22, isM3Expressive() ? 24 : 22, (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | (isM3Expressive() ? Gravity.CENTER_VERTICAL : Gravity.TOP), 20, isM3Expressive() ? 0 : 15, 20, 0) :
                LayoutHelper.createFrame(isM3Expressive() ? 24 : 22, isM3Expressive() ? 24 : 22, (LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT) | (isM3Expressive() ? Gravity.CENTER_VERTICAL : Gravity.TOP), 20, isM3Expressive() ? 0 : 15, 20, 0)
        );
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), dp(isM3Expressive() ? 56 : 50) + (needDivider ? 1 : 0));

        int availableWidth = getMeasuredWidth() - getPaddingLeft() - getPaddingRight() - dp(61 + (isM3Expressive() ? 23 : padding) + (valueTextView.getVisibility() == View.VISIBLE ? 12 : 0));
        int radioSize = dp(isM3Expressive() ? 24 : 22);
        radioButton.measure(MeasureSpec.makeMeasureSpec(radioSize, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(radioSize, MeasureSpec.EXACTLY));
        if (valueTextView.getVisibility() == View.VISIBLE) {
            valueTextView.measure(MeasureSpec.makeMeasureSpec(availableWidth, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(getMeasuredHeight(), MeasureSpec.EXACTLY));
            availableWidth -= valueTextView.getMeasuredWidth() + dp(12);
        }
        textView.measure(MeasureSpec.makeMeasureSpec(availableWidth, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(getMeasuredHeight(), MeasureSpec.EXACTLY));
    }

    public void setTextColor(int color) {
        textView.setTextColor(color);
    }

    public void setText(CharSequence text, boolean checked, boolean divider) {
        valueTextView.setVisibility(View.GONE);
        textView.setText(text);
        radioButton.setChecked(checked, false);
        needDivider = divider;
        updateLayout();
        setWillNotDraw(!divider);
    }

    public void setTextAndValue(CharSequence text, CharSequence value, boolean checked, boolean divider) {
        valueTextView.setVisibility(View.VISIBLE);
        valueTextView.setText(value);
        textView.setText(text);
        radioButton.setChecked(checked, false);
        needDivider = divider;
        updateLayout();
        setWillNotDraw(!divider);
    }

    public boolean isChecked() {
        return radioButton.isChecked();
    }

    public void setChecked(boolean checked, boolean animated) {
        radioButton.setChecked(checked, animated);
    }

    public void setEnabled(boolean value, boolean animated) {
        super.setEnabled(value);
        if (animated) {
            textView.animate().alpha(value ? 1.0f : 0.5f).start();
            valueTextView.animate().alpha(value ? 1.0f : 0.5f).start();
            radioButton.animate().alpha(value ? 1.0f : 0.5f).start();
        } else {
            textView.setAlpha(value ? 1.0f : 0.5f);
            valueTextView.setAlpha(value ? 1.0f : 0.5f);
            radioButton.setAlpha(value ? 1.0f : 0.5f);
        }
    }

   public void setEnabled(boolean value, ArrayList<Animator> animators) {
        if (animators != null) {
            animators.add(ObjectAnimator.ofFloat(textView, "alpha", value ? 1.0f : 0.5f));
            animators.add(ObjectAnimator.ofFloat(valueTextView, "alpha", value ? 1.0f : 0.5f));
            animators.add(ObjectAnimator.ofFloat(radioButton, "alpha", value ? 1.0f : 0.5f));
        } else {
            textView.setAlpha(value ? 1.0f : 0.5f);
            valueTextView.setAlpha(value ? 1.0f : 0.5f);
            radioButton.setAlpha(value ? 1.0f : 0.5f);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (needDivider) {
            int alpha = Theme.dividerPaint.getAlpha();
            if (isM3Expressive()) {
                Theme.dividerPaint.setAlpha((int) (alpha * 0.38f));
            }
            int divPadding = isM3Expressive() ? 23 : padding;
            canvas.drawLine(dp(LocaleController.isRTL ? 0 : divPadding), getHeight() - 1, getMeasuredWidth() - dp(LocaleController.isRTL ? divPadding : 0), getHeight() - 1, Theme.dividerPaint);
            Theme.dividerPaint.setAlpha(alpha);
        }
    }
}
