package technology.sola.engine.graphics.gui.style;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import technology.sola.engine.graphics.gui.GuiElement;
import technology.sola.engine.graphics.gui.style.property.MergeableProperty;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * StyleContainer is a container for {@link ConditionalStyle}s that apply to a {@link GuiElement}.
 *
 * @param <Style> the {@link BaseStyles} type
 */
@NullMarked
public class StyleContainer<Style extends BaseStyles> {
  private final Map<StyleProperty<?, ?>, ComputedValue> computedCache = new HashMap<>();
  private final GuiElement<Style, ?> guiElement;
  private List<ConditionalStyle<Style>> conditionalStyles;
  private boolean[] conditionsArray;
  private boolean hasHoverCondition = false;
  private boolean hasActiveCondition = false;
  private boolean areConditionsStale = false;

  /**
   * Creates a StyleContainer instance for a {@link GuiElement}.
   *
   * @param guiElement the gui element
   */
  public StyleContainer(GuiElement<Style, ?> guiElement) {
    this.guiElement = guiElement;
    conditionalStyles = new ArrayList<>();
    conditionsArray = new boolean[0];
  }

  /**
   * Invalidates the cached condition evaluations if a change has happened.
   */
  public void invalidate() {
    // Conditions may depend on the GuiDocument (such as focus), so they cannot be evaluated while detached. Clear the
    // cache so styles are recomputed and force a resync of the conditions on the next attached invalidation.
    if (!guiElement.isAttached()) {
      areConditionsStale = true;
      computedCache.clear();
      guiElement.invalidateLayout();
      return;
    }

    boolean hasChanged = areConditionsStale;

    areConditionsStale = false;

    for (int i = 0; i < this.conditionalStyles.size(); i++) {
      boolean result = conditionalStyles.get(i).condition().apply(guiElement);

      if (conditionsArray[i] != result) {
        conditionsArray[i] = result;
        hasChanged = true;
      }
    }

    if (hasChanged) {
      computedCache.clear();
      // todo keep an eye on this for if this is a performance issue
      guiElement.invalidateLayout();
    }
  }

  /**
   * Replaces the current internal {@link List} of {@link ConditionalStyle}s with a new one.
   *
   * @param styles the new list of styles
   */
  public final void setStyles(List<ConditionalStyle<Style>> styles) {
    this.conditionalStyles = styles;
    conditionsArray = new boolean[styles.size()];
    // conditionsArray has not been evaluated for the new styles yet, so force a resync on the next invalidation
    areConditionsStale = true;
    computedCache.clear();
    recalculateConditions();
    guiElement.invalidateLayout();
  }

  /**
   * Appends another {@link ConditionalStyle} to the current list of styles.
   *
   * @param style the new style to add
   */
  public void addStyle(ConditionalStyle<Style> style) {
    List<ConditionalStyle<Style>> combined = new ArrayList<>(conditionalStyles);

    combined.add(style);
    setStyles(combined);
  }

  /**
   * Appends a {@link List} of {@link ConditionalStyle}s to the current list of styles.
   *
   * @param styles the styles to add
   */
  public void addStyles(List<ConditionalStyle<Style>> styles) {
    addStyles(styles, false);
  }

  /**
   * Appends or prepends a {@link List} of {@link ConditionalStyle}s to the current list of styles.
   *
   * @param styles  the styles to add
   * @param prepend whether to prepend the styles or not
   */
  public void addStyles(List<ConditionalStyle<Style>> styles, boolean prepend) {
    var firstList = prepend ? styles : conditionalStyles;
    var secondList = prepend ? conditionalStyles : styles;

    List<ConditionalStyle<Style>> combined = new ArrayList<>(firstList);

    combined.addAll(secondList);
    setStyles(combined);
  }

  /**
   * Removes all instances of {@link ConditionalStyle} from the current list of styles.
   *
   * @param style the style to remove
   */
  public void removeStyle(ConditionalStyle<Style> style) {
    List<ConditionalStyle<Style>> reduced = conditionalStyles.stream()
      .filter(existing -> !existing.equals(style))
      .toList();

    setStyles(reduced);
  }

