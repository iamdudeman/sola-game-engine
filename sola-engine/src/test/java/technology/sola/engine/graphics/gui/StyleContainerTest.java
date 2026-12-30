package technology.sola.engine.graphics.gui;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import technology.sola.engine.graphics.Color;
import technology.sola.engine.graphics.gui.elements.TextGuiElement;
import technology.sola.engine.graphics.gui.style.BaseStyles;
import technology.sola.engine.graphics.gui.style.ConditionalStyle;
import technology.sola.engine.graphics.gui.style.StyleContainer;
import technology.sola.engine.graphics.gui.elements.TextStyles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StyleContainerTest {
  @Test
  void test() {
    var guiElement = Mockito.mock(TextGuiElement.class);
    // attached so invalidate evaluates conditions instead of taking the detached path
    Mockito.when(guiElement.isAttached()).thenReturn(true);
    var styleContainer = new StyleContainer<>(guiElement);

    styleContainer.setStyles(
      List.of(
        ConditionalStyle.always(new TextStyles.Builder<>().setBackgroundColor(Color.WHITE).build()),
        ConditionalStyle.always(new TextStyles.Builder<>().setTextColor(Color.RED).build()),
        ConditionalStyle.always(new TextStyles.Builder<>().setTextColor(Color.BLUE).setBackgroundColor(Color.BLACK).build())
      )
    );

    assertEquals(Color.BLACK, styleContainer.getPropertyValue(TextStyles::background).color());
    assertEquals(Color.BLUE, styleContainer.getPropertyValue(TextStyles::textColor));

    styleContainer.setStyles(
      List.of(
        ConditionalStyle.always(new TextStyles.Builder<>().setBackgroundColor(Color.WHITE).build()),
        ConditionalStyle.always(new TextStyles.Builder<>().setTextColor(Color.RED).build()),
        ConditionalStyle.hover(new TextStyles.Builder<>().setTextColor(Color.WHITE).build())
      )
    );

    Mockito.when(guiElement.isHovered()).thenReturn(false);
    assertEquals(Color.WHITE, styleContainer.getPropertyValue(TextStyles::background).color());
    assertEquals(Color.RED, styleContainer.getPropertyValue(TextStyles::textColor));

    Mockito.when(guiElement.isHovered()).thenReturn(true);
    styleContainer.invalidate();
    assertEquals(Color.WHITE, styleContainer.getPropertyValue(TextStyles::background).color());
    assertEquals(Color.WHITE, styleContainer.getPropertyValue(TextStyles::textColor));
  }

  @Test
  void addRemove() {
    var guiElement = Mockito.mock(TextGuiElement.class);
    var styleContainer = new StyleContainer<>(guiElement);

    styleContainer.setStyles(
      List.of(
        ConditionalStyle.always(new TextStyles.Builder<>().setBackgroundColor(Color.WHITE).build())
      )
    );

    var newStyle = ConditionalStyle.always(new TextStyles.Builder<>().setBackgroundColor(Color.BLACK).build());
    styleContainer.addStyle(newStyle);
    styleContainer.addStyle(newStyle);
    assertEquals(Color.BLACK, styleContainer.getPropertyValue(BaseStyles::background).color());

    styleContainer.removeStyle(newStyle);
    assertEquals(Color.WHITE, styleContainer.getPropertyValue(BaseStyles::background).color());
  }

  @Test
  void removeStyle_shouldResetConditionFlags() {
    var guiElement = Mockito.mock(TextGuiElement.class);
    var styleContainer = new StyleContainer<>(guiElement);
    var hoverStyle = ConditionalStyle.hover(new TextStyles.Builder<>().build());
    var activeStyle = ConditionalStyle.active(new TextStyles.Builder<>().build());

    styleContainer.addStyles(List.of(hoverStyle, activeStyle));
    assertTrue(styleContainer.hasHoverCondition());
    assertTrue(styleContainer.hasActiveCondition());

    styleContainer.removeStyle(hoverStyle);
    assertFalse(styleContainer.hasHoverCondition());
    assertTrue(styleContainer.hasActiveCondition());

    styleContainer.removeStyle(activeStyle);
    assertFalse(styleContainer.hasActiveCondition());
  }
}
