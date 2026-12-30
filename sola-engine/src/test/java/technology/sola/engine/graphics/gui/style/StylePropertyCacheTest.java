package technology.sola.engine.graphics.gui.style;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.Test;
import technology.sola.engine.graphics.gui.elements.SectionGuiElement;
import technology.sola.engine.graphics.gui.style.property.Padding;
import technology.sola.engine.graphics.gui.style.property.StyleValue;

import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

@NullMarked
class StylePropertyCacheTest {
  private final StyleContainer<BaseStyles> styles = new SectionGuiElement().styles();

  @Test
  void styleProperty_shouldOnlyComputeOncePerStyleChange() {
    var computeCount = new int[]{0};
    var property = new StyleProperty<BaseStyles, Integer>(style -> {
      computeCount[0]++;
      return style.gap();
    });

    styles.addStyle(gap(1));
    assertEquals(1, styles.getPropertyValue(property));
    assertEquals(1, styles.getPropertyValue(property, 5));
    assertEquals(1, computeCount[0]);

    styles.addStyle(gap(2));
    assertEquals(2, styles.getPropertyValue(property));
    // one time for each of the two styles
    assertEquals(3, computeCount[0]);
  }

  @Test
  void otherFunctions_shouldNotBeCached() {
    // TeaVM creates a new instance each time a method reference is evaluated, so caching them would leak memory
    var computeCount = new int[]{0};
    Function<BaseStyles, Integer> function = style -> {
      computeCount[0]++;
      return style.gap();
    };

    styles.addStyle(gap(1));

    assertEquals(1, styles.getPropertyValue(function));
    assertEquals(1, styles.getPropertyValue(function));
    assertEquals(2, computeCount[0]);
  }

  @Test
  void differentDefaults_shouldNotAffectEachOther() {
    assertEquals(StyleValue.FULL, styles.getPropertyValue(BaseStyles.WIDTH, StyleValue.FULL));
    assertNull(styles.getPropertyValue(BaseStyles.WIDTH));
    assertEquals(StyleValue.FULL, styles.getPropertyValue(BaseStyles.WIDTH, StyleValue.FULL));
  }

  @Test
  void mergeableProperty_shouldMergeStylesAndDefault() {
    styles.addStyle(ConditionalStyle.always(new BaseStyles.Builder<>().setPaddingLeft(1).setPaddingTop(2).build()));
    styles.addStyle(ConditionalStyle.always(new BaseStyles.Builder<>().setPaddingLeft(3).build()));

    var expected = new Padding(2, 0, 0, 3);

    assertEquals(expected, styles.getPropertyValue(BaseStyles.PADDING, Padding.NONE));
    assertSame(
      styles.getPropertyValue(BaseStyles.PADDING, Padding.NONE),
      styles.getPropertyValue(BaseStyles.PADDING, Padding.NONE)
    );
    assertEquals(expected, styles.getPropertyValue(BaseStyles::padding, Padding.NONE));
    assertEquals(new Padding(2, null, null, 3), styles.getPropertyValue(BaseStyles.PADDING));
  }

  private static ConditionalStyle<BaseStyles> gap(int gap) {
    return ConditionalStyle.always(new BaseStyles.Builder<>().setGap(gap).build());
  }
}
