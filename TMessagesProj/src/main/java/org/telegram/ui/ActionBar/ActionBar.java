/*
 * This is the source code of Telegram for Android v. 5.x.x.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 */

package org.telegram.ui.ActionBar;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;
import static org.telegram.messenger.AndroidUtilities.find;
import static org.telegram.messenger.AndroidUtilities.lerp;
import static org.telegram.messenger.LocaleController.getString;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Build;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.VectorDrawable;
import android.text.Layout;
import android.text.SpannableString;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.transition.ChangeBounds;
import android.transition.Fade;
import android.transition.TransitionManager;
import android.transition.TransitionSet;
import android.transition.TransitionValues;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewPropertyAnimator;
import android.view.animation.Interpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.appcompat.widget.AppCompatImageView;
import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.Adapters.FiltersView;
import org.telegram.ui.Components.AnimatedEmojiDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.ChatAvatarContainer;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.EllipsizeSpanAnimator;
import org.telegram.ui.Components.FireworksEffect;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.ScaleStateListAnimator;
import org.telegram.ui.Components.SectionsScrollView;
import org.telegram.ui.Components.SizeNotifierFrameLayout;
import org.telegram.ui.Components.SnowflakesEffect;
import org.telegram.ui.Components.blur3.BlurredBackgroundDrawableViewFactory;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundColorProvider;
import org.telegram.ui.Components.blur3.drawable.color.impl.BlurredBackgroundProviderImpl;
import org.telegram.utils.glass.source.GlassSourceColor;
import org.telegram.utils.glass.source.GlassSourceRenderNode;
import org.telegram.ui.Components.chat.ViewPositionWatcher;
import org.telegram.utils.glass.source.GlassSourceCrossfade;
import org.telegram.ui.MainTabsLayout;

import java.util.ArrayList;

import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.animator.ReplaceAnimator;
import java.util.HashSet;

import tw.nekomimi.nekogram.NekoConfig;
import xyz.nextalone.nagram.NaConfig;

public class ActionBar extends FrameLayout implements FactorAnimator.Target, Theme.Colorable, MenuOverlayHost {

    public static class ActionBarMenuOnItemClick {
        public void onItemClick(int id) {

        }

        public boolean canOpenMenu() {
            return true;
        }
    }

    private BlurredBackgroundDrawable glassDrawable;
    private BlurredBackgroundDrawable glassDrawableBack;
    private BlurredBackgroundDrawable glassDrawableMenu;
    private final org.telegram.ui.Components.M3PressMorphHelper glassBackMorphHelper = new org.telegram.ui.Components.M3PressMorphHelper(this);
    private final org.telegram.ui.Components.M3PressMorphHelper glassMenuMorphHelper = new org.telegram.ui.Components.M3PressMorphHelper(this);

    public void onMenuPressed(boolean pressed) {
        glassMenuMorphHelper.setPressed(pressed);
    }

    private INavigationLayout.BackButtonState backButtonState = INavigationLayout.BackButtonState.BACK;
    public UnreadImageView backButtonImageView;
    private BackupImageView avatarSearchImageView;
    private Drawable backButtonDrawable;
    private final SimpleTextView[] titleTextView = new SimpleTextView[2];
    private SimpleTextView subtitleTextView;
    private SimpleTextView additionalSubtitleTextView;
    private View actionModeTop;
    private int actionModeColor;
    private int actionBarColor;
    private boolean isMenuOffsetSuppressed;
    public ActionBarMenu menu;
    private ActionBarMenu actionMode;
    private String actionModeTag;
    private boolean ignoreLayoutRequest;
    protected boolean occupyStatusBar = true;
    protected boolean actionModeVisible;
    private boolean addToContainer = true;
    private boolean clipContent;
    private boolean interceptTouches = true;
    private boolean forceSkipTouches;
    private int extraHeight;
    private boolean m3LargeFlexible;
    private float m3CollapseProgress = 0.0f;
    private int m3ExpandedExtraHeight = AndroidUtilities.dp(76);
    private AnimatorSet actionModeAnimation;
    private View actionModeExtraView;
    private View actionModeTranslationView;
    private View actionModeShowingView;
    private View[] actionModeHidingViews;

    private boolean supportsHolidayImage;
    private SnowflakesEffect snowflakesEffect;
    private FireworksEffect fireworksEffect;
    private Paint.FontMetricsInt fontMetricsInt;
    private boolean manualStart;
    private Rect rect;

    private int titleRightMargin;

    private boolean allowOverlayTitle;
    private CharSequence lastTitle;
    private Drawable lastRightDrawable;
    private OnClickListener rightDrawableOnClickListener;
    private CharSequence lastOverlayTitle;
    private Object[] overlayTitleToSet = new Object[3];
    private Runnable lastRunnable;
    private boolean titleOverlayShown;
    private Runnable titleActionRunnable;
    private boolean castShadows = true;
    private boolean titleScrollNonFitText;
    private int shadowAlpha = 0xFF;

    public boolean menuOccupyBack;
    protected boolean isSearchFieldVisible;
    public float searchFieldVisibleAlpha;
    public int itemsBackgroundColor;
    protected int itemsActionModeBackgroundColor;
    protected int itemsColor;
    protected int itemsActionModeColor;
    private boolean isBackOverlayVisible;
    protected BaseFragment parentFragment;
    public ActionBarMenuOnItemClick actionBarMenuOnItemClick;
    private int titleColorToSet = 0;
    private boolean overlayTitleAnimation;
    private boolean titleAnimationRunning;
    private boolean fromBottom;
    private boolean centerScale;
    private CharSequence subtitle;
    private boolean drawBackButton;
    private boolean attached;
    private boolean resumed;
    private boolean attachState;
    private FrameLayout titlesContainer;
    private boolean useContainerForTitles;
    private boolean centerTitleAndGlass;
    private boolean drawSectionsBackground;

    private View.OnTouchListener interceptTouchEventListener;
    private final Theme.ResourcesProvider resourcesProvider;

    SizeNotifierFrameLayout contentView;
    boolean blurredBackground;
    public Paint blurScrimPaint = new Paint();
    Rect rectTmp = new Rect();

    EllipsizeSpanAnimator ellipsizeSpanAnimator = new EllipsizeSpanAnimator(this);

    public ActionBar(Context context) {
        this(context, null);
    }

    public ActionBar(Context context, Theme.ResourcesProvider resourcesProvider) {
        super(context);
        this.resourcesProvider = resourcesProvider;
        setOnClickListener(v -> {
            if (isSearchFieldVisible()) {
                return;
            }
            if (titleActionRunnable != null) {
                titleActionRunnable.run();
            }
        });
    }

    private boolean glassMode;
    private boolean glassOnlyBack;
    private boolean glassModeIsForum;

    private ChatAvatarContainer chatAvatarContainer;
    public boolean doNotDrawCenterGlass;

    public void setGlassOnlyBack() {
        glassOnlyBack = true;
    }

    public void setChatAvatarContainer(ChatAvatarContainer chatAvatarContainer) {
        this.chatAvatarContainer = chatAvatarContainer;
    }

    public void setupGlass(BlurredBackgroundDrawableViewFactory factory, BlurredBackgroundColorProvider colorProvider) {
        setupGlass(factory, colorProvider, false);
    }

    public void setupGlass(BlurredBackgroundDrawableViewFactory factory,
                           BlurredBackgroundColorProvider colorProvider,
                           boolean isForum) {
        setBackground(null);
        setClipChildren(false);
        glassMode = true;
        glassModeIsForum = isForum;
        glassFactory = factory;
        glassColorProvider = colorProvider;

        float rad = xyz.nextalone.nagram.ui.UIStyleEngine.isMaterial3Expressive() ? dp(20) : dp(23);

        glassDrawable = factory.create(this)
                .setColorProvider(colorProvider)
                .setPadding(dp(6));
        if (isForum) {
            glassDrawable.setRadius(dp(18.33f), rad, rad, dp(18.33f));
        } else {
            glassDrawable.setRadius(rad);
        }

        glassDrawableBack = factory.create(this)
            .setColorProvider(colorProvider)
            .setRadius(rad)
            .setPadding(dp(6));

        glassDrawableMenu = factory.create(this)
            .setColorProvider(colorProvider)
            .setRadius(rad)
            .setPadding(dp(6));

        if (menu != null) {
            menu.setTranslationX(xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() ? 0 : -dp(10));
            menu.setGlassMode(true);
        }
        if (actionMode != null) {
            actionMode.setTranslationX(xyz.nextalone.nagram.ui.UIStyleEngine.isMaterial3Expressive() ? 0 : -dp(10));
            actionMode.setGlassMode(true);
        }
        if (backButtonImageView != null) {
            if (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass()) {
                backButtonImageView.setTranslationX(0);
                backButtonImageView.setPadding(0, 0, 0, 0);
                if (backButtonImageView.getLayoutParams() != null) {
                    backButtonImageView.getLayoutParams().width = dp(58);
                }
                updateBackButtonBackground();
            } else {
                backButtonImageView.setTranslationX(dp(2));
            }
        }
    }

    public boolean isGlassMode() {
        return glassMode;
    }

    /* Menus in the overlay of the screen (see ActionBarMenuItem#setSubMenuOverlayProvider) */

    private BlurredBackgroundDrawableViewFactory glassFactory;
    private BlurredBackgroundColorProvider glassColorProvider;
    private BlurredBackgroundDrawableViewFactory menuGlassFactory;
    private GlassSourceCrossfade menuGlassSource;
    private int menuRise;
    private SimpleActionBarMenuOverlay openMenuOverlay;
    private ActionBarMenuItem openMenuItem;
    private final RectF menuItemRect = new RectF();

    /**
     * The glass of the menus in the overlay: the glass of the buttons going over to frosted glass by {@code source}'s
     * progress; without a factory the menus are on the glass of the buttons.
     */
    public void setMenuGlass(BlurredBackgroundDrawableViewFactory factory, GlassSourceCrossfade source) {
        menuGlassFactory = factory;
        menuGlassSource = source;
    }

    public void setMenuRise(int rise) {
        menuRise = rise;
    }

    @Override
    public int getMenuRise() {
        return menuRise;
    }

    @Override
    public BlurredBackgroundDrawable createMenuGlass(View owner) {
        final BlurredBackgroundDrawableViewFactory factory = menuGlassFactory != null ? menuGlassFactory : glassFactory;
        if (factory == null) {
            return null;
        }
        return factory.create(owner).setColorProvider(glassColorProvider).setRadius(dp(23)).setPadding(dp(6));
    }

    @Override
    public BlurredBackgroundColorProvider getMenuGlassColorProvider() {
        return glassColorProvider;
    }

    @Override
    public int getButtonsGlassBackgroundColor() {
        return glassColorProvider != null ? glassColorProvider.getBackgroundColor() : 0;
    }

    @Override
    public BlurredBackgroundColorProvider getButtonsGlassColorProvider() {
        return glassColorProvider;
    }

    @Override
    public boolean hasMenuGlassStroke() {
        return true;
    }

    @Override
    public void setMenuGlassFrostedProgress(float progress) {
        if (menuGlassSource != null) {
            menuGlassSource.setProgress(progress);
        }
    }

    @Override
    public boolean getMenuItemGlassRect(ActionBarMenuItem item, RectF out) {
        final int p = dp(6);
        if (item.getParent() == menu && glassDrawableMenu != null && !doNotDrawGlassMenu && !glassOnlyBack
                && searchFactor == 0 && getActionModeFactor() == 0 && !glassDrawableMenu.getBounds().isEmpty()) {
            out.set(glassDrawableMenu.getBounds());
            out.inset(p, p);
            return true;
        }
        final int s = dp(46);
        final float half = s / 2f;
        final View itemMenu = (View) item.getParent();
        final float cx = (itemMenu != null ? itemMenu.getX() : 0) + item.getX() + item.getWidth() / 2f;
        final float cy = getHeight() - extraHeight - (getCurrentActionBarHeight() + s) / 2f + half;
        out.set(cx - half, cy - half, cx + half, cy + half);
        return false;
    }

    @Override
    public View getMenuView() {
        return menu;
    }

    @Override
    public void setMenuOverlay(SimpleActionBarMenuOverlay overlay, ActionBarMenuItem item) {
        openMenuOverlay = overlay;
        openMenuItem = item;
        invalidate();
    }

    @Override
    public SimpleActionBarMenuOverlay getOpenMenuOverlay() {
        return openMenuOverlay;
    }

    @Override
    public Theme.ResourcesProvider getMenuResourcesProvider() {
        return resourcesProvider;
    }

    /** A menu growing out of the pill of the buttons takes over its glass and its buttons. */
    private boolean isMenuPillInOverlay() {
        return openMenuItem != null && openMenuItem.getParent() == menu && getMenuItemGlassRect(openMenuItem, menuItemRect);
    }

    public boolean isMenuOverlayOpened() {
        return openMenuOverlay != null && openMenuOverlay.isOpened();
    }

    public void closeMenuOverlay(boolean animated) {
        if (openMenuOverlay != null) {
            openMenuOverlay.close(animated);
        }
    }

    public INavigationLayout.BackButtonState getBackButtonState() {
        if (backButtonDrawable instanceof INavigationLayout.IBackButtonDrawable) {
            return ((INavigationLayout.IBackButtonDrawable) backButtonDrawable).getBackButtonState();
        }
        return backButtonState;
    }

    public Drawable createAdaptiveSelectorDrawable(int color) {
        if (xyz.nextalone.nagram.ui.UIStyleEngine.isMaterial3Expressive()) {
            return new org.telegram.ui.Components.M3ExpressiveButtonDrawable(
                0,
                Theme.multAlpha(color, 0.40f),
                dp(20),
                dp(12),
                dp(4)
            );
        } else {
            return Theme.createSelectorDrawable(color);
        }
    }

    private Drawable createExpressiveActionButtonDrawable(int iconColor, int fallbackBackgroundColor) {
        if (!xyz.nextalone.nagram.ui.UIStyleEngine.isMaterial3Expressive()) {
            return Theme.createSelectorDrawable(fallbackBackgroundColor);
        }
        if (iconColor == 0) {
            iconColor = Theme.getColor(Theme.key_actionBarDefaultIcon);
        }
        org.telegram.ui.Components.M3ExpressiveButtonDrawable drawable = new org.telegram.ui.Components.M3ExpressiveButtonDrawable(
            Theme.multAlpha(iconColor, 0.14f),
            Theme.multAlpha(iconColor, 0.32f),
            dp(20),
            dp(12),
            dp(4)
        );
        drawable.setStroke(Theme.multAlpha(iconColor, 0.22f), dp(1));
        return drawable;
    }

    private void updateBackButtonBackground() {
        if (backButtonImageView == null) {
            return;
        }
        boolean actionMode = actionModeVisible || isActionModeShowed();
        int iconColor = actionMode ? itemsActionModeColor : itemsColor;
        int backgroundColor = actionMode ? itemsActionModeBackgroundColor : itemsBackgroundColor;
        if (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() && glassMode) {
            backButtonImageView.setBackgroundDrawable(Theme.createSimpleSelectorRoundRectDrawable(dp(23), 0, Theme.getColor(Theme.key_listSelector, resourcesProvider)));
        } else {
            backButtonImageView.setBackgroundDrawable(createExpressiveActionButtonDrawable(iconColor, backgroundColor));
        }
        ScaleStateListAnimator.apply(backButtonImageView);
    }

    private void createBackButtonImage() {
        if (backButtonImageView != null) {
            return;
        }
        backButtonImageView = new UnreadImageView(getContext()) {
            @Override
            public void setPressed(boolean pressed) {
                super.setPressed(pressed);
                glassBackMorphHelper.setPressed(pressed);
            }
        };
        backButtonImageView.setScaleType(ImageView.ScaleType.CENTER);
        updateBackButtonBackground();
        if (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() && glassMode) {
            backButtonImageView.setPadding(0, 0, 0, 0);
            backButtonImageView.setTranslationX(0);
        } else {
            backButtonImageView.setPadding(dp(1), 0, 0, 0);
        }
        int btnWidth = (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() && glassMode) ? 58 : 54;
        addView(backButtonImageView, LayoutHelper.createFrame(btnWidth, 54, Gravity.LEFT | Gravity.TOP));

        backButtonImageView.setOnClickListener(v -> {
            if (!actionModeVisible && isSearchFieldVisible) {
                closeSearchField();
                return;
            }
            if (actionBarMenuOnItemClick != null) {
                actionBarMenuOnItemClick.onItemClick(-1);
            }
        });
        backButtonImageView.setContentDescription(LocaleController.getString(R.string.AccDescrGoBack));
    }

    public Drawable getBackButtonDrawable() {
        return backButtonDrawable;
    }

    public void setBackButtonDrawable(Drawable drawable) {
        if (backButtonImageView == null) {
            createBackButtonImage();
        }
        backButtonImageView.setVisibility(drawable == null ? GONE : VISIBLE);
        backButtonImageView.setImageDrawable(backButtonDrawable = drawable);
        if (drawable instanceof BackDrawable) {
            BackDrawable backDrawable = (BackDrawable) drawable;
            backDrawable.setRotation(isActionModeShowed() ? 1 : 0, false);
            backDrawable.setRotatedColor(itemsActionModeColor);
            backDrawable.setColor(itemsColor);
        } else if (drawable instanceof MenuDrawable) {
            MenuDrawable menuDrawable = (MenuDrawable) drawable;
            menuDrawable.setBackColor(actionBarColor);
            menuDrawable.setIconColor(itemsColor);
        } else if (drawable != null) {
            backButtonImageView.setColorFilter(new PorterDuffColorFilter(itemsColor, PorterDuff.Mode.SRC_IN));
        }
        if (mAlwaysApplyColorFilterToBackButton || (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() && glassMode)) {
            backButtonImageView.setColorFilter(new PorterDuffColorFilter(itemsColor, PorterDuff.Mode.SRC_IN));
        }

        checkBackButtonLayerType();
    }

    private void checkBackButtonLayerType() {
        if (backButtonImageView == null) {
            return;
        }

        // BackDrawable is expensive for render thread because it uses PathStencilCoverOp

        final Drawable drawable = backButtonImageView.getDrawable();
        final int layerToSet = (drawable instanceof BackDrawable || drawable instanceof MenuDrawable) ?
                View.LAYER_TYPE_HARDWARE :
                View.LAYER_TYPE_NONE;

        if (backButtonImageView.getLayerType() != layerToSet) {
            backButtonImageView.setLayerType(layerToSet, null);
            backButtonImageView.invalidate();
        }
    }

    public void setBackButtonContentDescription(CharSequence description) {
        if (backButtonImageView != null) {
            backButtonImageView.setContentDescription(description);
        }
    }