  /**
   * Gets the computed property value based on the {@link ConditionalStyle}s currently applied to the {@link GuiElement}.
   * If no value is present in any of the styles then null is returned.
   *
   * @param propertySupplier the {@link StyleProperty} (ex. {@link BaseStyles#VISIBILITY}) to get the value of
   * @param <R>              the return value type
   * @return the calculated style or null
   * @see StyleContainer#getPropertyValue(Function, Object)
   */
  public <R> @Nullable R getPropertyValue(Function<? super Style, @Nullable R> propertySupplier) {
    return getPropertyValue(propertySupplier, null);
  }

  /**
   * Gets the computed property value based on the {@link ConditionalStyle}s currently applied to the {@link GuiElement}.
   * If no value is present in any of the styles then the default value is returned. {@link MergeableProperty} values
   * defined in multiple styles (and the default value) will be merged based on their
   * {@link MergeableProperty#mergeWith(MergeableProperty)} definition.
   * <p>
   * Computed values are only cached for {@link StyleProperty} instances. Any other function, such as a method reference,
   * is recalculated every time since it is not guaranteed to be the same instance for each evaluation.
   *
   * @param propertySupplier the {@link StyleProperty} (ex. {@link BaseStyles#VISIBILITY}) to get the value of
   * @param defaultValue     the default value to return if no style provides a value
   * @param <R>              the return value type
   * @return the calculated style or default value
   */
  @SuppressWarnings("unchecked")
  public <R> @Nullable R getPropertyValue(Function<? super Style, @Nullable R> propertySupplier, @Nullable R defaultValue) {
    if (!(propertySupplier instanceof StyleProperty<?, ?> styleProperty)) {
      return merge(defaultValue, computeValue(propertySupplier));
    }

    ComputedValue computedValue = computedCache.get(styleProperty);

    if (computedValue == null) {
      computedValue = new ComputedValue(computeValue(propertySupplier));
      computedCache.put(styleProperty, computedValue);
    }

    return (R) computedValue.withDefault(defaultValue);
  }

  /**
   * @return true if any of the styles contain a {@link GuiElement#isHovered()} condition
   */
  public boolean hasHoverCondition() {
    return hasHoverCondition;
  }

  /**
   * @return true if any of the styles contain a {@link GuiElement#isActive()} condition
   */
  public boolean hasActiveCondition() {
    return hasActiveCondition;
  }

  private void recalculateConditions() {
    hasHoverCondition = false;
    hasActiveCondition = false;

    for (var conditionalStyle : conditionalStyles) {
      if (conditionalStyle.isHoverStyle()) {
        hasHoverCondition = true;
      }
      if (conditionalStyle.isActiveStyle()) {
        hasActiveCondition = true;
      }
    }
  }

  private <R> @Nullable R computeValue(Function<? super Style, @Nullable R> propertySupplier) {
    R value = null;

    for (var conditionalStyle : conditionalStyles) {
      if (conditionalStyle.condition().apply(guiElement)) {
        value = merge(value, propertySupplier.apply(conditionalStyle.style()));
      }
    }

    return value;
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static <R> @Nullable R merge(@Nullable R base, @Nullable R override) {
    if (override == null) {
      return base;
    }

    if (base instanceof MergeableProperty mergeableBase) {
      return (R) mergeableBase.mergeWith((MergeableProperty) override);
    }

    return override;
  }

  /**
   * The same property can be requested with different default values, so the value from the styles is stored separately
   * from the result of applying the most recent default value.
   */
  private static class ComputedValue {
    @Nullable
    private final Object styleValue;
    @Nullable
    private Object defaultValue;
    @Nullable
    private Object result;

    ComputedValue(@Nullable Object styleValue) {
      this.styleValue = styleValue;
      this.result = styleValue;
    }

    @Nullable
    Object withDefault(@Nullable Object defaultValue) {
      if (this.defaultValue != defaultValue) {
        this.defaultValue = defaultValue;
        result = merge(defaultValue, styleValue);
      }

      return result;
    }
  }
}
