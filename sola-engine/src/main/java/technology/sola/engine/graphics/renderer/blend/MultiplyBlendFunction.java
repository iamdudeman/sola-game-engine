package technology.sola.engine.graphics.renderer.blend;

import org.jspecify.annotations.NullMarked;
import technology.sola.engine.graphics.Color;
import technology.sola.math.SolaMath;

/**
 * Takes the RGB channel values from 0 to 1 of each pixel in the top layer and multiples them with the values for the
 * corresponding pixel from the bottom layer.
 */
@NullMarked
public class MultiplyBlendFunction implements BlendFunction {
  @Override
  public void set(int[] pixels, int pixelIndex, Color color) {
    set(pixels, pixelIndex, color.hexInt());
  }

  @Override
  public void set(int[] pixels, int pixelIndex, int argb) {
    int current = pixels[pixelIndex];

    pixels[pixelIndex] = Color.calculateHexInt(
      (current >>> 24) & 0xFF,
      SolaMath.fastRound(((current >> 16) & 0xFF) * (((argb >> 16) & 0xFF) * Color.ONE_DIV_255)),
      SolaMath.fastRound(((current >> 8) & 0xFF) * (((argb >> 8) & 0xFF) * Color.ONE_DIV_255)),
      SolaMath.fastRound((current & 0xFF) * ((argb & 0xFF) * Color.ONE_DIV_255))
    );
  }
}