    public void setSupportsHolidayImage(boolean value) {
        supportsHolidayImage = value;
        if (supportsHolidayImage) {
            fontMetricsInt = new Paint.FontMetricsInt();
            rect = new Rect();
        }
        invalidate();
    }

    public BackupImageView getSearchAvatarImageView() {
        return avatarSearchImageView;
    }

    public void setSearchAvatarImageView(BackupImageView backupImageView) {
        if (avatarSearchImageView == backupImageView) {
            return;
        }
        if (avatarSearchImageView != null) {
            removeView(avatarSearchImageView);
        }
        avatarSearchImageView = backupImageView;
        if (avatarSearchImageView != null) {
            addView(avatarSearchImageView);
        }
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        if (supportsHolidayImage && !titleOverlayShown && !LocaleController.isRTL && ev.getAction() == MotionEvent.ACTION_DOWN) {
            Drawable drawable = Theme.getCurrentHolidayDrawable();
            if (drawable != null && drawable.getBounds().contains((int) ev.getX(), (int) ev.getY())) {
                manualStart = true;
                if (snowflakesEffect == null) {
                    fireworksEffect = null;
                    snowflakesEffect = new SnowflakesEffect(0);
                    titleTextView[0].invalidate();
                    invalidate();
                } else {
                    snowflakesEffect = null;
                    fireworksEffect = new FireworksEffect();
                    titleTextView[0].invalidate();
                    invalidate();
                }
            }
        }
        return interceptTouchEventListener != null && interceptTouchEventListener.onTouch(this, ev) || super.onInterceptTouchEvent(ev);
    }

    protected boolean shouldClipChild(View child) {
        return clipContent && (child == titleTextView[0] || child == titleTextView[1] || child == subtitleTextView || child == menu || child == backButtonImageView || child == additionalSubtitleTextView || child == titlesContainer);
    }

    @Override
    protected boolean drawChild(Canvas canvas, View child, long drawingTime) {
        if (parentFragment != null && parentFragment.getParentLayout() != null && parentFragment.getParentLayout().isActionBarInCrossfade()) {
            return false;
        }
        if (drawBackButton && child == backButtonImageView) {
            return true;
        }
        if (child == menu && openMenuItem != null && isMenuPillInOverlay()) {
            return true;
        }

        if (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() && child == chatAvatarContainer && glassDrawable != null) {
            android.graphics.Rect bounds = glassDrawable.getBounds();
            if (bounds != null && bounds.width() > 0) {
                canvas.save();
                canvas.clipRect(bounds.left, 0, bounds.right, getHeight());
                boolean res = super.drawChild(canvas, child, drawingTime);
                canvas.restore();
                return res;
            }
        }

        boolean clip = shouldClipChild(child);
        if (clip) {
            canvas.save();
            canvas.clipRect(0, -getTranslationY() + (occupyStatusBar ? AndroidUtilities.statusBarHeight : 0), getMeasuredWidth(), getMeasuredHeight());
        }
        boolean result = super.drawChild(canvas, child, drawingTime);
        if ((supportsHolidayImage || xyz.nextalone.nagram.NaConfig.INSTANCE.getForceSnowfall().Bool()) && !titleOverlayShown && !LocaleController.isRTL && (child == titleTextView[0] || child == titleTextView[1] || child == titlesContainer && useContainerForTitles)) {
            Drawable drawable = Theme.getCurrentHolidayDrawable();
            if (drawable != null) {
                SimpleTextView titleView = child == titlesContainer ? titleTextView[0] : (SimpleTextView) child;
                if (titleView != null && titleView.getVisibility() == View.VISIBLE && titleView.getText() instanceof String) {
                    TextPaint textPaint = titleView.getTextPaint();
                    textPaint.getFontMetricsInt(fontMetricsInt);
                    textPaint.getTextBounds((String) titleView.getText(), 0, 1, rect);
                    int x = titleView.getTextStartX() + Theme.getCurrentHolidayDrawableXOffset() + (rect.width() - (drawable.getIntrinsicWidth() + Theme.getCurrentHolidayDrawableXOffset())) / 2;
                    int y = titleView.getTextStartY() + Theme.getCurrentHolidayDrawableYOffset() + (int) Math.ceil((titleView.getTextHeight() - rect.height()) / 2.0f) + (int) (dp(8) * (1f - titlesContainer.getScaleY()));
                    drawable.setBounds(x, y - drawable.getIntrinsicHeight(), x + drawable.getIntrinsicWidth(), y);
                    drawable.setAlpha((int) (255 * titlesContainer.getAlpha() * titleView.getAlpha()));
                    drawable.draw(canvas);
                    if (overlayTitleAnimationInProgress) {
                        child.invalidate();
                        invalidate();
                    }
                }
            }
            if (NekoConfig.actionBarDecoration.Int() == 3) {
                if (snowflakesEffect != null) {
                    snowflakesEffect = null;
                }
                if (fireworksEffect != null) {
                    fireworksEffect = null;
                }
            } else if (NekoConfig.actionBarDecoration.Int() == 2) {
                if (fireworksEffect == null) {
                    fireworksEffect = new FireworksEffect();
                }
            } else if (NekoConfig.actionBarDecoration.Int() == 1 || Theme.canStartHolidayAnimation() || xyz.nextalone.nagram.NaConfig.INSTANCE.getForceSnowfall().Bool()) {
                if (snowflakesEffect == null) {
                    snowflakesEffect = new SnowflakesEffect(0);
                }
            } else if (!manualStart) {
                if (snowflakesEffect != null) {
                    snowflakesEffect = null;
                }
                if (fireworksEffect != null) {
                    fireworksEffect = null;
                }
            }
            if (snowflakesEffect != null) {
                snowflakesEffect.onDraw(this, canvas);
            } else if (fireworksEffect != null) {
                fireworksEffect.onDraw(this, canvas);
            }
        }
        if (clip) {
            canvas.restore();
        }
        return result;
    }

    @Override
    public void setTranslationY(float translationY) {
        super.setTranslationY(translationY);
        if (clipContent) {
            invalidate();
        }
    }

    public void setBackButtonImage(int resource) {
        if (backButtonImageView == null) {
            createBackButtonImage();
        }
        backButtonImageView.setVisibility(resource == 0 ? GONE : VISIBLE);
        backButtonImageView.setImageResource(resource);
        backButtonImageView.setColorFilter(new PorterDuffColorFilter(itemsColor, PorterDuff.Mode.SRC_IN));
        if (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() && glassMode) {
            backButtonImageView.setPadding(0, 0, 0, 0);
            backButtonImageView.setTranslationX(0);
            updateBackButtonBackground();
        }
        checkBackButtonLayerType();
    }

    private boolean mAlwaysApplyColorFilterToBackButton;

    public void alwaysApplyColorFilterToBackButton() {
        mAlwaysApplyColorFilterToBackButton = true;
    }

    private void createSubtitleTextView() {
        if (subtitleTextView != null) {
            return;
        }
        subtitleTextView = new SimpleTextView(getContext());
        subtitleTextView.setGravity(isCentered() ? Gravity.CENTER : Gravity.LEFT);
        subtitleTextView.setVisibility(GONE);
        if (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() && glassMode) {
            subtitleTextView.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText2));
        } else {
            ThemeBind.textColor(subtitleTextView, Theme.key_actionBarDefaultSubtitle, resourcesProvider);
        }
        addView(subtitleTextView, 0, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT | Gravity.TOP));
    }

    public void createAdditionalSubtitleTextView() {
        if (additionalSubtitleTextView != null) {
            return;
        }
        additionalSubtitleTextView = new SimpleTextView(getContext());
        additionalSubtitleTextView.setGravity(isCentered() ? Gravity.CENTER : Gravity.LEFT);
        additionalSubtitleTextView.setVisibility(GONE);
        if (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() && glassMode) {
            additionalSubtitleTextView.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText2));
        } else {
            ThemeBind.textColor(additionalSubtitleTextView, Theme.key_actionBarDefaultSubtitle, resourcesProvider);
        }
        addView(additionalSubtitleTextView, 0, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT | Gravity.TOP));
    }

    public SimpleTextView getAdditionalSubtitleTextView() {
        return additionalSubtitleTextView;
    }

    public void setAddToContainer(boolean value) {
        addToContainer = value;
    }

    public boolean shouldAddToContainer() {
        return addToContainer;
    }

    public void setClipContent(boolean value) {
        clipContent = value;
    }

    public void setSubtitle(CharSequence value) {
        if (value != null && subtitleTextView == null) {
            createSubtitleTextView();
        }
        if (subtitleTextView != null) {
            boolean isEmpty = TextUtils.isEmpty(value);
            subtitleTextView.setVisibility(!isEmpty && !isSearchFieldVisible ? VISIBLE : GONE);
            subtitleTextView.setAlpha(1f);
            if (!isEmpty) {
                subtitleTextView.setText(value);
            }
            subtitle = value;
        }
    }

    private void createTitleTextView(int i) {
        if (titleTextView[i] != null) {
            return;
        }
        titleTextView[i] = new SimpleTextView(getContext());
        titleTextView[i].setGravity(isCenterTitle || centerTitleAndGlass ? Gravity.CENTER : Gravity.LEFT | Gravity.CENTER_VERTICAL);
        if (titleColorToSet != 0) {
            titleTextView[i].setTextColor(titleColorToSet);
        } else if (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() && glassMode) {
            titleTextView[i].setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
        } else {
            ThemeBind.textColor(titleTextView[i], Theme.key_actionBarDefaultTitle, resourcesProvider);
        }
        titleTextView[i].setEmojiColor(titleTextView[i].getTextColor());
        titleTextView[i].setTypeface(AndroidUtilities.bold());
        titleTextView[i].setDrawablePadding(dp(4));
        titleTextView[i].setPadding(0, dp(8), 0, dp(8));
        titleTextView[i].setRightDrawableTopPadding(-dp(1));
        if (useContainerForTitles) {
            titlesContainer.addView(titleTextView[i], 0, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT | Gravity.TOP));
        } else {
            addView(titleTextView[i], 0, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT | Gravity.TOP));
        }
        if (NaConfig.INSTANCE.getCustomTitleUserName().Bool() && titleScrollNonFitText) {
            titleTextView[i].setScrollNonFitText(true);
        }
    }

    private boolean isCenterTitle;

    public void centerTitle() {
        isCenterTitle = true;
        if (titleTextView != null) {
            for (int a = 0; a < titleTextView.length; a++) {
                if (titleTextView[a] != null) {
                    titleTextView[a].setGravity(Gravity.CENTER);
                }
            }
        }
    }

    public boolean isCenterTitle() {
        return isCenterTitle;
    }

    public void setSectionsBackground() {
        this.drawSectionsBackground = true;
    }

    public void setCenterTitleAndGlass(boolean value) {
        if (centerTitleAndGlass == value) {
            return;
        }
        centerTitleAndGlass = value;
        for (SimpleTextView title : titleTextView) {
            if (title != null) {
                title.setGravity(isCenterTitle || value ? Gravity.CENTER : Gravity.LEFT | Gravity.CENTER_VERTICAL);
            }
        }
        if (subtitleTextView != null) {
            subtitleTextView.setGravity(isCenterTitle || value ? Gravity.CENTER : Gravity.LEFT | Gravity.CENTER_VERTICAL);
        }
        requestLayout();
        invalidate();
    }

    public void setTitleRightMargin(int value) {
        titleRightMargin = value;
    }

    public void setTitle(CharSequence value) {
        setTitle(value, null);
    }

    public void setTitle(CharSequence value, Drawable rightDrawable) {
        if (value != null && titleTextView[0] == null) {
            createTitleTextView(0);
        }
        if (titleTextView[0] != null) {
            titleTextView[0].setVisibility(value != null && !isSearchFieldVisible ? VISIBLE : INVISIBLE);
            titleTextView[0].setText(lastTitle = value);
            if (m3LargeFlexible) {
                titleTextView[0].setTextSize(32);
                titleTextView[0].setTypeface(AndroidUtilities.bold());
                titleTextView[0].setAlpha(1.0f);
                updateM3TitleTransform();
            } else if (adaptiveBackground && adaptiveBackgroundHideTitle) {
                titleTextView[0].setAlpha(1.0f - onTopAnimated);
            }
            if (UserConfig.getInstance(UserConfig.selectedAccount).isPremiumOrLocal() || (NekoConfig.isGhostModeActive() && NekoConfig.showGhostModeStatus.Bool())) {
                if (attached && lastRightDrawable instanceof AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable) {
                    ((AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable) lastRightDrawable).setParentView(null);
                }
                titleTextView[0].setRightDrawable(lastRightDrawable = rightDrawable);
                if (attached && lastRightDrawable instanceof AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable) {
                    ((AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable) lastRightDrawable).setParentView(titleTextView[0]);
                }
                titleTextView[0].setRightDrawableOnClick(rightDrawableOnClickListener);
            }
        }
        fromBottom = false;
    }

    public void setRightDrawableOnClick(OnClickListener onClickListener) {
        rightDrawableOnClickListener = onClickListener;
        if (titleTextView[0] != null) {
            titleTextView[0].setRightDrawableOnClick(rightDrawableOnClickListener);
        }
        if (titleTextView[1] != null) {
            titleTextView[1].setRightDrawableOnClick(rightDrawableOnClickListener);
        }
    }

    public void setTitleColor(int color) {
        if (titleTextView[0] == null) {
            createTitleTextView(0);
        }
        titleColorToSet = color;
        // the caller owns the title color now: drop the default key binding so a theme switch does not overwrite it
        ThemeBind.clear(titleTextView[0]);
        titleTextView[0].setTextColor(color);
        titleTextView[0].setEmojiColor(color);
        if (titleTextView[1] != null) {
            ThemeBind.clear(titleTextView[1]);
            titleTextView[1].setTextColor(color);
            titleTextView[1].setEmojiColor(color);
        }
    }

    int getTitleColorToSet() {
        return titleColorToSet;
    }

    int getSubtitleColorInternal() {
        return subtitleTextView != null ? subtitleTextView.getTextColor() : 0;
    }

    public void setSubtitleColor(int color) {
        if (subtitleTextView == null) {
            createSubtitleTextView();
        }
        ThemeBind.clear(subtitleTextView);
        subtitleTextView.setTextColor(color);
    }

    public void setTitleScrollNonFitText(boolean b) {
        if (titleTextView[0] != null) {
            titleTextView[0].setScrollNonFitText(b);
        }
        if (NaConfig.INSTANCE.getCustomTitleUserName().Bool()) {
            titleScrollNonFitText = b;
        }
    }

    public void setPopupItemsColor(int color, boolean icon, boolean forActionMode) {
        if (forActionMode && actionMode != null) {
            actionMode.setPopupItemsColor(color, icon);
        } else if (!forActionMode && menu != null) {
            menu.setPopupItemsColor(color, icon);
        }
    }

    public void setPopupItemsSelectorColor(int color, boolean forActionMode) {
        if (forActionMode && actionMode != null) {
            actionMode.setPopupItemsSelectorColor(color);
        } else if (!forActionMode && menu != null) {
            menu.setPopupItemsSelectorColor(color);
        }
    }

    public void setPopupBackgroundColor(int color, boolean forActionMode) {
        if (forActionMode && actionMode != null) {
            actionMode.redrawPopup(color);
        } else if (!forActionMode && menu != null) {
            menu.redrawPopup(color);
        }
    }

    public SimpleTextView getSubtitleTextView() {
        return subtitleTextView;
    }

    public SimpleTextView getTitleTextView() {
        return titleTextView[0];
    }

    public Paint.FontMetricsInt getTitleFontMetricsInt() {
        if (titleTextView[0] == null) {
            TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            paint.setTextSize(dp(!AndroidUtilities.isTablet() && getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE ? 18 : 20));
            return paint.getFontMetricsInt();
        }
        return titleTextView[0].getPaint().getFontMetricsInt();
    }

    public SimpleTextView getTitleTextView2() {
        return titleTextView[1];
    }

    public String getTitle() {
        if (titleTextView[0] == null) {
            return null;
        }
        return titleTextView[0].getText().toString();
    }

    public String getSubtitle() {
        if (subtitleTextView == null || subtitle == null) {
            return null;
        }
        return subtitle.toString();
    }

    public ActionBarMenu createMenu() {
        if (menu != null) {
            return menu;
        }
        menu = new ActionBarMenu(getContext(), this);
        if (glassMode) {
            menu.setTranslationX(xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() ? 0 : -dp(10));
            menu.setGlassMode(true);
            menu.updateItemsColor();
            menu.updateItemsBackgroundColor();
        }
        addView(menu, 0, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.MATCH_PARENT, Gravity.RIGHT));
        return menu;
    }

    public void setActionBarMenuOnItemClick(ActionBarMenuOnItemClick listener) {
        actionBarMenuOnItemClick = listener;
    }

    public ActionBarMenuOnItemClick getActionBarMenuOnItemClick() {
        return actionBarMenuOnItemClick;
    }

    public ImageView getBackButton() {
        return backButtonImageView;
    }

    public Rect getCenterPillBounds() {
        return glassDrawable != null ? glassDrawable.getBounds() : null;
    }

    public ActionBarMenu createActionMode() {
        return createActionMode(true, null);
    }

    public boolean actionModeIsExist(String tag) {
        if (actionMode != null && ((actionModeTag == null && tag == null) || (actionModeTag != null && actionModeTag.equals(tag)))) {
            return true;
        }
        return false;
    }

    private Runnable doOnActionModeFactorChanged;

    public void setOnActionModeFactorChangeListener(Runnable listener) {
        doOnActionModeFactorChanged = listener;
    }

    public float getActionModeFactor() {
        return actionMode != null && actionMode.getVisibility() == VISIBLE ? actionMode.getAlpha() : 0;
    }

    public ActionBarMenu createActionMode(boolean needTop, String tag) {
        if (actionModeIsExist(tag)) {
            return actionMode;
        }
        if (actionMode != null) {
            removeView(actionMode);
            actionMode = null;
        }
        actionModeTag = tag;
        actionMode = new ActionBarMenu(getContext(), this) {
            @Override
            public void setBackgroundColor(int color) {
                actionModeColor = color;
                if (!blurredBackground && !glassMode && !xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass()) {
                    super.setBackgroundColor(actionModeColor);
                } else if (glassMode || xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass()) {
                    super.setBackground(null);
                }
            }

            @Override
            protected void dispatchDraw(Canvas canvas) {
                if (!xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() && !glassMode && blurredBackground && drawBlur && actionModeColor != 0) {
                    rectTmp.set(0, 0, getMeasuredWidth(), getMeasuredHeight());
                    blurScrimPaint.setColor(actionModeColor);
                    contentView.drawBlurRect(canvas, 0, rectTmp, blurScrimPaint, true);
                }
                super.dispatchDraw(canvas);
            }

            @Override
            public void setAlpha(float alpha) {
                super.setAlpha(alpha);
                ActionBar.this.invalidate();
                if (doOnActionModeFactorChanged != null) {
                    doOnActionModeFactorChanged.run();
                }
            }

            @Override
            protected void onAttachedToWindow() {
                super.onAttachedToWindow();
                if (contentView != null) {
                    contentView.blurBehindViews.add(this);
                }
            }

            @Override
            protected void onDetachedFromWindow() {
                super.onDetachedFromWindow();
                if (contentView != null) {
                    contentView.blurBehindViews.remove(this);
                }
            }
        };
        actionMode.setTranslationX(glassMode && !xyz.nextalone.nagram.ui.UIStyleEngine.isMaterial3Expressive() && !xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() ? -dp(10) : 0);
        actionMode.setGlassMode(glassMode);
        actionMode.isActionMode = true;
        actionMode.setClickable(true);
        if (!glassMode && !xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass()) {
            ThemeBind.backgroundColor(actionMode, Theme.key_actionBarActionModeDefault, resourcesProvider);
        } else {
            actionMode.setBackgroundColor(Color.TRANSPARENT);
        }
        addView(actionMode, indexOfChild(backButtonImageView));
        final int rightPad = (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() && glassMode) ? dp(12) : 0;
        actionMode.setPadding(0, occupyStatusBar ? AndroidUtilities.statusBarHeight : 0, rightPad, 0);
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) actionMode.getLayoutParams();
        layoutParams.height = LayoutHelper.MATCH_PARENT;
        layoutParams.width = LayoutHelper.MATCH_PARENT;
        layoutParams.bottomMargin = extraHeight;
        layoutParams.gravity = Gravity.RIGHT;
        actionMode.setLayoutParams(layoutParams);
        actionMode.setVisibility(INVISIBLE);
        actionMode.setAlpha(0.0f);

