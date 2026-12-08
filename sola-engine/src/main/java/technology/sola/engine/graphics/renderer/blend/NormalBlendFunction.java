package technology.sola.engine.graphics.renderer.blend;

import org.jspecify.annotations.NullMarked;
import technology.sola.engine.graphics.Color;

/**
 * Blends top onto bottom based on alpha of top pixel.
 */
@NullMarked
public class NormalBlendFunction implements BlendFunction {
  @Override
  public void set(int[] pixels, int pixelIndex, Color color) {
    set(pixels, pixelIndex, color.hexInt());
  }

  @Override
  public void set(int[] pixels, int pixelIndex, int argb) {
    int alpha = (argb >>> 24) & 0xFF;

    if (alpha != 255) {
      int current = pixels[pixelIndex];
      float alphaMod = alpha * Color.ONE_DIV_255;
      float oneMinusAlpha = 1 - alphaMod;

      float red = ((current >> 16) & 0xFF) * oneMinusAlpha + ((argb >> 16) & 0xFF) * alphaMod;
      float green = ((current >> 8) & 0xFF) * oneMinusAlpha + ((argb >> 8) & 0xFF) * alphaMod;
      float blue = (current & 0xFF) * oneMinusAlpha + (argb & 0xFF) * alphaMod;

      pixels[pixelIndex] = Color.calculateHexInt((int) red, (int) green, (int) blue);
    } else {
      pixels[pixelIndex] = argb;
    }
  }
}
