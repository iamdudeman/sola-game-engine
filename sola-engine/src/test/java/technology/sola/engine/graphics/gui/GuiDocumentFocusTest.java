package technology.sola.engine.graphics.gui;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import technology.sola.engine.assets.AssetLoaderProvider;
import technology.sola.engine.core.SolaPlatform;
import technology.sola.engine.graphics.gui.elements.SectionGuiElement;
import technology.sola.engine.graphics.gui.elements.input.ButtonGuiElement;
import technology.sola.engine.graphics.gui.style.BaseStyles;
import technology.sola.engine.graphics.gui.style.ConditionalStyle;
import technology.sola.engine.graphics.gui.style.property.Visibility;
import technology.sola.engine.graphics.renderer.Renderer;
import technology.sola.engine.input.Key;
import technology.sola.engine.input.KeyEvent;
import technology.sola.engine.input.MouseInput;
import technology.sola.logging.JavaSolaLoggerFactory;
import technology.sola.logging.SolaLogLevel;
import technology.sola.logging.SolaLogger;

import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

@NullMarked
class GuiDocumentFocusTest {
  private GuiDocument guiDocument;
  private Consumer<KeyEvent> keyPressedListener;

  @BeforeAll
  static void configureLogger() {
    // SolaPlatform has a static logger that must be configured before it can be mocked
    SolaLogger.configure(SolaLogLevel.OFF, new JavaSolaLoggerFactory());
  }

  @BeforeEach
  @SuppressWarnings("unchecked")
  void setup() {
    var platform = Mockito.mock(SolaPlatform.class);
    var renderer = Mockito.mock(Renderer.class);

    Mockito.when(renderer.getWidth()).thenReturn(200);
    Mockito.when(renderer.getHeight()).thenReturn(200);
    Mockito.when(platform.getRenderer()).thenReturn(renderer);

    guiDocument = new GuiDocument(platform, Mockito.mock(AssetLoaderProvider.class), Mockito.mock(MouseInput.class));

    ArgumentCaptor<Consumer<KeyEvent>> keyPressedCaptor = ArgumentCaptor.forClass(Consumer.class);
    Mockito.verify(platform).onKeyPressed(keyPressedCaptor.capture());
    keyPressedListener = keyPressedCaptor.getValue();
  }

  @Nested
  class isVisible {
    @Test
    void whenAncestorHidden_shouldNotBeVisible() {
      var child = new ButtonGuiElement();
      var parent = new SectionGuiElement().appendChildren(child);

      guiDocument.setRootElement(parent);
      hide(parent);

      assertFalse(child.isVisible());
      assertFalse(child.isFocusable());
    }

    @Test
    void whenAncestorsVisible_shouldBeVisible() {
      var child = new ButtonGuiElement();

      guiDocument.setRootElement(new SectionGuiElement().appendChildren(child));

      assertTrue(child.isVisible());
    }

    @Test
    void whenDetached_shouldOnlyCheckSelf() {
      var element = new ButtonGuiElement();

      assertTrue(element.isVisible());

      hide(element);

      assertFalse(element.isVisible());
    }

    @Test
    void root_shouldOnlyCheckSelf() {
      assertTrue(guiDocument.root.isVisible());
    }
  }

  @Nested
  class whenFocussedElementRemoved {
    @Test
    void removeChild_shouldRelocateFocusToSibling() {
      var first = new ButtonGuiElement();
      var second = new ButtonGuiElement();
      var section = new SectionGuiElement().appendChildren(first, second);

      guiDocument.setRootElement(section);
      assertTrue(first.isFocussed());

      section.removeChild(first);

      assertTrue(second.isFocussed());
    }

    @Test
    void clearChildren_whenNothingElseFocusable_shouldFallBackToRoot() {
      var section = new SectionGuiElement().appendChildren(new ButtonGuiElement(), new ButtonGuiElement());

      guiDocument.setRootElement(section);

      section.clearChildren();

      assertTrue(guiDocument.isFocussed(guiDocument.root));
    }

    @Test
    void appendChildren_whenMovedToDetachedParent_shouldRelocateFocus() {
      var first = new ButtonGuiElement();
      var second = new ButtonGuiElement();
      var section = new SectionGuiElement().appendChildren(first, second);

      guiDocument.setRootElement(section);
      assertTrue(first.isFocussed());

      new SectionGuiElement().appendChildren(first);

      assertTrue(second.isFocussed());
    }

    @Test
    void removedElement_shouldNotReceiveKeyEvents() {
      var removedActionCount = new int[]{0};
      var removed = new ButtonGuiElement().setOnAction(() -> removedActionCount[0]++);
      var section = new SectionGuiElement().appendChildren(removed, new ButtonGuiElement());

      guiDocument.setRootElement(section);
      section.removeChild(removed);

      pressKey(Key.SPACE);

      assertEquals(0, removedActionCount[0]);
    }
  }

  @Nested
  class whenFocussedElementHidden {
    @Test
    void update_whenAncestorHidden_shouldRelocateFocusToVisibleElement() {
      var hiddenButton = new ButtonGuiElement();
      var innerSection = new SectionGuiElement().appendChildren(hiddenButton);
      var visibleButton = new ButtonGuiElement();
      var outerSection = new SectionGuiElement().appendChildren(innerSection, visibleButton);

      guiDocument.setRootElement(outerSection);
      assertTrue(hiddenButton.isFocussed());

      hide(innerSection);
      guiDocument.update();

      assertTrue(visibleButton.isFocussed());
    }

    @Test
    void update_whenFocusValid_shouldNotChangeFocus() {
      var first = new ButtonGuiElement();
      var second = new ButtonGuiElement();

      guiDocument.setRootElement(new SectionGuiElement().appendChildren(first, second));
      second.requestFocus();

      guiDocument.update();

      assertTrue(second.isFocussed());
    }

    @Test
    void keyPressed_beforeUpdate_shouldDropEventAndRelocateFocus() {
      var hiddenActionCount = new int[]{0};
      var visibleActionCount = new int[]{0};
      var hiddenButton = new ButtonGuiElement().setOnAction(() -> hiddenActionCount[0]++);
      var visibleButton = new ButtonGuiElement().setOnAction(() -> visibleActionCount[0]++);

      guiDocument.setRootElement(new SectionGuiElement().appendChildren(hiddenButton, visibleButton));
      assertTrue(hiddenButton.isFocussed());

      hide(hiddenButton);
      pressKey(Key.SPACE);

      // the event is dropped instead of being sent to either button
      assertEquals(0, hiddenActionCount[0]);
      assertEquals(0, visibleActionCount[0]);
      assertTrue(visibleButton.isFocussed());

      // following events are delivered to the newly focussed element
      pressKey(Key.SPACE);

      assertEquals(0, hiddenActionCount[0]);
      assertEquals(1, visibleActionCount[0]);
    }
  }

  private void pressKey(Key key) {
    keyPressedListener.accept(new KeyEvent(key.getCode()));
  }

  private static void hide(GuiElement<?, ?> element) {
    hideTyped(element);
  }

  private static <Style extends BaseStyles> void hideTyped(GuiElement<Style, ?> element) {
    @SuppressWarnings("unchecked")
    Style hiddenStyle = (Style) new BaseStyles.Builder<>().setVisibility(Visibility.HIDDEN).build();

    element.styles().setStyles(List.of(ConditionalStyle.always(hiddenStyle)));
  }
}