//        if (occupyStatusBar && needTop && actionModeTop == null && !blurredBackground) {
//            actionModeTop = new View(getContext());
//            actionModeTop.setBackgroundColor(getThemedColor(Theme.key_actionBarActionModeDefaultTop));
//            addView(actionModeTop);
//            layoutParams = (FrameLayout.LayoutParams) actionModeTop.getLayoutParams();
//            layoutParams.height = AndroidUtilities.statusBarHeight;
//            layoutParams.width = LayoutHelper.MATCH_PARENT;
//            layoutParams.gravity = Gravity.TOP | Gravity.LEFT;
//            actionModeTop.setLayoutParams(layoutParams);
//            actionModeTop.setVisibility(INVISIBLE);
//        }

        return actionMode;
    }

    public void onDrawCrossfadeContent(Canvas canvas, boolean front, boolean hideBackDrawable, float progress) {
        for (int i = 0; i < getChildCount(); i++) {
            View ch = getChildAt(i);
            if ((!hideBackDrawable || ch != backButtonImageView) && ch.getVisibility() == View.VISIBLE && ch instanceof ActionBarMenu) {
                canvas.save();
                canvas.translate(ch.getX(), ch.getY());
                ch.draw(canvas);
                canvas.restore();
            }
        }

        canvas.save();
        canvas.translate(front ? getWidth() * progress * 0.5f : -getWidth() * 0.4f * (1f - progress), 0);
        for (int i = 0; i < getChildCount(); i++) {
            View ch = getChildAt(i);
            if ((!hideBackDrawable || ch != backButtonImageView) && ch.getVisibility() == View.VISIBLE && ch.getAlpha() != 0 && !(ch instanceof ActionBarMenu)) {
                canvas.save();
                canvas.translate(ch.getX(), ch.getY());
                ch.draw(canvas);
                canvas.restore();
            }
        }
        canvas.restore();
    }

    public void showActionMode() {
        showActionMode(true, null, null, null, null, null, 0);
    }

    public void showActionMode(boolean animated) {
        showActionMode(animated, null, null, null, null, null, 0);
    }

    public void showActionMode(boolean animated, View extraView, View showingView, View[] hidingViews, boolean[] hideView, View translationView, int translation) {
        if (actionMode == null || actionModeVisible) {
            return;
        }
        actionModeVisible = true;
        checkMenuItemsWidth();
        if (animated) {
            ArrayList<Animator> animators = new ArrayList<>();
            animators.add(ObjectAnimator.ofFloat(actionMode, View.ALPHA, 0.0f, 1.0f));
            if (hidingViews != null) {
                for (int a = 0; a < hidingViews.length; a++) {
                    if (hidingViews[a] != null) {
                        animators.add(ObjectAnimator.ofFloat(hidingViews[a], View.ALPHA, 1.0f, 0.0f));
                    }
                }
            }
            if (showingView != null) {
                animators.add(ObjectAnimator.ofFloat(showingView, View.ALPHA, 0.0f, 1.0f));
            }
            if (translationView != null) {
                animators.add(ObjectAnimator.ofFloat(translationView, View.TRANSLATION_Y, translation));
                actionModeTranslationView = translationView;
            }
            actionModeExtraView = extraView;
            actionModeShowingView = showingView;
            actionModeHidingViews = hidingViews;
            if (actionModeExtraView != null) {
                animators.add(ObjectAnimator.ofFloat(actionModeExtraView, View.TRANSLATION_Y, 0));
            }
            if (actionModeColor == 0) {
                if (!isSearchFieldVisible) {
                    if (titleTextView[0] != null) {
                        animators.add(ObjectAnimator.ofFloat(titleTextView[0], View.ALPHA, 0));
                    }
                    if (subtitleTextView != null && !TextUtils.isEmpty(subtitle)) {
                        animators.add(ObjectAnimator.ofFloat(subtitleTextView, View.ALPHA, 0));
                    }
                }
                if (menu != null) {
                    animators.add(ObjectAnimator.ofFloat(menu, View.ALPHA, 0));
                }
            }
            final int color = actionModeColor == 0 ? actionBarColor : actionModeColor;
            if (color == 0 || glassMode) {
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needCheckSystemBarColors);
            } else if (ColorUtils.calculateLuminance(color) < 0.7f) {
                AndroidUtilities.setLightStatusBar((Activity) getContext(), false);
            } else {
                AndroidUtilities.setLightStatusBar((Activity) getContext(), true);
            }
            if (actionModeAnimation != null) {
                actionModeAnimation.cancel();
            }
            actionModeAnimation = new AnimatorSet();
            if (xyz.nextalone.nagram.ui.UIStyleEngine.isFluid()) {
                actionMode.setScaleY(1.0f);
                actionMode.setTranslationY(-AndroidUtilities.dp(8));
                animators.add(ObjectAnimator.ofFloat(actionMode, View.TRANSLATION_Y, -AndroidUtilities.dp(8), 0.0f));
            }
            actionModeAnimation.playTogether(animators);
            if (backgroundUpdateListener != null) {
                ValueAnimator alphaUpdate = ValueAnimator.ofFloat(0, 1);
                alphaUpdate.addUpdateListener(anm -> {
                    if (backgroundUpdateListener != null) {
                        backgroundUpdateListener.run();
                    }
                });
                actionModeAnimation.playTogether(alphaUpdate);
            }
            actionModeAnimation.setDuration(200);
            actionModeAnimation.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationStart(Animator animation) {
                    actionMode.setVisibility(VISIBLE);
                }

                @Override
                public void onAnimationEnd(Animator animation) {
                    if (actionModeAnimation != null && actionModeAnimation.equals(animation)) {
                        actionModeAnimation = null;
                        actionMode.setScaleY(1.0f);
                        actionMode.setTranslationY(0.0f);
                        if (titleTextView[0] != null) {
                            titleTextView[0].setVisibility(INVISIBLE);
                        }
                        if (subtitleTextView != null && !TextUtils.isEmpty(subtitle)) {
                            subtitleTextView.setVisibility(INVISIBLE);
                        }
                        if (menu != null) {
                            menu.setVisibility(INVISIBLE);
                        }
                        if (actionModeHidingViews != null) {
                            for (int a = 0; a < actionModeHidingViews.length; a++) {
                                if (actionModeHidingViews[a] != null) {
                                    if (hideView == null || a >= hideView.length || hideView[a]) {
                                        actionModeHidingViews[a].setVisibility(INVISIBLE);
                                    }
                                }
                            }
                        }
                    }
                }

                @Override
                public void onAnimationCancel(Animator animation) {
                    if (actionModeAnimation != null && actionModeAnimation.equals(animation)) {
                        actionModeAnimation = null;
                    }
                }
            });
            if (xyz.nextalone.nagram.ui.UIStyleEngine.isFluid()) {
                xyz.nextalone.nagram.ui.fluid.FluidAnimator.start(getContext(), actionModeAnimation);
            } else {
                actionModeAnimation.start();
            }
            if (backButtonImageView != null) {
                Drawable drawable = backButtonImageView.getDrawable();
                if (drawable instanceof BackDrawable) {
                    ((BackDrawable) drawable).setRotation(1, true);
                }
                updateBackButtonBackground();
            }
        } else {
            actionMode.setAlpha(1.0f);
            if (hidingViews != null) {
                for (int a = 0; a < hidingViews.length; a++) {
                    if (hidingViews[a] != null) {
                        hidingViews[a].setAlpha(0.0f);
                    }
                }
            }
            if (showingView != null) {
                showingView.setAlpha(1.0f);
            }
            if (translationView != null) {
                translationView.setTranslationY(translation);
                actionModeTranslationView = translationView;
            }
            actionModeExtraView = extraView;
            if (actionModeExtraView != null) {
                actionModeExtraView.setTranslationY(0);
            }
            actionModeShowingView = showingView;
            actionModeHidingViews = hidingViews;
            final int color = actionModeColor == 0 ? actionBarColor : actionModeColor;
            if (color == 0 || glassMode) {
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needCheckSystemBarColors);
            } else if (ColorUtils.calculateLuminance(color) < 0.7f) {
                AndroidUtilities.setLightStatusBar((Activity) getContext(), false);
            } else {
                AndroidUtilities.setLightStatusBar((Activity) getContext(), true);
            }
            actionMode.setVisibility(VISIBLE);
            if (titleTextView[0] != null) {
                titleTextView[0].setVisibility(INVISIBLE);
            }
            if (subtitleTextView != null && !TextUtils.isEmpty(subtitle)) {
                subtitleTextView.setVisibility(INVISIBLE);
            }
            if (menu != null) {
                menu.setVisibility(INVISIBLE);
            }
            if (actionModeHidingViews != null) {
                for (int a = 0; a < actionModeHidingViews.length; a++) {
                    if (actionModeHidingViews[a] != null) {
                        if (hideView == null || a >= hideView.length || hideView[a]) {
                            actionModeHidingViews[a].setVisibility(INVISIBLE);
                        }
                    }
                }
            }
            if (backButtonImageView != null) {
                Drawable drawable = backButtonImageView.getDrawable();
                if (drawable instanceof BackDrawable) {
                    ((BackDrawable) drawable).setRotation(1, false);
                }
                updateBackButtonBackground();
            }
        }
    }

    public void hideActionMode() {
        if (actionMode == null || !actionModeVisible) {
            return;
        }
        actionMode.hideAllPopupMenus();
        actionModeVisible = false;
        checkMenuItemsWidth();
        ArrayList<Animator> animators = new ArrayList<>();
        animators.add(ObjectAnimator.ofFloat(actionMode, View.ALPHA, 0.0f));
        if (actionModeHidingViews != null) {
            for (int a = 0; a < actionModeHidingViews.length; a++) {
                if (actionModeHidingViews[a] != null) {
                    actionModeHidingViews[a].setVisibility(VISIBLE);
                    animators.add(ObjectAnimator.ofFloat(actionModeHidingViews[a], View.ALPHA, 1.0f));
                }
            }
        }
        if (actionModeTranslationView != null) {
            animators.add(ObjectAnimator.ofFloat(actionModeTranslationView, View.TRANSLATION_Y, 0.0f));
            actionModeTranslationView = null;
        }
        if (actionModeShowingView != null) {
            animators.add(ObjectAnimator.ofFloat(actionModeShowingView, View.ALPHA, 0.0f));
        }
        if (actionModeExtraView != null) {
            animators.add(ObjectAnimator.ofFloat(actionModeExtraView, View.TRANSLATION_Y, actionModeExtraView.getMeasuredHeight()));
        }
        if (!isSearchFieldVisible) {
            if (titleTextView[0] != null) {
                animators.add(ObjectAnimator.ofFloat(titleTextView[0], View.ALPHA, 1));
            }
            if (subtitleTextView != null && !TextUtils.isEmpty(subtitle)) {
                animators.add(ObjectAnimator.ofFloat(subtitleTextView, View.ALPHA, 1));
            }
        }
        if (menu != null) {
            animators.add(ObjectAnimator.ofFloat(menu, View.ALPHA, 1));
        }
        if (actionBarColor == 0 || glassMode) {
            NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needCheckSystemBarColors);
        } else if (ColorUtils.calculateLuminance(actionBarColor) < 0.7f) {
            AndroidUtilities.setLightStatusBar((Activity) getContext(), false);
        } else {
            AndroidUtilities.setLightStatusBar((Activity) getContext(), true);
        }
        if (actionModeAnimation != null) {
            actionModeAnimation.cancel();
        }
        actionModeAnimation = new AnimatorSet();
        if (xyz.nextalone.nagram.ui.UIStyleEngine.isFluid()) {
            actionMode.setScaleY(1.0f);
            animators.add(ObjectAnimator.ofFloat(actionMode, View.TRANSLATION_Y, 0.0f, -AndroidUtilities.dp(8)));
        }
        actionModeAnimation.playTogether(animators);
        if (backgroundUpdateListener != null) {
            ValueAnimator alphaUpdate = ValueAnimator.ofFloat(0, 1);
            alphaUpdate.addUpdateListener(anm -> {
                if (backgroundUpdateListener != null) {
                    backgroundUpdateListener.run();
                }
            });
            actionModeAnimation.playTogether(alphaUpdate);
        }
        actionModeAnimation.setDuration(200);
        actionModeAnimation.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (actionModeAnimation != null && actionModeAnimation.equals(animation)) {
                    actionModeAnimation = null;
                    actionMode.setScaleY(1.0f);
                    actionMode.setTranslationY(0.0f);
                    actionMode.setVisibility(INVISIBLE);
                    actionMode.setAlpha(0.0f);
                    if (actionModeExtraView != null) {
                        actionModeExtraView.setVisibility(INVISIBLE);
                    }
                }
            }

            @Override
            public void onAnimationCancel(Animator animation) {
                if (actionModeAnimation != null && actionModeAnimation.equals(animation)) {
                    actionModeAnimation = null;
                }
            }
        });
        if (xyz.nextalone.nagram.ui.UIStyleEngine.isFluid()) {
            xyz.nextalone.nagram.ui.fluid.FluidAnimator.start(getContext(), actionModeAnimation);
        } else {
            actionModeAnimation.start();
        }
        if (!isSearchFieldVisible) {
            if (titleTextView[0] != null) {
                titleTextView[0].setVisibility(VISIBLE);
            }
            if (subtitleTextView != null && !TextUtils.isEmpty(subtitle)) {
                subtitleTextView.setVisibility(VISIBLE);
            }
        }
        if (menu != null) {
            menu.setVisibility(VISIBLE);
        }
        if (backButtonImageView != null) {
            Drawable drawable = backButtonImageView.getDrawable();
            if (drawable instanceof BackDrawable) {
                ((BackDrawable) drawable).setRotation(0, true);
            }
            updateBackButtonBackground();
        }
    }

    public void showActionModeTop() {
        if (occupyStatusBar && actionModeTop == null) {
            actionModeTop = new View(getContext());
            ThemeBind.backgroundColor(actionModeTop, Theme.key_actionBarActionModeDefaultTop, resourcesProvider);
            addView(actionModeTop);
            FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) actionModeTop.getLayoutParams();
            layoutParams.height = AndroidUtilities.statusBarHeight;
            layoutParams.width = LayoutHelper.MATCH_PARENT;
            layoutParams.gravity = Gravity.TOP | Gravity.LEFT;
            actionModeTop.setLayoutParams(layoutParams);
        }
    }

    public void setActionModeTopColor(int color) {
        if (actionModeTop != null) {
            ThemeBind.clear(actionModeTop);
            actionModeTop.setBackgroundColor(color);
        }
    }

    public void setSearchTextColor(int color, boolean placeholder) {
        if (menu != null) {
            menu.setSearchTextColor(color, placeholder);
        }
    }

    public void setSearchCursorColor(int color) {
        if (menu != null) {
            menu.setSearchCursorColor(color);
        }
    }

    public void setActionModeColor(int color) {
        if (actionMode != null) {
            ThemeBind.clear(actionMode);
            actionMode.setBackgroundColor(color);
        }
    }

    public void setActionModeOverrideColor(int color) {
        actionModeColor = color;
    }

    @Override
    public void setBackgroundColor(int color) {
        actionBarColor = color;
        if (!blurredBackground && !glassMode) {
            super.setBackgroundColor(actionBarColor);
        } else if (glassMode) {
            super.setBackground(null);
        }
        if (backButtonImageView != null) {
            Drawable drawable = backButtonImageView.getDrawable();
            if (drawable instanceof MenuDrawable) {
                ((MenuDrawable) drawable).setBackColor(color);
            }
        }
    }

    @Override
    public void setBackground(Drawable background) {
        if (glassMode) {
            super.setBackground(null);
            return;
        }
        super.setBackground(background);
    }

    @Override
    public void setBackgroundDrawable(Drawable background) {
        if (glassMode) {
            super.setBackgroundDrawable(null);
            return;
        }
        super.setBackgroundDrawable(background);
    }

    public int getBackgroundColor() {
        return actionBarColor;
    }

    /** ThemeBind: the color an action mode view keeps (it is not a real background while the bar is blurred) */
    int getActionModeColorFor(View view) {
        return actionMode != null && actionMode == view ? actionModeColor : 0;
    }

    boolean isActionModeView(View view) {
        return actionMode != null && actionMode == view;
    }

    public boolean isActionModeShowed() {
        return actionMode != null && actionModeVisible;
    }

    public boolean isActionModeShowed(String tag) {
        return actionMode != null && actionModeVisible && ((actionModeTag == null && tag == null) || (actionModeTag != null && actionModeTag.equals(tag)));
    }

    Runnable backgroundUpdateListener;
    AnimatorSet searchVisibleAnimator;

    public void listenToBackgroundUpdate(Runnable invalidate) {
        backgroundUpdateListener = invalidate;
    }

    protected boolean onSearchChangedIgnoreTitles() {
        return false;
    }

    public void onSearchFieldVisibilityChanged(boolean visible) {
        isSearchFieldVisible = visible;
        checkMenuItemsWidth();
        if (searchVisibleAnimator != null) {
            searchVisibleAnimator.cancel();
        }
        searchVisibleAnimator = new AnimatorSet();
        final ArrayList<View> viewsToHide = new ArrayList<>();

        final boolean ignoreTitles = onSearchChangedIgnoreTitles();
        if (!ignoreTitles) {
            if (titleTextView[0] != null) {
                viewsToHide.add(titleTextView[0]);
            }

            if (subtitleTextView != null && !TextUtils.isEmpty(subtitle)) {
                viewsToHide.add(subtitleTextView);
                subtitleTextView.setVisibility(visible ? INVISIBLE : VISIBLE);
            }
        }

        ValueAnimator alphaUpdate = ValueAnimator.ofFloat(searchFieldVisibleAlpha, visible ? 1f : 0f);
        alphaUpdate.addUpdateListener(anm -> {
            searchFieldVisibleAlpha = (float) anm.getAnimatedValue();

            if (glassDrawable != null) {
                if (glassModeIsForum) {
                    final float r1 = dp(23);
                    final float r2 = lerp(dp(18.33f), dp(23), searchFieldVisibleAlpha);
                    glassDrawable.setRadius(r2, r1, r1, r2);
                    invalidate();
                } else if (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass()) {
                    invalidate();
                }
            }

            if (glassMode && menu != null) {
                if (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass()) {
                    menu.setTranslationX(lerp(-dp(10), 0, searchFieldVisibleAlpha));
                } else {
                    menu.setTranslationX(-lerp((float) dp(10), dp(5), searchFieldVisibleAlpha));
                }
            }
            if (backgroundUpdateListener != null) {
                backgroundUpdateListener.run();
            }
        });
        searchVisibleAnimator.playTogether(alphaUpdate);

        for (int i = 0; i < viewsToHide.size(); i++) {
            View view = viewsToHide.get(i);
            if (!visible) {
                view.setVisibility(View.VISIBLE);
                view.setAlpha(0);
                view.setScaleX(0.95f);
                view.setScaleY(0.95f);
            }
            searchVisibleAnimator.playTogether(ObjectAnimator.ofFloat(view, View.ALPHA, visible ? 0f : 1f));
            searchVisibleAnimator.playTogether(ObjectAnimator.ofFloat(view, View.SCALE_Y, visible ? 0.95f : 1f));
            searchVisibleAnimator.playTogether(ObjectAnimator.ofFloat(view, View.SCALE_X, visible ? 0.95f : 1f));
        }
        if (avatarSearchImageView != null) {
            avatarSearchImageView.setVisibility(View.VISIBLE);
            searchVisibleAnimator.playTogether(ObjectAnimator.ofFloat(avatarSearchImageView, View.ALPHA, visible ? 1f : 0f));
        }
        centerScale = true;
        requestLayout();
        searchVisibleAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                for (int i = 0; i < viewsToHide.size(); i++) {
                    View view = viewsToHide.get(i);
                    if (visible) {
                        view.setVisibility(View.INVISIBLE);
                        view.setAlpha(0);
                    } else {
                        view.setAlpha(1f);
                    }
                }

                if (visible && !ignoreTitles) {
                    if (titleTextView[0] != null) {
                        titleTextView[0].setVisibility(View.GONE);
                    }
                    if (titleTextView[1] != null) {
                        titleTextView[1].setVisibility(View.GONE);
                    }
                }

                if (avatarSearchImageView != null) {
                    if (!visible) {
                        avatarSearchImageView.setVisibility(View.GONE);
                    }
                }
            }
        });

        searchVisibleAnimator.setDuration(150).start();

        if (backButtonImageView != null) {
            Drawable drawable = backButtonImageView.getDrawable();
            if (drawable instanceof MenuDrawable) {
                MenuDrawable menuDrawable = (MenuDrawable) drawable;
                menuDrawable.setRotateToBack(true);
                menuDrawable.setRotation(visible ? 1 : 0, true);
            }
        }
    }

    public void setInterceptTouches(boolean value) {
        interceptTouches = value;
    }

    public void setInterceptTouchEventListener(View.OnTouchListener listener) {
        interceptTouchEventListener = listener;
    }

    public void setExtraHeight(int value) {
        extraHeight = value;
        if (actionMode != null) {
            FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) actionMode.getLayoutParams();
            layoutParams.bottomMargin = extraHeight;
            actionMode.setLayoutParams(layoutParams);
        }
    }

    public void setM3LargeFlexible(boolean value) {
        if (m3LargeFlexible == value) return;
        m3LargeFlexible = value;
        if (m3LargeFlexible) {
            extraHeight = m3ExpandedExtraHeight;
            setClipChildren(false);
            setClipToPadding(false);
            if (titleTextView[0] != null) {
                titleTextView[0].setTextSize(32);
                titleTextView[0].setTypeface(AndroidUtilities.bold());
                titleTextView[0].setAlpha(1.0f);
            }
            int topColor = Theme.getColor(Theme.key_windowBackgroundGray, resourcesProvider);
            setBackgroundColor(topColor);
            setShadowAlpha(0);
            updateM3TitleTransform();
        } else {
            extraHeight = 0;
            if (titleTextView[0] != null) {
                titleTextView[0].setTextSize(AndroidUtilities.isTablet() ? 20 : 18);
                titleTextView[0].setScaleX(1.0f);
                titleTextView[0].setScaleY(1.0f);
                titleTextView[0].setTranslationX(0f);
                titleTextView[0].setTranslationY(0f);
            }
        }
        requestLayout();
    }

    public boolean isM3LargeFlexible() {
        return m3LargeFlexible;
    }

    public int getM3ExpandedExtraHeight() {
        return m3ExpandedExtraHeight;
    }

    public float getM3CollapseProgress() {
        return m3CollapseProgress;
    }

    public void setM3CollapseProgress(float progress) {
        if (!m3LargeFlexible) return;
        progress = Math.max(0.0f, Math.min(1.0f, progress));
        if (Math.abs(m3CollapseProgress - progress) < 0.0001f) return;
        m3CollapseProgress = progress;

        updateM3TitleTransform();

        int lowerColor = Theme.getColor(Theme.key_actionBarDefault, resourcesProvider);
        int topColor = Theme.getColor(Theme.key_windowBackgroundGray, resourcesProvider);
        setBackgroundColor(ColorUtils.blendARGB(topColor, lowerColor, m3CollapseProgress));
        if (xyz.nextalone.nagram.ui.UIStyleEngine.isMaterial3Expressive()) {
            setShadowAlpha(0);
        } else {
            setShadowAlpha((int) (m3CollapseProgress * 0xFF));
        }

        requestLayout();
    }

    public void updateM3TitleTransform() {
        if (!m3LargeFlexible) return;
        float p = m3CollapseProgress;

        float targetScale = 20.0f / 32.0f;
        float scale = AndroidUtilities.lerp(1.0f, targetScale, p);

        int additionalTop = occupyStatusBar ? AndroidUtilities.statusBarHeight : 0;
        int collapsedX = backButtonImageView != null && backButtonImageView.getVisibility() != GONE ? dp(AndroidUtilities.isTablet() ? 80 : 72) : dp(AndroidUtilities.isTablet() ? 26 : 24);
        int collapsedY = additionalTop + (getCurrentActionBarHeight() - dp(24)) / 2;
        int expandedX = dp(24);

        for (int i = 0; i < 2; i++) {
            if (titleTextView[i] == null) continue;
            titleTextView[i].setPivotX(0f);
            titleTextView[i].setPivotY(0f);
            titleTextView[i].setScaleX(scale);
            titleTextView[i].setScaleY(scale);

            int textH = titleTextView[i].getTextHeight() > 0 ? titleTextView[i].getTextHeight() : dp(38);
            int expandedY = additionalTop + getCurrentActionBarHeight() + m3ExpandedExtraHeight - dp(24) - textH;

            float transX = AndroidUtilities.lerp((float) (expandedX - collapsedX), 0f, p);
            float transY = AndroidUtilities.lerp((float) (expandedY - collapsedY), 0f, p);
            titleTextView[i].setTranslationX(transX);
            titleTextView[i].setTranslationY(transY);
            if (i == 0) {
                titleTextView[i].setAlpha(1.0f);
            }
        }
    }

    public int getExtraHeight() {
        return extraHeight;
    }

    public int getMeasuredHeightNoExtra() {
        return getMeasuredHeight() - extraHeight;
    }

    public void closeSearchField() {
        closeSearchField(true);
    }

    public void closeSearchField(boolean closeKeyboard) {
        if (!isSearchFieldVisible || menu == null) {
            return;
        }
        menu.closeSearchField(closeKeyboard);
    }

    public void openSearchField(String text, boolean animated) {
        if (menu == null || text == null) {
            return;
        }
        menu.openSearchField(!isSearchFieldVisible, !isSearchFieldVisible, text, animated);
    }

    public void openSearchField(boolean animated) {
        if (menu == null) {
            return;
        }
        menu.openSearchField(!isSearchFieldVisible, false, "", animated);
    }

    public void setSearchFilter(FiltersView.MediaFilterData filter) {
        if (menu != null) {
            menu.setFilter(filter);
        }
    }

    public void clearSearchFilters() {
        if (menu != null) {
            menu.clearSearchFilters();
        }
    }

    public void setSearchFieldText(String text) {
        menu.setSearchFieldText(text);
    }

    public void onSearchPressed() {
        menu.onSearchPressed();
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (backButtonImageView != null) {
            backButtonImageView.setEnabled(enabled);
        }
        if (menu != null) {
            menu.setEnabled(enabled);
        }
        if (actionMode != null) {
            actionMode.setEnabled(enabled);
        }
    }

    @Override
    public void requestLayout() {
        if (ignoreLayoutRequest) {
            return;
        }
        super.requestLayout();
    }

    @Override
    public void onViewAdded(View child) {
        super.onViewAdded(child);
    }

    private int additionalTextLeft;

    public void setAdditionalTextLeft(int x) {
        additionalTextLeft = x;
    }


    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = MeasureSpec.getSize(heightMeasureSpec);
        int actionBarHeight = getCurrentActionBarHeight();
        int actionBarHeightSpec = MeasureSpec.makeMeasureSpec(actionBarHeight, MeasureSpec.EXACTLY);

        ignoreLayoutRequest = true;
        if (actionModeTop != null) {
            FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) actionModeTop.getLayoutParams();
            layoutParams.height = AndroidUtilities.statusBarHeight;
        }
        if (actionMode != null) {
            final int rightPad = (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() && glassMode) ? dp(12) : 0;
            actionMode.setPadding(0, occupyStatusBar ? AndroidUtilities.statusBarHeight : 0, rightPad, 0);
        }
        ignoreLayoutRequest = false;

        int currentExtra = m3LargeFlexible ? (int) (m3ExpandedExtraHeight * (1.0f - m3CollapseProgress)) : extraHeight;
        setMeasuredDimension(width, actionBarHeight + (occupyStatusBar ? AndroidUtilities.statusBarHeight : 0) + currentExtra);

        int textLeft;
        if (backButtonImageView != null && backButtonImageView.getVisibility() != GONE) {
            int backBtnWidth = (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() && glassMode) ? dp(58) : dp(54);
            backButtonImageView.measure(MeasureSpec.makeMeasureSpec(backBtnWidth, MeasureSpec.EXACTLY), actionBarHeightSpec);
            textLeft = dp(AndroidUtilities.isTablet() ? 80 : 72);
        } else {
            textLeft = dp(AndroidUtilities.isTablet() ? 26 : 18);
        }
        // textLeft += additionalTextLeft;

        if (menu != null && menu.getVisibility() != GONE) {
            int menuWidth;
            boolean searchFieldIsVisible = menu.searchFieldVisible();
            final boolean hasBackButton = backButtonImageView != null && backButtonImageView.getVisibility() != GONE;
            int searchLeft = dp(menuOccupyBack ? 0 : AndroidUtilities.isTablet() ? 74 : 66);
            int searchRight = 0;
            if (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() && glassMode) {
                final int edge = dp(6);
                final int s = dp(46);
                final int p = dp(6);
                final int gap = dp(8);
                searchLeft = hasBackButton ? (edge + s + p * 2 + gap) : edge;
                searchRight = hasBackButton ? gap : edge;
            }
            if (searchFieldIsVisible && !this.isSearchFieldVisible) {
                menuWidth = MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST);
                menu.measure(menuWidth, actionBarHeightSpec);
                int itemsWidth = menu.getItemsMeasuredWidth(true);
                menuWidth = MeasureSpec.makeMeasureSpec(width - searchLeft - searchRight + menu.getItemsMeasuredWidth(true), MeasureSpec.EXACTLY);
                if (!isMenuOffsetSuppressed) {
                    menu.translateXItems(-itemsWidth);
                }
            } else if (isSearchFieldVisible) {
                menuWidth = MeasureSpec.makeMeasureSpec(width - searchLeft - searchRight, MeasureSpec.EXACTLY);
                if (!isMenuOffsetSuppressed) {
                    menu.translateXItems(0);
                }
            } else {
                menuWidth = MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST);
                if (!isMenuOffsetSuppressed) {
                    menu.translateXItems(0);
                }
            }
            menu.measure(menuWidth, actionBarHeightSpec);

        }

        for (int i = 0; i < 2; i++) {
            if (titleTextView[0] != null && titleTextView[0].getVisibility() != GONE || subtitleTextView != null && subtitleTextView.getVisibility() != GONE) {
                // A closing search field keeps filling the menu during its fade-out; don't squeeze the title for it.
                int titleMenuWidth = menu != null ? menu.getMeasuredWidth() - (isSearchFieldVisible ? 0 : menu.getClosingSearchFieldWidth()) : 0;
                int availableWidth;
                if (centerTitleAndGlass) {
                    int sideInset = Math.max(textLeft, titleMenuWidth + dp(16) + titleRightMargin);
                    availableWidth = width - sideInset * 2;
                } else {
                    availableWidth = width - titleMenuWidth - dp(16) - textLeft - titleRightMargin;
                }
                if (m3LargeFlexible) {
                    availableWidth = Math.max(availableWidth, width - dp(48));
                }
                availableWidth = Math.max(availableWidth, 0);

                if (((fromBottom && i == 0) || (!fromBottom && i == 1)) && overlayTitleAnimation && titleAnimationRunning) {
                    titleTextView[i].setTextSize(glassMode ? 17 : !AndroidUtilities.isTablet() && getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE ? 18 : 20);
                } else {
                    if (titleTextView[0] != null && titleTextView[0].getVisibility() != GONE && subtitleTextView != null && subtitleTextView.getVisibility() != GONE) {
                        if (titleTextView[i] != null) {
                            titleTextView[i].setTextSize(glassMode ? 17 : AndroidUtilities.isTablet() ? 20 : 18);
                        }
                        subtitleTextView.setTextSize(AndroidUtilities.isTablet() ? 16 : 14);
                        if (additionalSubtitleTextView != null) {
                            additionalSubtitleTextView.setTextSize(AndroidUtilities.isTablet() ? 16 : 14);
                        }
                    } else {
                        if (titleTextView[i] != null && titleTextView[i].getVisibility() != GONE) {
                            if (m3LargeFlexible) {
                                titleTextView[i].setTextSize(32);
                            } else {
                                titleTextView[i].setTextSize(glassMode ? 17 : !AndroidUtilities.isTablet() && getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE ? 18 : 20);
                            }
                        }
                        if (subtitleTextView != null && subtitleTextView.getVisibility() != GONE) {
                            subtitleTextView.setTextSize(!AndroidUtilities.isTablet() && getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE ? 14 : 16);
                        }
                        if (additionalSubtitleTextView != null) {
                            additionalSubtitleTextView.setTextSize(!AndroidUtilities.isTablet() && getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE ? 14 : 16);
                        }
                    }
                }

                if (titleTextView[i] != null && titleTextView[i].getVisibility() != GONE) {
                    int titleH = m3LargeFlexible ? dp(48) : dp(24);
                    titleTextView[i].measure(MeasureSpec.makeMeasureSpec(availableWidth, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(titleH + titleTextView[i].getPaddingTop() + titleTextView[i].getPaddingBottom(), MeasureSpec.AT_MOST));
                    if (centerScale) {
                        CharSequence text = titleTextView[i].getText();
                        titleTextView[i].setPivotX(titleTextView[i].getTextPaint().measureText(text, 0, text.length()) / 2f);
                        titleTextView[i].setPivotY((dp(24) >> 1));
                    } else {
                        titleTextView[i].setPivotX(0);
                        titleTextView[i].setPivotY(0);
                    }
                }
                if (subtitleTextView != null && subtitleTextView.getVisibility() != GONE) {
                    subtitleTextView.measure(MeasureSpec.makeMeasureSpec(availableWidth, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(dp(20), MeasureSpec.AT_MOST));
                }
                if (additionalSubTitleOverlayContainer != null) {
                    additionalSubTitleOverlayContainer.measure(MeasureSpec.makeMeasureSpec(availableWidth, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(height, MeasureSpec.AT_MOST));
                }
                if (additionalSubtitleTextView != null && additionalSubtitleTextView.getVisibility() != GONE) {
                    additionalSubtitleTextView.measure(MeasureSpec.makeMeasureSpec(availableWidth, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(dp(20), MeasureSpec.AT_MOST));
                }
            }
        }

        if (avatarSearchImageView != null) {
            avatarSearchImageView.measure(
                    MeasureSpec.makeMeasureSpec(dp(42), MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(dp(42), MeasureSpec.EXACTLY)
            );
        }

        int childCount = getChildCount();
        for (int i = 0; i < childCount; i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE || child == titleTextView[0] || child == titleTextView[1] || child == additionalSubTitleOverlayContainer || child == subtitleTextView || child == menu || child == backButtonImageView || child == additionalSubtitleTextView || child == avatarSearchImageView) {
                continue;
            }
            if (child == chatAvatarContainer && xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass()) {
                final int edge = dp(6);
                final int gap  = dp(8);
                final int p    = dp(6);
                final int s    = dp(46);
                boolean hasBack = backButtonImageView != null && backButtonImageView.getVisibility() != GONE;
                int minL = hasBack ? (edge + s + p * 2 + gap) : edge;
                int effectiveMenuW = getEffectiveRightWidth();
                int menuPillWidth = (effectiveMenuW > 0 && !doNotDrawGlassMenu) ? Math.max(s, effectiveMenuW) + p * 2 : 0;
                int maxR = (menuPillWidth > 0) ? (width - edge - menuPillWidth - gap) : (width - edge);
                int maxCenterWidth = Math.max(dp(110), maxR - minL);
                child.measure(
                        MeasureSpec.makeMeasureSpec(maxCenterWidth, MeasureSpec.AT_MOST),
                        MeasureSpec.makeMeasureSpec(getMeasuredHeight(), MeasureSpec.EXACTLY)
                );
            } else {
                measureChildWithMargins(child, widthMeasureSpec, 0, MeasureSpec.makeMeasureSpec(getMeasuredHeight(), MeasureSpec.EXACTLY), 0);
            }
        }
    }

    public void setMenuOffsetSuppressed(boolean menuOffsetSuppressed) {
        isMenuOffsetSuppressed = menuOffsetSuppressed;
    }

    int prevWidth;

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        int additionalTop = occupyStatusBar ? AndroidUtilities.statusBarHeight : 0;
        if (prevWidth != getMeasuredWidth()) {
            prevWidth = getMeasuredWidth();
            checkAvatarContainerWidth(animatorAvatarContainerWidth.isAnimating());
        }

        final int capsulePad = xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() && glassMode ? dp(6) : 0;

        int textLeft;
        if (backButtonImageView != null && backButtonImageView.getVisibility() != GONE) {
            backButtonImageView.layout(capsulePad, additionalTop, capsulePad + backButtonImageView.getMeasuredWidth(), additionalTop + backButtonImageView.getMeasuredHeight());
            textLeft = xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() && glassMode ? dp(88) : (glassMode ? dp(76) + capsulePad : dp(AndroidUtilities.isTablet() ? 80 : 72));
        } else {
            textLeft = xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() && glassMode ? (capsulePad + dp(16)) : (glassMode ? dp(24) + capsulePad : dp(AndroidUtilities.isTablet() ? 26 : 18));
        }
        textLeft += additionalTextLeft;

        if (menu != null && menu.getVisibility() != GONE) {
            int searchLeft = dp(menuOccupyBack ? 0 : AndroidUtilities.isTablet() ? 74 : 66);
            if (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() && glassMode) {
                final int edge = dp(6);
                final int s = dp(46);
                final int p = dp(6);
                final int gap = dp(8);
                final boolean hasBackButton = backButtonImageView != null && backButtonImageView.getVisibility() != GONE;
                searchLeft = hasBackButton ? (edge + s + p * 2 + gap) : edge;
            }
            int menuLeft = menu.searchFieldVisible() ? searchLeft : (getMeasuredWidth() - capsulePad) - menu.getMeasuredWidth();
            menu.layout(menuLeft, additionalTop, menuLeft + menu.getMeasuredWidth(), additionalTop + menu.getMeasuredHeight());
        }

        for (int i = 0; i < 2; i++) {
            if (titleTextView[i] != null && titleTextView[i].getVisibility() != GONE) {
                int textTop;
                if (((fromBottom && i == 0) || (!fromBottom && i == 1)) && overlayTitleAnimation && titleAnimationRunning) {
                    textTop = (getCurrentActionBarHeight() - titleTextView[i].getTextHeight()) / 2;
                } else {
                    if ((subtitleTextView != null && subtitleTextView.getVisibility() != GONE)) {
                        textTop = (getCurrentActionBarHeight() / 2 - titleTextView[i].getTextHeight()) / 2 + dp(2) + dp(!AndroidUtilities.isTablet() && getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE ? 2 : 3);
                    } else {
                        textTop = (getCurrentActionBarHeight() - titleTextView[i].getTextHeight()) / 2;
                    }
                }
                if (isCentered()) {
                    int cLeft = getMeasuredWidth() / 2 - titleTextView[i].getMeasuredWidth() / 2;
                    int cRight = getMeasuredWidth() / 2 + titleTextView[i].getMeasuredWidth() / 2;
                    if (cLeft < textLeft) {
                        int shift = textLeft - cLeft;
                        cLeft += shift;
                        cRight += shift;
                    }
                    titleTextView[i].layout(cLeft, additionalTop + textTop - titleTextView[i].getPaddingTop(), cRight, additionalTop + textTop + titleTextView[i].getTextHeight() - titleTextView[i].getPaddingTop() + titleTextView[i].getPaddingBottom());
                } else {
                    int titleLeft = centerTitleAndGlass ? (getMeasuredWidth() - titleTextView[i].getMeasuredWidth()) / 2 : textLeft;
                    titleTextView[i].layout(titleLeft, additionalTop + textTop - titleTextView[i].getPaddingTop(), titleLeft + titleTextView[i].getMeasuredWidth(), additionalTop + textTop + titleTextView[i].getTextHeight() - titleTextView[i].getPaddingTop() + titleTextView[i].getPaddingBottom());
                }
            }
        }
        if (m3LargeFlexible) {
            updateM3TitleTransform();
        }
        if (additionalSubTitleOverlayContainer != null) {
            int textTop = getCurrentActionBarHeight() / 2 + (getCurrentActionBarHeight() / 2 - additionalSubTitleOverlayContainer.getMeasuredHeight()) / 2 - dp(2);
            additionalSubTitleOverlayContainer.layout(textLeft, additionalTop + textTop, textLeft + additionalSubTitleOverlayContainer.getMeasuredWidth(), additionalTop + textTop + additionalSubTitleOverlayContainer.getMeasuredHeight());
        }
        if (subtitleTextView != null && subtitleTextView.getVisibility() != GONE) {
            int textTop = getCurrentActionBarHeight() / 2 + (getCurrentActionBarHeight() / 2 - subtitleTextView.getTextHeight()) / 2 - dp(2);
            if (isCentered()) {
                int sLeft = getMeasuredWidth() / 2 - subtitleTextView.getMeasuredWidth() / 2;
                int sRight = getMeasuredWidth() / 2 + subtitleTextView.getMeasuredWidth() / 2;
                if (sLeft < textLeft) {
                    int shift = textLeft - sLeft;
                    sLeft += shift;
                    sRight += shift;
                }
                subtitleTextView.layout(sLeft, additionalTop + textTop, sRight, additionalTop + textTop + subtitleTextView.getTextHeight());
            } else {
                int titleLeft = centerTitleAndGlass ? (getMeasuredWidth() - subtitleTextView.getMeasuredWidth()) / 2 : textLeft;
                subtitleTextView.layout(titleLeft, additionalTop + textTop, titleLeft + subtitleTextView.getMeasuredWidth(), additionalTop + textTop + subtitleTextView.getTextHeight());
            }
        }

        if (additionalSubtitleTextView != null && additionalSubtitleTextView.getVisibility() != GONE) {
            int textTop = getCurrentActionBarHeight() / 2 + (getCurrentActionBarHeight() / 2 - additionalSubtitleTextView.getTextHeight()) / 2 - dp(!AndroidUtilities.isTablet() && getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE ? 1 : 1);

            if (isCentered()) {
                int sLeft = getMeasuredWidth() / 2 - additionalSubtitleTextView.getMeasuredWidth() / 2;
                int sRight = getMeasuredWidth() / 2 + additionalSubtitleTextView.getMeasuredWidth() / 2;
                if (sLeft < textLeft) {
                    int shift = textLeft - sLeft;
                    sLeft += shift;
                    sRight += shift;
                }
                additionalSubtitleTextView.layout(sLeft, additionalTop + textTop, sRight, additionalTop + textTop + additionalSubtitleTextView.getTextHeight());
            } else {
                additionalSubtitleTextView.layout(textLeft, additionalTop + textTop, textLeft + additionalSubtitleTextView.getMeasuredWidth(), additionalTop + textTop + additionalSubtitleTextView.getTextHeight());
            }

        }

        if (avatarSearchImageView != null) {
            int avatarLeft = (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() && glassMode) ? dp(78) : dp(56 + 8);
            avatarSearchImageView.layout(
                avatarLeft,
                additionalTop + (getCurrentActionBarHeight() - avatarSearchImageView.getMeasuredHeight()) / 2,
                avatarLeft + avatarSearchImageView.getMeasuredWidth(),
                additionalTop + (getCurrentActionBarHeight() + avatarSearchImageView.getMeasuredHeight()) / 2
            );
        }

        int childCount = getChildCount();
        for (int i = 0; i < childCount; i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE || child == titleTextView[0] || child == titleTextView[1] || child == additionalSubTitleOverlayContainer || child == subtitleTextView || child == menu || child == backButtonImageView || child == additionalSubtitleTextView || child == avatarSearchImageView) {
                continue;
            }

            LayoutParams lp = (LayoutParams) child.getLayoutParams();

            int width = child.getMeasuredWidth();
            int height = child.getMeasuredHeight();
            int childLeft;
            int childTop;

            int gravity = lp.gravity;
            if (gravity == -1) {
                gravity = Gravity.TOP | Gravity.LEFT;
            }

            final int absoluteGravity = gravity & Gravity.HORIZONTAL_GRAVITY_MASK;
            final int verticalGravity = gravity & Gravity.VERTICAL_GRAVITY_MASK;

            switch (absoluteGravity & Gravity.HORIZONTAL_GRAVITY_MASK) {
                case Gravity.CENTER_HORIZONTAL:
                    childLeft = (getMeasuredWidth() - width) / 2 + lp.leftMargin - lp.rightMargin;
                    break;
                case Gravity.RIGHT:
                    if (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() && glassMode && child != actionMode) {
                        final int edge = dp(6);
                        final int s = dp(46);
                        final int p = dp(6);
                        int anchorCenter = getMeasuredWidth() - edge - p - s / 2;
                        childLeft = anchorCenter - width / 2;
                    } else {
                        childLeft = getMeasuredWidth() - width - lp.rightMargin;
                    }
                    break;
                case Gravity.LEFT:
                default:
                    childLeft = lp.leftMargin;
            }

            switch (verticalGravity) {
                case Gravity.CENTER_VERTICAL:
                    childTop = (bottom - top - height) / 2 + lp.topMargin - lp.bottomMargin;
                    break;
                case Gravity.BOTTOM:
                    if (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() && glassMode && child != actionMode) {
                        childTop = additionalTop + (getCurrentActionBarHeight() - height) / 2;
                    } else {
                        childTop = (bottom - top) - height - lp.bottomMargin;
                    }
                    break;
                default:
                    childTop = lp.topMargin;
            }
            child.layout(childLeft, childTop, childLeft + width, childTop + height);
        }
    }

    public void onMenuButtonPressed() {
        if (isActionModeShowed()) {
            return;
        }
        if (menu != null) {
            menu.onMenuButtonPressed();
        }
    }

    public void onResume() {
        resumed = true;
        updateAttachState();
    }

    protected void onPause() {
        resumed = false;
        updateAttachState();
        if (menu != null) {
            menu.hideAllPopupMenus();
        }
    }

    public void setAllowOverlayTitle(boolean value) {
        allowOverlayTitle = value;
    }

    public void setTitleActionRunnable(Runnable action) {
        lastRunnable = titleActionRunnable = action;
    }

    boolean overlayTitleAnimationInProgress;

    public void setTitleOverlayText(String title, int titleId, Runnable action) {
        if (!allowOverlayTitle || parentFragment.parentLayout == null) {
            return;
        }
        overlayTitleToSet[0] = title;
        overlayTitleToSet[1] = titleId;
        overlayTitleToSet[2] = action;
        if (overlayTitleAnimationInProgress) {
            return;
        }
        if (lastOverlayTitle == null && title == null || (lastOverlayTitle != null && lastOverlayTitle.equals(title))) {
            return;
        }
        lastOverlayTitle = title;

        if (additionalSubTitleOverlayContainer != null) {
            final CharSequence textToSet;
            if (titleId == R.string.ConnectingToProxyWithDots) {
                textToSet = AndroidUtilities.replaceArrows(getString(R.string.TitleSetupProxy), true, dp(8f / 3f), dp(2));
            } else {
                textToSet = null;
            }
            additionalSubTitleOverlayContainer.setText(textToSet, true);
        }


        CharSequence textToSet = title != null ? LocaleController.getString(title, titleId) : lastTitle;
        Drawable rightDrawableToSet = title != null ? null : lastRightDrawable;
        boolean ellipsize = false;
        if (title != null) {
            int index = TextUtils.indexOf(textToSet, "...");
            if (index >= 0) {
                SpannableString spannableString = SpannableString.valueOf(textToSet);
                ellipsizeSpanAnimator.wrap(spannableString, index);
                textToSet = spannableString;
                ellipsize = true;
            }
        }
        titleOverlayShown = title != null;
        if ((textToSet != null && titleTextView[0] == null) || getMeasuredWidth() == 0 || (titleTextView[0] != null && titleTextView[0].getVisibility() != View.VISIBLE)) {
            createTitleTextView(0);
            if (supportsHolidayImage) {
                titleTextView[0].invalidate();
                invalidate();
            }
            titleTextView[0].setText(textToSet);
            titleTextView[0].setDrawablePadding(dp(4));
            titleTextView[0].setRightDrawable(rightDrawableToSet);
            titleTextView[0].setRightDrawableOnClick(rightDrawableOnClickListener);
            if (rightDrawableToSet instanceof AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable) {
                ((AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable) rightDrawableToSet).setParentView(titleTextView[0]);
            }
            if (ellipsize) {
                ellipsizeSpanAnimator.addView(titleTextView[0]);
            } else {
                ellipsizeSpanAnimator.removeView(titleTextView[0]);
            }
        } else if (titleTextView[0] != null) {
            titleTextView[0].animate().cancel();
            if (titleTextView[1] != null) {
                titleTextView[1].animate().cancel();
            }
            if (titleTextView[1] == null) {
                createTitleTextView(1);
            }
            titleTextView[1].setText(textToSet);
            titleTextView[1].setDrawablePadding(dp(4));
            titleTextView[1].setRightDrawable(rightDrawableToSet);
            titleTextView[1].setRightDrawableOnClick(rightDrawableOnClickListener);
            if (rightDrawableToSet instanceof AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable) {
                ((AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable) rightDrawableToSet).setParentView(titleTextView[1]);
            }
            if (ellipsize) {
                ellipsizeSpanAnimator.addView(titleTextView[1]);
            }
            overlayTitleAnimationInProgress = true;
            // the new title keeps the alpha the title had, e.g. hidden under the topics opened in the side panel
            final float titleAlpha = adaptiveBackgroundHideTitle ? 1.0f - onTopAnimated : titleTextView[0].getAlpha();
            SimpleTextView tmp = titleTextView[1];
            titleTextView[1] = titleTextView[0];
            titleTextView[0] = tmp;
            titleTextView[0].setAlpha(0);
            titleTextView[0].setTranslationY(-dp(20));
            titleTextView[0].animate()
                    .alpha(titleAlpha)
                    .translationY(0)
                    .setDuration(220).start();
            ViewPropertyAnimator animator = titleTextView[1].animate()
                    .alpha(0);
            if (subtitleTextView == null) {
                animator.translationY(dp(20));
            } else {
                animator.scaleY(0.7f).scaleX(0.7f);
            }
            requestLayout();
            centerScale = true;
            animator.setDuration(220).setListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    if (titleTextView[1] != null && titleTextView[1].getParent() != null) {
                        ViewGroup viewGroup = (ViewGroup) titleTextView[1].getParent();
                        viewGroup.removeView(titleTextView[1]);
                    }
                    ellipsizeSpanAnimator.removeView(titleTextView[1]);
                    titleTextView[1] = null;
                    overlayTitleAnimationInProgress = false;
                    setTitleOverlayText((String) overlayTitleToSet[0], (int) overlayTitleToSet[1], (Runnable) overlayTitleToSet[2]);
                }
            }).start();
        }
        titleActionRunnable = action != null ? action : lastRunnable;
    }

    public boolean isSearchFieldVisible() {
        return isSearchFieldVisible;
    }

    public void setOccupyStatusBar(boolean value) {
        occupyStatusBar = value;
        if (actionMode != null) {
            final int rightPad = (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() && glassMode) ? dp(12) : 0;
            actionMode.setPadding(0, occupyStatusBar ? AndroidUtilities.statusBarHeight : 0, rightPad, 0);
        }
    }

    public boolean getOccupyStatusBar() {
        return occupyStatusBar;
    }

    public void setItemsBackgroundColor(int color, boolean isActionMode) {
        if (isActionMode) {
            itemsActionModeBackgroundColor = color;
            if (actionModeVisible) {
                if (backButtonImageView != null) {
                    updateBackButtonBackground();
                }
            }
            if (actionMode != null) {
                actionMode.updateItemsBackgroundColor();
            }
        } else {
            itemsBackgroundColor = color;
            if (backButtonImageView != null) {
                updateBackButtonBackground();
            }
            if (menu != null) {
                menu.updateItemsBackgroundColor();
            }
        }
    }

    public void setItemsColor(int color, boolean isActionMode) {
        if (isActionMode) {
            itemsActionModeColor = color;
            if (actionMode != null) {
                actionMode.updateItemsColor();
            }
            if (backButtonImageView != null) {
                Drawable drawable = backButtonImageView.getDrawable();
                if (drawable instanceof BackDrawable) {
                    ((BackDrawable) drawable).setRotatedColor(color);
                } else if (drawable instanceof BitmapDrawable || drawable instanceof VectorDrawable) {
                    backButtonImageView.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN));
                } else if (drawable != null) {
                    backButtonImageView.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN));
                }
            }
        } else {
            itemsColor = color;
            if (backButtonImageView != null) {
                if (itemsColor != 0) {
                    Drawable drawable = backButtonImageView.getDrawable();
                    if (drawable instanceof BackDrawable) {
                        ((BackDrawable) drawable).setColor(color);
                    } else if (drawable instanceof MenuDrawable) {
                        ((MenuDrawable) drawable).setIconColor(color);
                    } else if (drawable != null) {
                        backButtonImageView.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN));
                    }
                }
            }
            if (menu != null) {
                menu.updateItemsColor();
            }
        }

        if (backButtonImageView != null && (mAlwaysApplyColorFilterToBackButton || (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() && glassMode))) {
            backButtonImageView.setColorFilter(new PorterDuffColorFilter(itemsColor, PorterDuff.Mode.SRC_IN));
        }
        updateBackButtonBackground();
    }

    public void setCastShadows(boolean value) {
        if (castShadows != value && getParent() instanceof View) {
            ((View) getParent()).invalidate();
            invalidate();
        }
        castShadows = value;
    }

    public void setShadowAlpha(int alpha) {
        if (this.shadowAlpha == alpha) return;
        if (getParent() instanceof View) {
            ((View) getParent()).invalidate();
            invalidate();
        }
        this.shadowAlpha = alpha;
    }

    public int getShadowAlpha() {
        return shadowAlpha;
    }

    public boolean getCastShadows() {
        return castShadows;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (chatAvatarContainer != null && glassMode) {
            if (ev.getAction() == MotionEvent.ACTION_DOWN) {
                final int x = (int) ev.getX();
                final int y = (int) ev.getY();
                View child = findChildUnder(this, x, y, chatAvatarContainer);
                if (child == null) {
                    child = findChildUnder(this, x, y, null);
                }

                boolean contains = false;
                contains |= glassDrawable != null && (chatAvatarContainer == null || chatAvatarContainer.getAlpha() > 0.05f) && glassDrawable.getBounds().contains(x, y);
                if (child != null && child != chatAvatarContainer) {
                    contains |= glassDrawableBack != null && glassDrawableBack.getBounds().contains(x, y);
                    contains |= glassDrawableMenu != null && glassDrawableMenu.getBounds().contains(x, y);
                }

                if (!contains) {
                    return false;
                }
            }
        }

        return super.dispatchTouchEvent(ev);
    }

    public static View findChildUnder(ViewGroup parent, float x, float y, View exclude) {
        for (int i = parent.getChildCount() - 1; i >= 0; i--) {
            View child = parent.getChildAt(i);

            if (child.getVisibility() != View.VISIBLE || child == exclude) continue;

            if (x >= child.getX() && x <= (child.getX() + child.getWidth())
                    && y >= child.getTop() && y <= child.getBottom()) {
                return child;
            }
        }
        return null;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (forceSkipTouches) {
            return false;
        }
        return super.onTouchEvent(event) || interceptTouches;
    }

    public static int getCurrentActionBarHeight() {
        if (AndroidUtilities.isTablet()) {
            // not lower in the landscape: the glass buttons (46dp) are as far from the top as from the side (6dp)
            return dp(46 + 6 * 2);
        } else if (AndroidUtilities.displaySize.x > AndroidUtilities.displaySize.y) {
            return dp(48);
        } else {
            return dp(56);
        }
    }

    public void setTitleAnimated(CharSequence title, boolean fromBottom, long duration) {
        setTitleAnimated(title, fromBottom, duration, null);
    }

    public void setTitleAnimated(CharSequence title, boolean fromBottom, long duration, Interpolator interpolator) {
        if (titleTextView[0] == null || title == null) {
            setTitle(title);
            return;
        }
        boolean crossfade = overlayTitleAnimation && !TextUtils.isEmpty(subtitle);
        if (crossfade) {
            if (subtitleTextView.getVisibility() != View.VISIBLE) {
                subtitleTextView.setVisibility(View.VISIBLE);
                subtitleTextView.setAlpha(0);
            }
            subtitleTextView.animate().alpha(fromBottom ? 0 : 1f).setDuration(220).start();
        }
        if (titleTextView[1] != null) {
            if (titleTextView[1].getParent() != null) {
                ViewGroup viewGroup = (ViewGroup) titleTextView[1].getParent();
                viewGroup.removeView(titleTextView[1]);
            }
            titleTextView[1] = null;
        }
        titleTextView[1] = titleTextView[0];
        titleTextView[0] = null;
        setTitle(title);
        this.fromBottom = fromBottom;
        titleTextView[0].setAlpha(0);
        if (!crossfade) {
            titleTextView[0].setTranslationY(fromBottom ? dp(20) : -dp(20));
        }
        ViewPropertyAnimator a1 = titleTextView[0].animate().alpha(1f).translationY(0).setDuration(duration);
        if (interpolator != null) {
            a1.setInterpolator(interpolator);
        }
        a1.start();

        titleAnimationRunning = true;
        ViewPropertyAnimator a = titleTextView[1].animate().alpha(0);
        if (!crossfade) {
            a.translationY(fromBottom ? -dp(20) : dp(20));
        }
        if (interpolator != null) {
            a.setInterpolator(interpolator);
        }
        a.setDuration(duration).setListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (titleTextView[1] != null && titleTextView[1].getParent() != null) {
                    ViewGroup viewGroup = (ViewGroup) titleTextView[1].getParent();
                    viewGroup.removeView(titleTextView[1]);
                }
                titleTextView[1] = null;
                titleAnimationRunning = false;

                if (crossfade && fromBottom) {
                    subtitleTextView.setVisibility(View.GONE);
                }

                requestLayout();
            }
        }).start();
        requestLayout();
    }

    // NagramX: use folder name as title
    public void setTitleAnimatedX(CharSequence title, Drawable rightDrawable, boolean forward, long duration) {
        if (titleTextView[0] == null || title == null) {
            setTitle(title, rightDrawable);
            return;
        }
        if (titleTextView[1] != null) {
            if (titleTextView[1].getParent() != null) {
                ViewGroup viewGroup = (ViewGroup) titleTextView[1].getParent();
                viewGroup.removeView(titleTextView[1]);
            }
            titleTextView[1] = null;
        }
        titleTextView[1] = titleTextView[0];
        titleTextView[0] = null;
        setTitle(title, rightDrawable);
        titleTextView[0].setAlpha(0);
        titleTextView[0].setTranslationX(forward ? AndroidUtilities.dp(20) : -AndroidUtilities.dp(20));
        titleTextView[0].animate().alpha(1f).translationX(0).setDuration(duration).start();

        titleAnimationRunning = true;
        ViewPropertyAnimator a = titleTextView[1].animate().alpha(0);
        a.translationX(forward ? -AndroidUtilities.dp(20) : AndroidUtilities.dp(20));
        a.setDuration(duration).setListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (titleTextView[1] != null && titleTextView[1].getParent() != null) {
                    ViewGroup viewGroup = (ViewGroup) titleTextView[1].getParent();
                    viewGroup.removeView(titleTextView[1]);
                }
                titleTextView[1] = null;
                titleAnimationRunning = false;

                requestLayout();
            }
        }).start();
        requestLayout();
    }

    @Override
    public boolean hasOverlappingRendering() {
        return false;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        attached = true;
        updateAttachState();
        if (actionModeVisible) {
            final int color = actionModeColor == 0 ? actionBarColor : actionModeColor;
            if (color == 0 || glassMode) {
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needCheckSystemBarColors);
            } else if (ColorUtils.calculateLuminance(color) < 0.7f) {
                AndroidUtilities.setLightStatusBar((Activity) getContext(), false);
            } else {
                AndroidUtilities.setLightStatusBar((Activity) getContext(), true);
            }
        }
        if (lastRightDrawable instanceof AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable) {
            ((AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable) lastRightDrawable).setParentView(titleTextView[0]);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        attached = false;
        updateAttachState();
        if (actionModeVisible) {
            if (actionBarColor == 0 || actionModeColor == 0 || glassMode) {
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needCheckSystemBarColors);
            } else {
                if (ColorUtils.calculateLuminance(actionBarColor) < 0.7f) {
                    AndroidUtilities.setLightStatusBar((Activity) getContext(), false);
                } else {
                    AndroidUtilities.setLightStatusBar((Activity) getContext(), true);
                }
            }
        }
        if (lastRightDrawable instanceof AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable) {
            ((AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable) lastRightDrawable).setParentView(null);
        }
    }

    private void updateAttachState() {
        boolean attachState = attached && resumed;
        if (this.attachState != attachState) {
            this.attachState = attachState;
            if (attachState) {
                ellipsizeSpanAnimator.onAttachedToWindow();
            } else {
                ellipsizeSpanAnimator.onDetachedFromWindow();
            }
        }
    }

    public ActionBarMenu getActionMode() {
        return actionMode;
    }

    public void setOverlayTitleAnimation(boolean ovelayTitleAnimation) {
        this.overlayTitleAnimation = ovelayTitleAnimation;
    }

    public void beginDelayedTransition() {
        if (!LocaleController.isRTL) {
            TransitionSet transitionSet = new TransitionSet();
            transitionSet.setOrdering(TransitionSet.ORDERING_TOGETHER);
            transitionSet.addTransition(new Fade());
            transitionSet.addTransition(new ChangeBounds() {


                public void captureStartValues(TransitionValues transitionValues) {
                    super.captureStartValues(transitionValues);
                    if (transitionValues.view instanceof SimpleTextView) {
                        float textSize = ((SimpleTextView) transitionValues.view).getTextPaint().getTextSize();
                        transitionValues.values.put("text_size", textSize);
                    }
                }

                public void captureEndValues(TransitionValues transitionValues) {
                    super.captureEndValues(transitionValues);
                    if (transitionValues.view instanceof SimpleTextView) {
                        float textSize = ((SimpleTextView) transitionValues.view).getTextPaint().getTextSize();
                        transitionValues.values.put("text_size", textSize);
                    }
                }

                @Override
                public Animator createAnimator(ViewGroup sceneRoot, TransitionValues startValues, TransitionValues endValues) {
                    if (startValues != null && startValues.view instanceof SimpleTextView) {
                        AnimatorSet animatorSet = new AnimatorSet();
                        if (startValues != null && endValues != null) {
                            Animator animator = super.createAnimator(sceneRoot, startValues, endValues);
                            float s = (float) startValues.values.get("text_size") / (float) endValues.values.get("text_size");
                            startValues.view.setScaleX(s);
                            startValues.view.setScaleY(s);
                            if (animator != null) {
                                animatorSet.playTogether(animator);
                            }
                        }
                        animatorSet.playTogether(ObjectAnimator.ofFloat(startValues.view, SCALE_X, 1f));
                        animatorSet.playTogether(ObjectAnimator.ofFloat(startValues.view, SCALE_Y, 1f));
                        animatorSet.addListener(new AnimatorListenerAdapter() {

                            @Override
                            public void onAnimationStart(Animator animation) {
                                super.onAnimationStart(animation);
                                startValues.view.setLayerType(LAYER_TYPE_HARDWARE, null);
                            }

                            @Override
                            public void onAnimationEnd(Animator animation) {
                                super.onAnimationEnd(animation);
                                startValues.view.setLayerType(LAYER_TYPE_NONE, null);
                            }
                        });
                        return animatorSet;
                    } else {
                        return super.createAnimator(sceneRoot, startValues, endValues);
                    }
                }
            });
            centerScale = false;
            transitionSet.setDuration(220);
            transitionSet.setInterpolator(CubicBezierInterpolator.DEFAULT);
            TransitionManager.beginDelayedTransition(this, transitionSet);
        }
    }

    private int getThemedColor(int key) {
        return Theme.getColor(key, resourcesProvider);
    }

    public void setDrawBlurBackground(SizeNotifierFrameLayout contentView) {
        if (!xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass()
                && !tw.nekomimi.nekogram.NekoConfig.forceActionBarBlur.Bool()
                && !tw.nekomimi.nekogram.NekoConfig.forceChatBlur.Bool()) {
            return;
        }
        blurredBackground = true;
        this.contentView = contentView;
        contentView.blurBehindViews.add(this);
        setBackground(null);
    }

    private boolean doNotDrawChild;

    /**
     * The visible glass pill of the title (the chat's avatar and name) as last drawn, in this bar's coordinates: what a
     * screen opened from the title grows out of (BotProfileWidgetActivity). False when the bar draws none.
     */
    public boolean getCenterGlassRect(Rect out) {
        if (glassDrawable == null || glassOnlyBack || !drawGlassTitle) {
            return false;
        }
        glassDrawable.getBoundsWithPaddingInset(out);
        return out.width() > 0 && out.height() > 0;
    }

    public void setSkipDrawChild(boolean skip) {
        if (doNotDrawChild != skip) {
            doNotDrawChild = skip;
            invalidate();
        }
    }

    private float searchFactor;

    public void setSearchFactor(float factor) {
        if (searchFactor != factor) {
            searchFactor = factor;
            invalidate();
        }
    }

    public void checkAvatarContainerWidth(boolean animated) {
        if (chatAvatarContainer == null) {
            return;
        }

        final boolean hasAvatar = chatAvatarContainer.hasVisibleAvatar();
        int visualWidth = chatAvatarContainer.getVisualWidth();
        if (hasAvatar) {
            //visualWidth = Math.max(visualWidth, dp(168));
        }

        final int width = Math.min(getMeasuredWidth() - dp(6 + 46 + 6 + 6 + 46 + 6), visualWidth);
        if (animated) {
            if (animatorAvatarContainerWidth.getToFactor() != width) {
                animatorAvatarContainerWidth.animateTo(width);
            }
        } else {
            animatorAvatarContainerWidth.forceFactor(width);
        }
        animatorAvatarContainerHasAvatar.setValue(hasAvatar, animated);
    }

    private final FactorAnimator animatorAvatarContainerWidth = new FactorAnimator(0, this, CubicBezierInterpolator.EASE_OUT_QUINT, 380);
    private final BoolAnimator animatorAvatarContainerHasAvatar = new BoolAnimator(0, this, CubicBezierInterpolator.EASE_OUT_QUINT, 380);

    private final FactorAnimator animatorMenuItemsWidth = new FactorAnimator(0, this, CubicBezierInterpolator.EASE_OUT_QUINT, 320);
    private final BoolAnimator animatorHasMenuItems = new BoolAnimator(0, this, CubicBezierInterpolator.EASE_OUT_QUINT, 320);

    @Override
    public void onFactorChanged(int id, float factor, float fraction, FactorAnimator callee) {
        invalidate();
    }

    private int forcedMenuWidth;
    private int forcedMenuMinWidth;
    private boolean hasForcedMenuWidth;
    private boolean hasForcedMenuMinWidth;

    public void setForcedMenuWidth(int width) {
        hasForcedMenuWidth = true;
        if (forcedMenuWidth != width) {
            forcedMenuWidth = width;
            invalidate();
        }
    }

    public void setForcedMenuMinWidth(int width) {
        hasForcedMenuMinWidth = true;
        if (forcedMenuMinWidth != width) {
            forcedMenuMinWidth = width;
            invalidate();
        }
    }

    private boolean isAnimationsAllowed;

    public void checkMenuItemsWidth() {
        final int defaultMenuWidth = Math.max(0, menu != null ? getMenuEffectiveWidth(menu) - dp(1) - dp(1) : 0);
        final int actionMenuWidth = Math.max(0, actionMode != null ? getMenuEffectiveWidth(actionMode) - dp(1) - dp(1) : 0);
        final int searchMenuWidth = dp(46);
        final int width = /*isSearchFieldVisible ? searchMenuWidth :*/ (actionModeVisible ? actionMenuWidth : defaultMenuWidth);

        animatorHasMenuItems.setValue(width > 0, isAnimationsAllowed);
        if (animatorMenuItemsWidth.getToFactor() != width) {
            if (isAnimationsAllowed) {
                animatorMenuItemsWidth.animateTo(width);
            } else {
                animatorMenuItemsWidth.forceFactor(width);
            }
        }
    }

    public int getMenuEffectiveWidth(ActionBarMenu targetMenu) {
        if (targetMenu == null || targetMenu.getVisibility() == GONE) {
            return 0;
        }
        float menuAlpha = Math.max(0f, Math.min(1f, targetMenu.getAlpha()));
        if (menuAlpha <= 0.01f) {
            return 0;
        }
        float minLeft = Float.POSITIVE_INFINITY;
        float maxRight = Float.NEGATIVE_INFINITY;
        float baseMinLeft = Float.POSITIVE_INFINITY;
        float animMinLeft = Float.POSITIVE_INFINITY;
        float animAlpha = 0f;
        int visibleCount = 0;

        for (int a = 0, count = targetMenu.getChildCount(); a < count; a++) {
            View item = targetMenu.getChildAt(a);
            if (item instanceof ActionBarMenuItem && item.getVisibility() == VISIBLE) {
                float itemAlpha = Math.max(0f, Math.min(1f, item.getAlpha()));
                if (itemAlpha <= 0.02f) {
                    continue;
                }
                visibleCount++;
                int itemW = item.getWidth() > 0 ? item.getWidth() : (item.getMeasuredWidth() > 0 ? item.getMeasuredWidth() : dp(48));
                float left = item.getX();
                float right = left + itemW;

                if (itemAlpha >= 0.98f) {
                    baseMinLeft = Math.min(baseMinLeft, left);
                    minLeft = Math.min(minLeft, left);
                    maxRight = Math.max(maxRight, right);
                } else {
                    animMinLeft = Math.min(animMinLeft, left);
                    animAlpha = Math.max(animAlpha, itemAlpha);
                    maxRight = Math.max(maxRight, right);
                }
            }
        }

        if (visibleCount > 0 && maxRight > Float.NEGATIVE_INFINITY) {
            float effectiveLeft;
            if (animMinLeft < Float.POSITIVE_INFINITY && baseMinLeft < Float.POSITIVE_INFINITY) {
                effectiveLeft = AndroidUtilities.lerp(baseMinLeft, Math.min(baseMinLeft, animMinLeft), animAlpha);
            } else if (minLeft < Float.POSITIVE_INFINITY) {
                effectiveLeft = minLeft;
            } else if (animMinLeft < Float.POSITIVE_INFINITY) {
                effectiveLeft = animMinLeft;
            } else {
                effectiveLeft = 0;
            }
            float span = maxRight - effectiveLeft;
            if (span > 0) {
                return Math.round(span * menuAlpha);
            }
        }

        if (visibleCount > 0) {
            return Math.round((dp(48) + Math.max(0, visibleCount - 1) * dp(38)) * menuAlpha);
        }

        return 0;
    }

    public int getEffectiveRightWidth() {
        int w = 0;
        if (actionModeVisible && actionMode != null && actionMode.getVisibility() != GONE) {
            w = getMenuEffectiveWidth(actionMode);
        }
        if (w <= 0 && menu != null && menu.getVisibility() != GONE) {
            w = getMenuEffectiveWidth(menu);
        }
        if (w <= 0) {
            for (int i = 0, count = getChildCount(); i < count; i++) {
                View child = getChildAt(i);
                if (child.getVisibility() == VISIBLE && child.getAlpha() > 0.05f && child != chatAvatarContainer && child != backButtonImageView && child != menu && child != actionMode) {
                    ViewGroup.LayoutParams vlp = child.getLayoutParams();
                    if (vlp instanceof LayoutParams) {
                        LayoutParams lp = (LayoutParams) vlp;
                        if ((lp.gravity & Gravity.HORIZONTAL_GRAVITY_MASK) == Gravity.RIGHT) {
                            w = Math.max(w, child.getMeasuredWidth() > 0 ? child.getMeasuredWidth() : dp(48));
                        }
                    }
                }
            }
        }
        if (hasForcedMenuWidth) {
            w = Math.max(w, forcedMenuWidth);
        } else if (hasForcedMenuMinWidth) {
            w = Math.max(w, (int) (forcedMenuMinWidth * (1f - searchFactor)));
        }
        return w;
    }

    public boolean doNotDrawGlassMenu;
    private Paint iosDividerPaint;
    private boolean drawGlassTitle = true;

    public void setDrawGlassTitle(boolean draw) {
        if (drawGlassTitle != draw) {
            drawGlassTitle = draw;
            invalidate();
        }
    }

    private Path sectionsPath;

    @Override
    public void draw(@NonNull Canvas canvas) {


        super.draw(canvas);
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        if (drawSectionsBackground) {
            final int color = Theme.multAlpha(getThemedColor(Theme.key_windowBackgroundGray), customHeaderAlpha / 255f);

            final int t = getHeight() - extraHeight;
            final int s = dp(12) + dp(16);

            if (sectionsPath == null) {
                sectionsPath = new Path();
                sectionsPath.addRect(-s, -s, s, s, Path.Direction.CW);
                sectionsPath.addCircle(0, 0, dp(16), Path.Direction.CCW);
            }

            canvas.drawRect(0, 0, getWidth(), t, Theme.fillingPaint(color));
            canvas.save();
            canvas.translate(0, t);

            canvas.save();
            canvas.clipRect(0, 0, s, dp(16));
            canvas.translate(s, dp(16));
            canvas.drawPath(sectionsPath, Theme.fillingPaint(color));
            canvas.restore();

            canvas.save();
            canvas.clipRect(getWidth() - s, 0, getWidth(), dp(16));
            canvas.translate(getWidth() - s, dp(16));
            canvas.drawPath(sectionsPath, Theme.fillingPaint(color));
            canvas.restore();

            canvas.restore();
        }

        final int p = dp(6);
        final int s = dp(46);

        final float actionModeFactor = getActionModeFactor();
        final int menuWidthA = hasForcedMenuWidth ? forcedMenuWidth : (int) animatorMenuItemsWidth.getFactor();
        final int baseMenuWidth = hasForcedMenuMinWidth ? Math.max((int) (forcedMenuMinWidth * (1f - searchFactor)), menuWidthA) : menuWidthA;
        final int menuWidth;
        if (actionModeFactor > 0 && actionMode != null) {
            int actionModeWidth = actionMode.getItemsWidth();
            menuWidth = (int) AndroidUtilities.lerp(baseMenuWidth, actionModeWidth, actionModeFactor);
        } else {
            menuWidth = baseMenuWidth;
        }

        final boolean hasBackButton = backButtonImageView != null && backButtonImageView.getVisibility() == View.VISIBLE;

        final int t = getHeight() - extraHeight - (getCurrentActionBarHeight() + s) / 2 - p;
        final int b = t + s + p * 2;

        if (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass()) {
            // iOS-style: three separate floating pill islands
            final int edge = dp(6);     // margin from screen edge
            final int gap  = dp(8);     // gap between islands
            final float rad = dp(23);
            final int capsuleTop = occupyStatusBar ? AndroidUtilities.statusBarHeight : 0;
            final int capsuleBottom = getHeight() > 0 ? getHeight() : b;

            // Left island: back button pill
            if (glassDrawableBack != null && hasBackButton) {
                glassDrawableBack.setRadius(rad);
                glassDrawableBack.setBounds(edge, capsuleTop, edge + s + p * 2, capsuleBottom);
                glassDrawableBack.draw(canvas);
            }

            // Right island: menu pill
            int effectiveMenuWidth;
            if (actionModeFactor > 0 && actionMode != null) {
                int normalW = getMenuEffectiveWidth(menu);
                int actionW = getMenuEffectiveWidth(actionMode);
                if (actionW <= 0) {
                    actionW = actionMode.getItemsWidth();
                }
                effectiveMenuWidth = Math.round(AndroidUtilities.lerp(normalW, actionW, actionModeFactor));
            } else {
                effectiveMenuWidth = getEffectiveRightWidth();
            }
            if (effectiveMenuWidth <= 0) {
                effectiveMenuWidth = menuWidth;
            }
            if (glassDrawableMenu != null && effectiveMenuWidth > 0 && !glassOnlyBack && !doNotDrawGlassMenu && !isMenuPillInOverlay()) {
                int menuRight = getWidth() - edge;
                int menuLeft = menuRight - Math.max(s, effectiveMenuWidth) - p * 2;
                glassDrawableMenu.setRadius(rad);
                glassDrawableMenu.setBounds(menuLeft, capsuleTop, menuRight, capsuleBottom);
                float alphaFactor = hasForcedMenuWidth ? 1f : Math.max(animatorHasMenuItems.getFloatValue(), actionModeFactor);
                if (alphaFactor <= 0.01f && effectiveMenuWidth > 0) {
                    alphaFactor = 1.0f;
                }
                alphaFactor *= (1.0f - searchFieldVisibleAlpha);
                if (alphaFactor > 0.01f) {
                    glassDrawableMenu.setAlpha((int) (255 * alphaFactor));
                    glassDrawableMenu.draw(canvas);
                }
            }

            // Center island: title pill (between back and menu, hugging title content or selection count)
            if (glassDrawable != null && !glassOnlyBack) {
                float titleAlpha = 1.0f;
                if (chatAvatarContainer != null) {
                    titleAlpha = chatAvatarContainer.getVisibility() == VISIBLE ? chatAvatarContainer.getAlpha() : 0f;
                } else {
                    if (titlesContainer != null) {
                        titleAlpha *= titlesContainer.getAlpha();
                    }
                    if (titleTextView[0] != null) {
                        titleAlpha *= titleTextView[0].getAlpha();
                        if (titleColorToSet != 0) {
                            titleAlpha *= (Color.alpha(titleColorToSet) / 255.0f);
                        }
                    }
                }

                View amTitleView = null;
                if (actionModeFactor > 0 && actionMode != null) {
                    for (int i = 0; i < actionMode.getChildCount(); i++) {
                        View child = actionMode.getChildAt(i);
                        if (!(child instanceof ActionBarMenuItem) && !(child instanceof ImageView) && child.getClass() != View.class && child.getVisibility() != GONE) {
                            amTitleView = child;
                            break;
                        }
                    }
                }
                final float pillAlpha = Math.min(1.0f, Math.max(Math.max(titleAlpha, actionModeFactor), searchFieldVisibleAlpha));

                if (pillAlpha > 0.01f) {
                    int minLeft = hasBackButton ? (edge + s + p * 2 + gap) : edge;
                    int maxRight = (effectiveMenuWidth > 0 && !doNotDrawGlassMenu)
                            ? (getWidth() - edge - Math.max(s, effectiveMenuWidth) - p * 2 - gap)
                            : (getWidth() - edge);

                    int leftNormal = 0;
                    int rightNormal = 0;
                    boolean hasNormalBounds = false;

                    if (chatAvatarContainer != null) {
                        final int maxCenterWidth = Math.max(dp(110), maxRight - minLeft);
                        final int visualW = chatAvatarContainer.getVisualWidth();
                        final int desiredWidth = Math.max(dp(110), visualW + p * 2 + dp(10));
                        final int width = Math.min(maxCenterWidth, desiredWidth);
                        int left = (getWidth() - width) / 2;
                        int right = left + width;

                        if (left < minLeft) {
                            left = minLeft;
                            right = Math.min(maxRight, left + width);
                        } else if (right > maxRight) {
                            right = maxRight;
                            left = Math.max(minLeft, right - width);
                        }

                        int leftMargin = chatAvatarContainer.getLayoutParams() instanceof MarginLayoutParams
                                ? ((MarginLayoutParams) chatAvatarContainer.getLayoutParams()).leftMargin : 0;
                        final float translationX = left
                            - leftMargin
                            - chatAvatarContainer.getLeftPadding()
                            + p + dp(3);
                        chatAvatarContainer.setTranslationX(translationX);
                        chatAvatarContainer.setPivotX(chatAvatarContainer.getMeasuredWidth() / 2f - translationX);

                        leftNormal = left;
                        rightNormal = right;
                        hasNormalBounds = true;
                    } else {
                        int contentLeft = Integer.MAX_VALUE;
                        int contentRight = 0;
                        int offset = (useContainerForTitles && titlesContainer != null) ? (int) titlesContainer.getX() : 0;
                        for (int i = 0; i < 2; i++) {
                            if (titleTextView[i] != null && titleTextView[i].getVisibility() != GONE) {
                                int l = offset + titleTextView[i].getLeft();
                                int textW = titleTextView[i].getTextWidth();
                                int r = l + (textW > 0 ? textW : titleTextView[i].getWidth());
                                if (l < contentLeft) contentLeft = l;
                                if (r > contentRight) contentRight = r;
                            }
                        }
                        if (subtitleTextView != null && subtitleTextView.getVisibility() != GONE) {
                            int l = offset + subtitleTextView.getLeft();
                            int textW = subtitleTextView.getTextWidth();
                            int r = l + (textW > 0 ? textW : subtitleTextView.getWidth());
                            if (l < contentLeft) contentLeft = l;
                            if (r > contentRight) contentRight = r;
                        }
                        if (additionalSubtitleTextView != null && additionalSubtitleTextView.getVisibility() != GONE) {
                            int l = offset + additionalSubtitleTextView.getLeft();
                            int textW = additionalSubtitleTextView.getTextWidth();
                            int r = l + (textW > 0 ? textW : additionalSubtitleTextView.getWidth());
                            if (l < contentLeft) contentLeft = l;
                            if (r > contentRight) contentRight = r;
                        }
                        if (contentRight > contentLeft && contentLeft != Integer.MAX_VALUE) {
                            int hPad = dp(16);
                            leftNormal = Math.max(minLeft, contentLeft - hPad);
                            rightNormal = Math.min(maxRight, contentRight + hPad);
                            hasNormalBounds = true;
                        }
                    }

                    int leftAM = 0;
                    int rightAM = 0;
                    boolean hasAMBounds = false;

                    if (amTitleView != null) {
                        int amTextW = 0;
                        if (amTitleView instanceof org.telegram.ui.Components.AnimatedTextView) {
                            org.telegram.ui.Components.AnimatedTextView atv = (org.telegram.ui.Components.AnimatedTextView) amTitleView;
                            amTextW = (int) Math.ceil(atv.getDrawable().getCurrentWidth());
                            if (amTextW <= 0) {
                                amTextW = atv.width();
                            }
                        } else if (amTitleView instanceof org.telegram.ui.Components.NumberTextView) {
                            amTextW = (int) Math.ceil(((org.telegram.ui.Components.NumberTextView) amTitleView).getTextWidth());
                        } else if (amTitleView instanceof SimpleTextView) {
                            amTextW = ((SimpleTextView) amTitleView).getTextWidth();
                        } else if (amTitleView instanceof android.widget.TextView) {
                            amTextW = (int) Math.ceil(((android.widget.TextView) amTitleView).getPaint().measureText(((android.widget.TextView) amTitleView).getText().toString()));
                        } else {
                            amTextW = amTitleView.getMeasuredWidth();
                        }

                        final int maxCenterWidthAM = Math.max(0, maxRight - minLeft);
                        final int desiredWidthAM = Math.max(dp(54), amTextW + p * 2 + dp(18));
                        final int widthAM = Math.min(maxCenterWidthAM, desiredWidthAM);
                        leftAM = (getWidth() - widthAM) / 2;
                        rightAM = leftAM + widthAM;

                        if (leftAM < minLeft) {
                            leftAM = minLeft;
                            rightAM = Math.min(maxRight, leftAM + widthAM);
                        } else if (rightAM > maxRight) {
                            rightAM = maxRight;
                            leftAM = Math.max(minLeft, rightAM - widthAM);
                        }

                        float pillCenterAM = (leftAM + rightAM) / 2f;
                        float textStartX = pillCenterAM - amTextW / 2f;
                        float minTextStartX = leftAM + p + dp(6);
                        if (textStartX < minTextStartX) {
                            textStartX = minTextStartX;
                        }
                        float amPaddingLeft = amTitleView.getPaddingLeft();
                        float amLeft = amTitleView.getLeft();
                        float amParentTransX = actionMode != null ? actionMode.getTranslationX() : 0;
                        float transX = textStartX - (amParentTransX + amLeft + amPaddingLeft);
                        amTitleView.setTranslationX(transX);

                        hasAMBounds = true;
                    }

                    int centerLeft = 0;
                    int centerRight = 0;
                    boolean shouldDraw = false;

                    if (hasNormalBounds && hasAMBounds) {
                        centerLeft = (int) AndroidUtilities.lerp(leftNormal, leftAM, actionModeFactor);
                        centerRight = (int) AndroidUtilities.lerp(rightNormal, rightAM, actionModeFactor);
                        shouldDraw = true;
                    } else if (hasAMBounds && (actionModeFactor > 0.01f || !hasNormalBounds)) {
                        centerLeft = leftAM;
                        centerRight = rightAM;
                        shouldDraw = true;
                    } else if (hasNormalBounds) {
                        centerLeft = leftNormal;
                        centerRight = rightNormal;
                        shouldDraw = true;
                    }

                    if (searchFieldVisibleAlpha > 0.01f) {
                        int leftSearch = minLeft;
                        int rightSearch = getWidth() - (hasBackButton ? gap : edge);
                        if (shouldDraw) {
                            centerLeft = (int) AndroidUtilities.lerp(centerLeft, leftSearch, searchFieldVisibleAlpha);
                            centerRight = (int) AndroidUtilities.lerp(centerRight, rightSearch, searchFieldVisibleAlpha);
                        } else {
                            centerLeft = leftSearch;
                            centerRight = rightSearch;
                            shouldDraw = true;
                        }
                    }

                    if (shouldDraw && centerRight > centerLeft + dp(20)) {
                        glassDrawable.setRadius(rad);
                        glassDrawable.setBounds(centerLeft, capsuleTop, centerRight, capsuleBottom);
                        glassDrawable.setAlpha((int) (255 * pillAlpha));
                        if (!doNotDrawCenterGlass) {
                            glassDrawable.draw(canvas);
                        }
                    }
                }
            }
        } else {
            if (glassDrawable != null && !glassOnlyBack && drawGlassTitle) {
                float morphProgress = 0f;
                if (xyz.nextalone.nagram.ui.UIStyleEngine.isMaterial3Expressive()) {
                    morphProgress = chatAvatarContainer != null ? chatAvatarContainer.getMorphProgress() : 0f;
                    float rad = AndroidUtilities.lerp(dp(20), dp(11), morphProgress);
                    if (glassModeIsForum) {
                        float radInner = AndroidUtilities.lerp(dp(18.33f), dp(9f), morphProgress);
                        glassDrawable.setRadius(radInner, rad, rad, radInner);
                    } else {
                        glassDrawable.setRadius(rad);
                    }
                }
                if (centerTitleAndGlass && titleTextView[0] != null && titleTextView[0].getVisibility() == View.VISIBLE) {
                    int titleWidth = (int) Math.ceil(titleTextView[0].getTextWidth()) + p * 2 + dp(48);
                    int titleLeft = (getWidth() - titleWidth) / 2 + Math.round(titleTextView[0].getTranslationX());
                    glassDrawable.setBounds(titleLeft, t, titleLeft + titleWidth, b);
                    if (!doNotDrawCenterGlass) {
                        glassDrawable.draw(canvas);
                    }
                } else {
                    final int menuWidthWithPadding = menuWidth + ((hasForcedMenuWidth || hasForcedMenuMinWidth) ? (menuWidth > 0 ? p : 0) : (int) (p * Math.max(animatorHasMenuItems.getFloatValue(), actionModeFactor)));
                    final int rightOffset = lerp(menuWidthWithPadding, Math.max(menuWidthWithPadding, p + s), chatAvatarContainer == null ? 0f : 1f - animatorAvatarContainerHasAvatar.getFloatValue());

                    final int leftDefault = lerp(hasBackButton ? s + p : 0, s + p, chatAvatarContainer == null? 0f : 1f - animatorAvatarContainerHasAvatar.getFloatValue());
                    final int rightDefault = getWidth() - rightOffset;
                    final int widthDefault = rightDefault - leftDefault;
                    final int left, right;
                    if (chatAvatarContainer != null) {
                        final int width = lerp(Math.min(widthDefault, (int) animatorAvatarContainerWidth.getFactor() + p * 2), widthDefault, Math.max(searchFactor, actionModeFactor));
                        left = (rightDefault + leftDefault - width) / 2;
                        right = left + width;

                        final float translationX = left
                            - ((MarginLayoutParams)(chatAvatarContainer.getLayoutParams())).leftMargin
                            - chatAvatarContainer.getLeftPadding()
                            + p + dp(3);
                        chatAvatarContainer.setTranslationX(translationX);
                        chatAvatarContainer.setPivotX((chatAvatarContainer.getMeasuredWidth()) / 2f - translationX );
                    } else {
                        left = leftDefault;
                        right = rightDefault;
                    }

                    int insetX = (int) (morphProgress * dp(1.5f));
                    int insetY = (int) (morphProgress * dp(1.0f));
                    glassDrawable.setBounds(left + insetX, t + insetY, right - insetX, b - insetY);
                    if (!doNotDrawCenterGlass) {
                        glassDrawable.draw(canvas);
                    }
                }
            }
            if (glassDrawableBack != null && hasBackButton) {
                float morphProgress = 0f;
                if (xyz.nextalone.nagram.ui.UIStyleEngine.isMaterial3Expressive()) {
                    morphProgress = glassBackMorphHelper.getProgress();
                    float rad = AndroidUtilities.lerp(dp(20), dp(11), morphProgress);
                    glassDrawableBack.setRadius(rad);
                }
                int insetX = (int) (morphProgress * dp(1.5f));
                int insetY = (int) (morphProgress * dp(1.0f));
                glassDrawableBack.setBounds(0, t + insetY, s + p * 2 - insetX, b - insetY);
                glassDrawableBack.draw(canvas);
            }
            if (glassDrawableMenu != null && menuWidth > 0 && !glassOnlyBack && !doNotDrawGlassMenu && !isMenuPillInOverlay()) {
                float morphProgress = 0f;
                if (xyz.nextalone.nagram.ui.UIStyleEngine.isMaterial3Expressive()) {
                    morphProgress = glassMenuMorphHelper.getProgress();
                    float rad = AndroidUtilities.lerp(dp(20), dp(11), morphProgress);
                    glassDrawableMenu.setRadius(rad);
                }
                int insetX = (int) (morphProgress * dp(1.5f));
                int insetY = (int) (morphProgress * dp(1.0f));
                glassDrawableMenu.setBounds(getWidth() - Math.max(s, menuWidth) - p * 2 + insetX, t + insetY, getWidth(), b - insetY);
                float alphaFactor = hasForcedMenuWidth ? 1f : Math.max(animatorHasMenuItems.getFloatValue(), actionModeFactor);
                glassDrawableMenu.setAlpha((int) (255 * alphaFactor));
                glassDrawableMenu.draw(canvas);
            }
        }

        if (!xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() && blurredBackground && actionBarColor != Color.TRANSPARENT) {
            rectTmp.set(0, 0, getMeasuredWidth(), getMeasuredHeight());
            blurScrimPaint.setColor(actionBarColor);
            if (adaptiveBackground) {
                contentView.drawBlurRect(canvas, getY(), rectTmp, blurScrimPaint, true, 1.0f - adaptive_backgroundFactor());
            } else {
                contentView.drawBlurRect(canvas, getY(), rectTmp, blurScrimPaint, true);
            }
        }

        isAnimationsAllowed = true;
        if (doNotDrawChild) {
            // the back button stays until the header of the next screen comes in over it
            if (backButtonImageView != null && backButtonImageView.getVisibility() == VISIBLE) {
                drawChild(canvas, backButtonImageView, getDrawingTime());
            }
            return;
        }

        super.dispatchDraw(canvas);
    }

    private int customHeaderAlpha = 255;

    public void setGlassCenterAlpha(int alpha) {
        if (customHeaderAlpha != alpha) {
            customHeaderAlpha = alpha;
            invalidate();
        }

        if (glassDrawable != null && glassDrawable.getAlpha() != alpha) {
            glassDrawable.setAlpha(alpha);
            invalidate();
        }
    }

    public void setForceSkipTouches(boolean forceSkipTouches) {
        this.forceSkipTouches = forceSkipTouches;
    }

    public void setDrawBackButton(boolean b) {
        this.drawBackButton = b;
        if (backButtonImageView != null) {
            backButtonImageView.invalidate();
        }
    }

    // NekoX Changes

    private StaticLayout countLayout;

    public class UnreadImageView extends AppCompatImageView {
        public UnreadImageView(Context context) {
            super(context);
        }

        private int unreadCount = 0;
        private RectF rect = new RectF();

        @Override
        public void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (countLayout == null || unreadCount == 0)
                return;

            Paint paint = Theme.dialogs_countPaint;
            String unreadCountString = unreadCount > 99 ? "99+" : Integer.toString(unreadCount);
            int countWidth = Math.max(AndroidUtilities.dp(12), (int) Math.ceil(Theme.dialogs_countTextPaint.measureText(unreadCountString)));
            int countLeft = getMeasuredWidth() - countWidth - AndroidUtilities.dp(20);
            int countTop = 0;

            int x = countLeft - AndroidUtilities.dp(5.5f);
            rect.set(x, countTop, x + countWidth + AndroidUtilities.dp(11), countTop + AndroidUtilities.dp(23));
            canvas.drawRoundRect(rect, 11.5f * AndroidUtilities.density, 11.5f * AndroidUtilities.density, paint);
            canvas.save();
            canvas.translate(countLeft, countTop + AndroidUtilities.dp(4));
            countLayout.draw(canvas);
            canvas.restore();
        }

        public void setUnread(int count) {
            if (count != unreadCount) {
                unreadCount = count;
                String countString = count > 99 ? "99+" : Integer.toString(count);
                int countWidth = count == 0 ? 0 : Math.max(AndroidUtilities.dp(12), (int) Math.ceil(Theme.dialogs_countTextPaint.measureText(countString)));
                countLayout = new StaticLayout(countString, Theme.dialogs_countTextPaint, countWidth, Layout.Alignment.ALIGN_CENTER, 1.0f, 0.0f, false);
                invalidate();
            }
        }
    }

    public void unreadBadgeSetCount(int count) {
        if (backButtonImageView != null && NekoConfig.unreadBadgeOnBackButton.Bool()) {
            backButtonImageView.setUnread(count);
        }
    }

    public void setUseContainerForTitles() {
        this.useContainerForTitles = true;
        if (titlesContainer == null) {
            titlesContainer = new FrameLayout(getContext()) {
                @Override
                protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                    setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.getSize(heightMeasureSpec));
                }

                @Override
                protected void onLayout(boolean changed, int left, int top, int right, int bottom) {

                }
            };
            addView(titlesContainer);
        }
    }

    public FrameLayout getTitlesContainer() {
        return titlesContainer;
    }

    @Override
    public void updateColors() {
        adaptive_updateColor();
        if (glassDrawable != null) {
            glassDrawable.updateColors();
        }
        if (glassDrawableMenu != null) {
            glassDrawableMenu.updateColors();
        }
        if (glassDrawableBack != null) {
            glassDrawableBack.updateColors();
        }
        if (additionalSubTitleOverlayContainer != null) {
            additionalSubTitleOverlayContainer.updateColors();
        }
    }
    @Override
    public void addColorKeys(HashSet<Integer> colors) {
        colors.add(adaptive_lowerColorKey);
        colors.add(adaptive_topColorKey);
    }

    private ActionBarAnimatedSubtitleOverlayContainer additionalSubTitleOverlayContainer;
    public FrameLayout createAdditionalSubTitleOverlayContainer() {
        if (additionalSubTitleOverlayContainer == null) {
            additionalSubTitleOverlayContainer = new ActionBarAnimatedSubtitleOverlayContainer(getContext(), resourcesProvider, ellipsizeSpanAnimator) {
                @Override
                public void onItemChanged(ReplaceAnimator<?> animator) {
                    super.onItemChanged(animator);
                    final float overlayVisibility = getTotalVisibility();
                    if (titlesContainer != null) {
                        titlesContainer.setTranslationY(overlayVisibility * dp(-11));
                    }
                }
            };
            additionalSubTitleOverlayContainer.setClipChildren(false);
            addView(additionalSubTitleOverlayContainer);
        }
        return additionalSubTitleOverlayContainer;
    }
    public FrameLayout getAdditionalSubTitleOverlayContainer() {
        return additionalSubTitleOverlayContainer;
    }

    private boolean adaptiveBackground, adaptiveBackgroundHideTitle;
    // on tablets background stays in its top (gray) state regardless of scroll
    private boolean adaptiveBackgroundStatic;
    private float adaptive_backgroundFactor() {
        return adaptiveBackgroundStatic ? 1.0f : onTopAnimated;
    }
    private int adaptive_topColorKey;
    private int adaptive_lowerColorKey;
    private boolean onTop = true;
    private float onTopAnimated = 1.0f;
    private ValueAnimator adaptive_animator;
    private RecyclerView m3AdaptiveBackgroundList;
    public void setAdaptiveBackground(RecyclerView list) {
        setAdaptiveBackground(list, false, Theme.key_windowBackgroundGray, Theme.key_actionBarDefault);
    }
    public void setAdaptiveBackground(RecyclerView list, boolean hideTitle) {
        setAdaptiveBackground(list, hideTitle, Theme.key_windowBackgroundGray, Theme.key_actionBarDefault);
    }
    public void setAdaptiveBackground(RecyclerView list, boolean hideTitle, final int topColorKey, final int lowerColorKey) {
        if (xyz.nextalone.nagram.ui.UIStyleEngine.isMaterial3Expressive()) {
            setM3LargeFlexible(true);
            int statusBar = occupyStatusBar ? AndroidUtilities.statusBarHeight : 0;
            int targetPaddingTop = statusBar + getCurrentActionBarHeight() + getM3ExpandedExtraHeight();
            if (list.getPaddingTop() < targetPaddingTop) {
                list.setPadding(list.getPaddingLeft(), targetPaddingTop, list.getPaddingRight(), list.getPaddingBottom());
                list.setClipToPadding(false);
            }
            if (m3AdaptiveBackgroundList == list) {
                setM3CollapseProgress(list.canScrollVertically(-1) ? 1.0f : 0.0f);
                return;
            }
            m3AdaptiveBackgroundList = list;
            list.addOnScrollListener(new RecyclerView.OnScrollListener() {
                @Override
                public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                    if (!m3LargeFlexible) return;
                    int maxScroll = getM3ExpandedExtraHeight();
                    RecyclerView.LayoutManager lm = recyclerView.getLayoutManager();
                    if (lm instanceof LinearLayoutManager) {
                        LinearLayoutManager llm = (LinearLayoutManager) lm;
                        int firstPos = llm.findFirstVisibleItemPosition();
                        if (firstPos == 0) {
                            View firstChild = llm.findViewByPosition(0);
                            if (firstChild != null) {
                                int atRest = recyclerView.getPaddingTop();
                                int scrolled = atRest - firstChild.getTop();
                                float progress = Math.max(0.0f, Math.min(1.0f, (float) scrolled / (float) maxScroll));
                                setM3CollapseProgress(progress);
                                return;
                            }
                        } else if (firstPos > 0) {
                            setM3CollapseProgress(1.0f);
                            return;
                        }
                    }
                    if (!recyclerView.canScrollVertically(-1)) {
                        setM3CollapseProgress(0.0f);
                    } else {
                        setM3CollapseProgress(1.0f);
                    }
                }
            });
            setM3CollapseProgress(list.canScrollVertically(-1) ? 1.0f : 0.0f);
            return;
        }
        if (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass()) {
            this.adaptive_topColorKey = topColorKey;
            this.adaptive_lowerColorKey = lowerColorKey;
            applyIosLiquidGlassTopBar();
            this.adaptiveBackgroundHideTitle = hideTitle;
            if (hideTitle) {
                final Runnable checkScroll = () -> {
                    final boolean onTop = !list.canScrollVertically(-1);
                    if (ActionBar.this.onTop == onTop) return;
                    if (adaptive_animator != null)
                        adaptive_animator.cancel();
                    adaptive_animator = ValueAnimator.ofFloat(onTopAnimated, (ActionBar.this.onTop = onTop) ? 1.0f : 0.0f);
                    adaptive_animator.addUpdateListener(anm -> {
                        onTopAnimated = (float) anm.getAnimatedValue();
                        adaptive_updateTitleAlpha();
                    });
                    adaptive_animator.addListener(new AnimatorListenerAdapter() {
                        @Override
                        public void onAnimationEnd(Animator animation) {
                            onTopAnimated = onTop ? 1.0f : 0.0f;
                            adaptive_updateTitleAlpha();
                        }
                    });
                    adaptive_animator.setDuration(320);
                    adaptive_animator.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
                    adaptive_animator.start();
                };
                list.addOnScrollListener(new RecyclerView.OnScrollListener() {
                    @Override
                    public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                        checkScroll.run();
                    }
                });
                this.onTopAnimated = (this.onTop = !list.canScrollVertically(-1)) ? 1 : 0;
                adaptive_updateTitleAlpha();
            }
            return;
        }
        this.adaptive_topColorKey = topColorKey;
        this.adaptive_lowerColorKey = lowerColorKey;
        this.adaptiveBackgroundStatic = AndroidUtilities.isTablet();
        final Runnable checkScroll = () -> {
            final boolean onTop = !list.canScrollVertically(-1);
            if (ActionBar.this.onTop == onTop) return;
            if (adaptive_animator != null)
                adaptive_animator.cancel();
            adaptive_animator = ValueAnimator.ofFloat(onTopAnimated, (ActionBar.this.onTop = onTop) ? 1.0f : 0.0f);
            adaptive_animator.addUpdateListener(anm -> {
                onTopAnimated = (float) anm.getAnimatedValue();
                adaptive_updateColor();
            });
            adaptive_animator.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    onTopAnimated = onTop ? 1.0f : 0.0f;
                    adaptive_updateColor();
                }
            });
            adaptive_animator.setDuration(320);
            adaptive_animator.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
            adaptive_animator.start();
        };
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                checkScroll.run();
            }
        });
        this.adaptiveBackgroundHideTitle = hideTitle;
        if (this.adaptiveBackground) {
            checkScroll.run();
        } else {
            this.adaptiveBackground = true;
            this.onTopAnimated = (this.onTop = !list.canScrollVertically(-1)) ? 1 : 0;
            adaptive_updateColor();
        }
    }

    public void setAdaptiveBackground(SectionsScrollView list) {
        setAdaptiveBackground(list, Theme.key_windowBackgroundGray, Theme.key_actionBarDefault);
    }
    public void setAdaptiveBackground(SectionsScrollView list, final int topColorKey, final int lowerColorKey) {
        if (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass()) {
            this.adaptive_topColorKey = topColorKey;
            this.adaptive_lowerColorKey = lowerColorKey;
            applyIosLiquidGlassTopBar();
            return;
        }
        this.adaptive_topColorKey = topColorKey;
        this.adaptive_lowerColorKey = lowerColorKey;
        this.adaptiveBackgroundStatic = AndroidUtilities.isTablet();
        adaptive_updateColor();
        final Runnable checkScroll = () -> {
            final boolean onTop = !list.canScrollVertically(-1);
            if (ActionBar.this.onTop == onTop) return;
            if (adaptive_animator != null)
                adaptive_animator.cancel();
            adaptive_animator = ValueAnimator.ofFloat(onTopAnimated, (ActionBar.this.onTop = onTop) ? 1.0f : 0.0f);
            adaptive_animator.addUpdateListener(anm -> {
                onTopAnimated = (float) anm.getAnimatedValue();
                adaptive_updateColor();
            });
            adaptive_animator.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    onTopAnimated = onTop ? 1.0f : 0.0f;
                    adaptive_updateColor();
                }
            });
            adaptive_animator.setDuration(320);
            adaptive_animator.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
            adaptive_animator.start();
        };
        list.onScroll(checkScroll);
        if (this.adaptiveBackground) {
            checkScroll.run();
        } else {
            this.adaptiveBackground = true;
            this.onTopAnimated = (this.onTop = !list.canScrollVertically(-1)) ? 1 : 0;
            adaptive_updateColor();
        }
    }

    public void applyIosLiquidGlassTopBar() {
        if (!glassMode) {
            BlurredBackgroundDrawableViewFactory factory;
            if (parentFragment != null && parentFragment.getGlassSource() != null) {
                factory = new BlurredBackgroundDrawableViewFactory(parentFragment.getGlassSource());
                if (parentFragment.getFragmentView() instanceof ViewGroup) {
                    factory.setSourceRootView(new ViewPositionWatcher((ViewGroup) parentFragment.getFragmentView()), (ViewGroup) parentFragment.getFragmentView());
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                GlassSourceColor sourceColor = new GlassSourceColor();
                sourceColor.setColor(getThemedColor(adaptive_topColorKey != 0 && adaptive_topColorKey != -1 ? adaptive_topColorKey : Theme.key_windowBackgroundGray));
                GlassSourceRenderNode renderNodeSource = new GlassSourceRenderNode(sourceColor);
                renderNodeSource.setUnderSource(sourceColor);
                factory = new BlurredBackgroundDrawableViewFactory(renderNodeSource);
            } else {
                GlassSourceColor sourceColor = new GlassSourceColor();
                sourceColor.setColor(getThemedColor(adaptive_topColorKey != 0 && adaptive_topColorKey != -1 ? adaptive_topColorKey : Theme.key_windowBackgroundGray));
                factory = new BlurredBackgroundDrawableViewFactory(sourceColor);
            }
            factory.setLiquidGlassEffectAllowed(true);
            setupGlass(factory, BlurredBackgroundProviderImpl.topPanelChatActivity(resourcesProvider));
        }
        setBackground(null);
        setCastShadows(false);

        int textColor = getThemedColor(Theme.key_windowBackgroundWhiteBlackText);
        int subtitleColor = getThemedColor(Theme.key_windowBackgroundWhiteGrayText2);
        int selectorColor = getThemedColor(Theme.key_listSelector);

        setTitleColor(textColor);
        setSubtitleColor(subtitleColor);
        setItemsColor(textColor, false);
        setItemsBackgroundColor(selectorColor, false);
        setItemsColor(textColor, true);
        setItemsBackgroundColor(selectorColor, true);

        if (backButtonImageView != null) {
            backButtonImageView.setTranslationX(0);
            backButtonImageView.setPadding(0, 0, 0, 0);
            backButtonImageView.setColorFilter(new PorterDuffColorFilter(textColor, PorterDuff.Mode.SRC_IN));
            updateBackButtonBackground();
        }

        if (menu != null) {
            menu.setTranslationX(0);
            menu.setGlassMode(true);
            menu.updateItemsColor();
            menu.updateItemsBackgroundColor();
        }
        if (actionMode != null) {
            actionMode.setTranslationX(0);
            actionMode.setGlassMode(true);
            final int rightPad = xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass() ? dp(12) : 0;
            actionMode.setPadding(0, occupyStatusBar ? AndroidUtilities.statusBarHeight : 0, rightPad, 0);
            actionMode.updateItemsColor();
            actionMode.updateItemsBackgroundColor();
        }

        checkMenuItemsWidth();
        requestLayout();
        invalidate();
    }

    private void adaptive_updateTitleAlpha() {
        float titleAlpha = 1.0f - onTopAnimated;
        if (titlesContainer != null) {
            titlesContainer.setAlpha(titleAlpha);
        }
        if (titleTextView[0] != null) {
            titleTextView[0].setAlpha(titleAlpha);
        }
        if (titleTextView[1] != null) {
            titleTextView[1].setAlpha(titleAlpha);
        }
        if (subtitleTextView != null) {
            subtitleTextView.setAlpha(titleAlpha);
        }
        invalidate();
    }

    private void adaptive_updateColor() {
        if (!adaptiveBackground || m3LargeFlexible) return;
        if (adaptiveBackgroundHideTitle) {
            adaptive_updateTitleAlpha();
        }

        final float factor = adaptive_backgroundFactor();
        int lowerColor = adaptive_lowerColorKey == -1 ? 0 : Theme.getColor(adaptive_lowerColorKey, resourcesProvider);
        int topColor = adaptive_topColorKey == -1 ? 0 : Theme.getColor(adaptive_topColorKey, resourcesProvider);

        if (topColor == 0) {
            topColor = ColorUtils.setAlphaComponent(lowerColor, 0);
        }
        if (lowerColor == 0) {
            lowerColor = ColorUtils.setAlphaComponent(topColor, 0);
        }

        setBackgroundColor(ColorUtils.blendARGB(lowerColor, topColor, factor));
        setShadowAlpha((int) ((1.0f - factor) * 0xFF));
        if (blurredBackground) {
            invalidate();
        }
    }

    private boolean isCentered() {
        return isCenterTitle || (NaConfig.INSTANCE.getCenterActionBarTitle().Bool() && NaConfig.INSTANCE.getCenterActionBarTitleType().Int() != 3);
    }

    // --- Spring Animation ---
    public void onDrawCrossfadeBackground(Canvas canvas) {
        if (xyz.nextalone.nagram.ui.UIStyleEngine.isIosLiquidGlass()) {
            return;
        }
        if (blurredBackground && actionBarColor != Color.TRANSPARENT) {
            rectTmp.set(0, 0, getMeasuredWidth(), getMeasuredHeight());
            blurScrimPaint.setColor(actionBarColor);
            contentView.drawBlurRect(canvas, getY(), rectTmp, blurScrimPaint, true);
        } else {
            Drawable drawable = getBackground();
            if (drawable != null) {
                drawable.setBounds(0, 0, getWidth(), getHeight());
                drawable.draw(canvas);
            }
        }
    }

    public int getItemsColor() {
        return itemsColor;
    }
    // --- Spring Animation ---
}
