package technology.sola.engine.graphics.gui;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import technology.sola.engine.assets.AssetLoaderProvider;
import technology.sola.engine.core.SolaPlatform;
import technology.sola.engine.graphics.gui.elements.SectionGuiElement;
import technology.sola.engine.graphics.gui.elements.TextGuiElement;
import technology.sola.engine.graphics.gui.elements.input.ButtonGuiElement;
import technology.sola.engine.graphics.gui.event.GuiMouseEvent;
import technology.sola.engine.graphics.gui.event.GuiTouchEvent;
import technology.sola.engine.graphics.gui.style.BaseStyles;
import technology.sola.engine.graphics.gui.style.ConditionalStyle;
import technology.sola.engine.graphics.gui.style.property.MainAxisChildren;
import technology.sola.engine.graphics.gui.style.property.Visibility;
import technology.sola.engine.graphics.renderer.Renderer;
import technology.sola.engine.input.*;
import technology.sola.logging.JavaSolaLoggerFactory;
import technology.sola.logging.SolaLogLevel;
import technology.sola.logging.SolaLogger;

import static org.junit.jupiter.api.Assertions.*;

@NullMarked
class GuiElementTest {
  private GuiDocument guiDocument;

  @BeforeAll
  static void configureLogger() {
    // SolaPlatform has a static logger that must be configured before it can be mocked
    SolaLogger.configure(SolaLogLevel.OFF, new JavaSolaLoggerFactory());
  }

  @BeforeEach
  void setup() {
    var platform = Mockito.mock(SolaPlatform.class);
    var renderer = Mockito.mock(Renderer.class);

    Mockito.when(renderer.getWidth()).thenReturn(200);
    Mockito.when(renderer.getHeight()).thenReturn(200);
    Mockito.when(platform.getRenderer()).thenReturn(renderer);

    guiDocument = new GuiDocument(platform, Mockito.mock(AssetLoaderProvider.class), Mockito.mock(MouseInput.class));
  }

  @Nested
  class whenChildrenChangeDuringEvent {
    private final SectionGuiElement section = new SectionGuiElement();
    private final ButtonGuiElement first = button();
    private final ButtonGuiElement second = button();
    private final ButtonGuiElement third = button();

    @BeforeEach
    void setup() {
      section.appendChildren(first, second, third);
      guiDocument.setRootElement(section);
      guiDocument.update();
    }

    @Test
    void mouseReleased_clearChildren_shouldNotThrow() {
      first.setOnAction(section::clearChildren);

      guiDocument.root.onMousePressed(mouseEvent());
      guiDocument.root.onMouseReleased(mouseEvent());

      assertEquals(0, section.getChildCount());
    }

    @Test
    void mousePressed_removeSelf_shouldNotThrow() {
      first.events().mousePressed().on(event -> section.removeChild(first));

      guiDocument.root.onMousePressed(mouseEvent());

      assertEquals(2, section.getChildCount());
    }

    @Test
    void mouseMoved_appendChild_shouldNotThrow() {
      first.events().mouseMoved().on(event -> section.appendChildren(button()));

      guiDocument.root.onMouseMoved(mouseEvent());

      assertEquals(4, section.getChildCount());
    }

    @Test
    void touch_clearChildren_shouldNotThrow() {
      first.setOnAction(section::clearChildren);

      guiDocument.root.onTouch(touchEvent(TouchPhase.BEGAN));
      guiDocument.root.onTouch(touchEvent(TouchPhase.ENDED));

      assertEquals(0, section.getChildCount());
    }

    @Test
    void removedSibling_shouldNotReceiveEvent() {
      var secondEventCount = new int[]{0};

      // overlap with first so that it would also be pressed
      ((GuiElement<?, ?>) second).setBounds(first.getBounds());
      second.events().mousePressed().on(event -> secondEventCount[0]++);
      first.events().mousePressed().on(event -> section.removeChild(second));

      guiDocument.root.onMousePressed(mouseEvent());

      assertEquals(0, secondEventCount[0]);
    }
  }

  @Nested
  class whenDetached {
    @Test
    void focusMethods_shouldNotThrow() {
      var element = new ButtonGuiElement();

      assertFalse(element.isFocussed());
      assertFalse(element.isActive());
      assertDoesNotThrow(element::requestFocus);
      assertDoesNotThrow(() -> new SectionGuiElement().appendChildren(element).requestFocus());
    }

