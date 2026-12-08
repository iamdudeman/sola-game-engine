package technology.sola.engine.graphics.renderer.blend;

import org.jspecify.annotations.NullMarked;
import technology.sola.engine.graphics.Color;

/**
 * Takes the max value of each channel for the destination pixel; alpha, red, green, blue.
 */
@NullMarked
public class LightenBlendFunction implements BlendFunction {
  @Override
  public void set(int[] pixels, int pixelIndex, Color color) {
    set(pixels, pixelIndex, color.hexInt());
  }

  @Override
  public void set(int[] pixels, int pixelIndex, int argb) {
    int current = pixels[pixelIndex];

    pixels[pixelIndex] = Color.calculateHexInt(
      Math.max((current >>> 24) & 0xFF, (argb >>> 24) & 0xFF),
      Math.max((current >> 16) & 0xFF, (argb >> 16) & 0xFF),
      Math.max((current >> 8) & 0xFF, (argb >> 8) & 0xFF),
      Math.max(current & 0xFF, argb & 0xFF)
    );
  }
}
