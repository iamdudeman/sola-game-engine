package technology.sola.engine.graphics.gui.style;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.Test;
import technology.sola.engine.graphics.gui.style.property.Padding;

import static org.junit.jupiter.api.Assertions.assertEquals;

@NullMarked
class BaseStylesTest {
  @Test
  void setPaddingVertical_shouldNotChangeLeftAndRight() {
    var styles = new BaseStyles.Builder<>()
      .setPaddingLeft(1)
      .setPaddingRight(9)
      .setPaddingVertical(2)
      .build();

    assertEquals(new Padding(2, 9, 2, 1), styles.padding());
  }

  @Test
  void setPaddingHorizontal_shouldNotChangeTopAndBottom() {
    var styles = new BaseStyles.Builder<>()
      .setPaddingTop(1)
      .setPaddingBottom(9)
      .setPaddingHorizontal(2)
      .build();

    assertEquals(new Padding(1, 2, 9, 2), styles.padding());
  }
}