    @Test
    void focusStyle_shouldOnlyApplyOnceFocussed() {
      var element = new ButtonGuiElement()
        .addStyle(ConditionalStyle.focus(new BaseStyles.Builder<>().setGap(5).build()));

      assertTrue(element.isVisible());
      assertNull(element.styles().getPropertyValue(BaseStyles::gap));

      guiDocument.setRootElement(element);

      assertTrue(element.isFocussed());
      assertEquals(5, element.styles().getPropertyValue(BaseStyles::gap));
    }
  }

  @Nested
  class whenVisibilityNone {
    @Test
    void update_withNestedChildren_shouldNotLeaveLayoutChanged() {
      var hidden = new SectionGuiElement()
        .addStyle(visibilityNone())
        .appendChildren(new SectionGuiElement().appendChildren(new ButtonGuiElement()));

      guiDocument.setRootElement(new SectionGuiElement().appendChildren(hidden));
      assertTrue(guiDocument.root.isLayoutChanged());

      guiDocument.update();

      assertFalse(guiDocument.root.isLayoutChanged());
    }

    @Test
    void update_whenShownAgain_shouldLayoutNestedChildren() {
      var nested = button();
      var hidden = new SectionGuiElement().addStyle(visibilityNone()).appendChildren(nested);

      guiDocument.setRootElement(new SectionGuiElement().appendChildren(hidden));
      guiDocument.update();
      hidden.addStyle(new BaseStyles.Builder<>().setVisibility(Visibility.VISIBLE).build());
      guiDocument.update();

      assertEquals(new GuiElementBounds(0, 0, 20, 20), nested.getBounds());
    }

    @Test
    void fixedSizeParent_shouldNotCountGapForHiddenChild() {
      var button = button();
      var parent = new SectionGuiElement()
        .addStyle(new BaseStyles.Builder<>().setWidth(100).setHeight(100).setGap(10).setMainAxisChildren(MainAxisChildren.END).build())
        .appendChildren(button, new ButtonGuiElement().addStyle(visibilityNone()));

      guiDocument.setRootElement(parent);
      guiDocument.update();

      assertEquals(80, button.getBounds().y());
    }

    @Test
    void autoSizeParent_shouldMatchSizeWithoutHiddenChild() {
      var withoutHidden = new SectionGuiElement().addStyle(gap()).appendChildren(button());
      var withHidden = new SectionGuiElement().addStyle(gap())
        .appendChildren(button(), new ButtonGuiElement().addStyle(visibilityNone()));

      guiDocument.setRootElement(new SectionGuiElement().appendChildren(withoutHidden, withHidden));
      guiDocument.update();

      assertEquals(withoutHidden.getBounds().height(), withHidden.getBounds().height());
    }

    private BaseStyles gap() {
      return new BaseStyles.Builder<>().setGap(10).build();
    }

    private BaseStyles visibilityNone() {
      return new BaseStyles.Builder<>().setVisibility(Visibility.NONE).build();
    }
  }

  @Test
  void childrenIterator_shouldBeReadOnly() {
    var iterator = new SectionGuiElement().appendChildren(new ButtonGuiElement()).childrenIterator();

    iterator.next();

    assertThrows(UnsupportedOperationException.class, iterator::remove);
  }

  @Test
  void findElementById_whenDifferentType_shouldReturnNull() {
    var section = new SectionGuiElement().appendChildren(new ButtonGuiElement().setId("test"));

    assertNull(section.findElementById("test", TextGuiElement.class));
    assertNotNull(section.findElementById("test", ButtonGuiElement.class));
  }

  private static ButtonGuiElement button() {
    return new ButtonGuiElement().addStyle(new BaseStyles.Builder<>().setWidth(20).setHeight(20).build());
  }

  private static GuiMouseEvent mouseEvent() {
    return new GuiMouseEvent(new MouseEvent(MouseButton.PRIMARY, 5, 5));
  }

  private static GuiTouchEvent touchEvent(TouchPhase phase) {
    return new GuiTouchEvent(new TouchEvent(new Touch(5, 5, phase, 0)));
  }
}
