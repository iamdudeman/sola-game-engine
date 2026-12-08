package technology.sola.engine.graphics.renderer;

import org.junit.jupiter.api.Test;
import technology.sola.engine.graphics.Color;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SoftwareRendererSetPixelTest {
  @Test
  void intSetPixelShouldMatchColorSetPixel() {
    SoftwareRenderer intRenderer = new SoftwareRenderer(4, 4);
    SoftwareRenderer colorRenderer = new SoftwareRenderer(4, 4);
    intRenderer.setBlendFunction(BlendMode.NORMAL);
    colorRenderer.setBlendFunction(BlendMode.NORMAL);
    intRenderer.clear(Color.BLUE);
    colorRenderer.clear(Color.BLUE);

    intRenderer.setPixel(1, 1, 0x80ff0000);
    colorRenderer.setPixel(1, 1, new Color(0x80, 0xff, 0, 0));

    assertEquals(colorRenderer.getPixel(1, 1), intRenderer.getPixel(1, 1));
  }

  @Test
  void intSetPixelShouldRespectClamp() {
    SoftwareRenderer renderer = new SoftwareRenderer(4, 4);
    renderer.clear(Color.BLACK);
    renderer.setClamp(1, 1, 2, 2);

    renderer.setPixel(0, 0, 0xffffffff);
    renderer.setPixel(3, 3, 0xffffffff);
    renderer.setPixel(-1, 5, 0xffffffff);
    renderer.setPixel(1, 1, 0xffffffff);

    assertEquals(Color.BLACK.hexInt(), renderer.getPixel(0, 0));
    assertEquals(Color.BLACK.hexInt(), renderer.getPixel(3, 3));
    assertEquals(0xffffffff, renderer.getPixel(1, 1));
  }
}
