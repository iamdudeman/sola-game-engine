package technology.sola.engine.graphics.renderer.blend;

import org.jspecify.annotations.NullMarked;
import technology.sola.engine.graphics.Color;

/**
 * BlendFunction controls how the pixel being drawn (top) and the destination pixel (bottom) will be blended together to
 * produce a final color that is drawn.
 */
@NullMarked
@FunctionalInterface
public interface BlendFunction {
  /**
   * Method called to set the color of the pixel at pixelIndex.
   *
   * @param pixels     the array of pixels
   * @param pixelIndex the index of the destination pixel to modify
   * @param color      the {@link Color} of the top pixel being applied
   */
  void set(int[] pixels, int pixelIndex, Color color);

  /**
   * Method called to set the color of the pixel at pixelIndex using a 4-byte argb integer for the top pixel. The default
   * implementation delegates to {@link #set(int[], int, Color)}. Implementations should override this to avoid creating
   * a {@link Color} instance for every pixel drawn.
   *
   * @param pixels     the array of pixels
   * @param pixelIndex the index of the destination pixel to modify
   * @param argb       the 4-byte argb integer of the top pixel being applied
   */
  default void set(int[] pixels, int pixelIndex, int argb) {
    set(pixels, pixelIndex, Color.of(argb));
  }
}
