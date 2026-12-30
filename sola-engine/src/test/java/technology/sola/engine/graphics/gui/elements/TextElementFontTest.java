package technology.sola.engine.graphics.gui.elements;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import technology.sola.engine.assets.AssetHandle;
import technology.sola.engine.assets.AssetLoader;
import technology.sola.engine.assets.AssetLoaderProvider;
import technology.sola.engine.assets.graphics.font.DefaultFont;
import technology.sola.engine.assets.graphics.font.Font;
import technology.sola.engine.core.SolaPlatform;
import technology.sola.engine.graphics.gui.GuiDocument;
import technology.sola.engine.graphics.gui.GuiElement;
import technology.sola.engine.graphics.gui.elements.input.TextInputGuiElement;
import technology.sola.engine.graphics.gui.elements.input.TextInputStyles;
import technology.sola.engine.graphics.gui.style.ConditionalStyle;
import technology.sola.engine.graphics.renderer.Renderer;
import technology.sola.engine.input.MouseInput;
import technology.sola.logging.JavaSolaLoggerFactory;
import technology.sola.logging.SolaLogLevel;
import technology.sola.logging.SolaLogger;

import java.util.List;

@NullMarked
class TextElementFontTest {
  private static final String OTHER_FONT_ID = "other_font";
  private final Font otherFont = Mockito.mock(Font.class);
  private Renderer renderer;
  private GuiDocument guiDocument;

  @BeforeAll
  static void configureLogger() {
    // SolaPlatform has a static logger that must be configured before it can be mocked
    SolaLogger.configure(SolaLogLevel.OFF, new JavaSolaLoggerFactory());
  }

  @BeforeEach
  @SuppressWarnings("unchecked")
  void setup() {
    renderer = Mockito.mock(Renderer.class);
    Mockito.when(renderer.getWidth()).thenReturn(200);
    Mockito.when(renderer.getHeight()).thenReturn(200);

    var platform = Mockito.mock(SolaPlatform.class);
    Mockito.when(platform.getRenderer()).thenReturn(renderer);

    AssetLoader<Font> fontLoader = Mockito.mock(AssetLoader.class);
    Mockito.when(fontLoader.get(OTHER_FONT_ID)).thenReturn(new AssetHandle<>(otherFont));
    Mockito.when(fontLoader.get(DefaultFont.ASSET_ID)).thenReturn(new AssetHandle<>(DefaultFont.get()));

    var assetLoaderProvider = Mockito.mock(AssetLoaderProvider.class);
    Mockito.when(assetLoaderProvider.get(Font.class)).thenReturn(fontLoader);

    guiDocument = new GuiDocument(platform, assetLoaderProvider, Mockito.mock(MouseInput.class));
  }

  @Test
  void text_whenChangedBackToDefaultFont_shouldRenderWithDefaultFont() {
    var element = new TextGuiElement();

    guiDocument.setRootElement(element);
    element.addStyle(new TextStyles.Builder<>().setFontAssetId(OTHER_FONT_ID).build());
    assertRendersWith(otherFont);

    element.styles().setStyles(List.of());
    assertRendersWith(DefaultFont.get());
  }

  @Test
  void textInput_whenChangedBackToDefaultFont_shouldRenderWithDefaultFont() {
    var element = new TextInputGuiElement();
    var style = (TextInputStyles) new TextInputStyles.Builder<>().setFontAssetId(OTHER_FONT_ID).build();

    guiDocument.setRootElement(element);
    element.styles().setStyles(List.of(ConditionalStyle.always(style)));
    assertRendersWith(otherFont);

    element.styles().setStyles(List.of());
    assertRendersWith(DefaultFont.get());
  }

  private void assertRendersWith(Font font) {
    Mockito.clearInvocations(renderer);
    guiDocument.update();
    guiDocument.render(renderer);
    Mockito.verify(renderer).setFont(font);
  }
}
