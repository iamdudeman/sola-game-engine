package technology.sola.engine.graphics.renderer.blend;

import org.jspecify.annotations.NullMarked;
import technology.sola.engine.graphics.Color;

/**
 * Adds the top and bottom pixels together ignoring alpha.
 */
@NullMarked
public class LinearDodgeBlendFunction implements BlendFunction {
  @Override
  public void set(int[] pixels, int pixelIndex, Color color) {
    set(pixels, pixelIndex, color.hexInt());
  }

  @Override
  public void set(int[] pixels, int pixelIndex, int argb) {
    int current = pixels[pixelIndex];

    pixels[pixelIndex] = Color.calculateHexInt(
      Math.min(255, ((current >> 16) & 0xFF) + ((argb >> 16) & 0xFF)),
      Math.min(255, ((current >> 8) & 0xFF) + ((argb >> 8) & 0xFF)),
      Math.min(255, (current & 0xFF) + (argb & 0xFF))
    );
  }
}
