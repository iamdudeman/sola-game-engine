package technology.sola.engine.graphics.gui.style;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.function.Function;

/**
 * StyleProperty identifies a property of a {@link BaseStyles} class so that its computed value can be cached by
 * {@link StyleContainer}. Instances are compared by identity, so they should be stored in {@code static final} fields.
 *
 * @param <Style> the {@link BaseStyles} type the property belongs to
 * @param <R>     the type of the property's value
 */
@NullMarked
public final class StyleProperty<Style extends BaseStyles, R> implements Function<Style, @Nullable R> {
  private final Function<Style, @Nullable R> getter;

  /**
   * Creates a StyleProperty instance.
   *
   * @param getter the method that gets the property's value from a style
   */
  public StyleProperty(Function<Style, @Nullable R> getter) {
    this.getter = getter;
  }

  @Override
  @Nullable
  public R apply(Style style) {
    return getter.apply(style);
  }
}
