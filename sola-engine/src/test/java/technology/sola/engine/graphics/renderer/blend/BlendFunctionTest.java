package technology.sola.engine.graphics.renderer.blend;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import technology.sola.engine.graphics.Color;
import technology.sola.engine.graphics.renderer.BlendMode;
import technology.sola.math.SolaMath;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BlendFunctionTest {
  private static final int ITERATIONS = 10_000;

  @Nested
  class Normal {
    @Test
    void shouldMatchColorBasedImplementation() {
      assertMatchesReference(new NormalBlendFunction(), (bottom, top) -> {
        if (top.hasAlpha()) {
          float alphaMod = top.getAlpha() * Color.ONE_DIV_255;
          float oneMinusAlpha = 1 - alphaMod;

          return Color.calculateHexInt(
            (int) (bottom.getRed() * oneMinusAlpha + top.getRed() * alphaMod),
            (int) (bottom.getGreen() * oneMinusAlpha + top.getGreen() * alphaMod),
            (int) (bottom.getBlue() * oneMinusAlpha + top.getBlue() * alphaMod)
          );
        }

        return top.hexInt();
      });
    }
  }

  @Nested
  class Lighten {
    @Test
    void shouldMatchColorBasedImplementation() {
      assertMatchesReference(new LightenBlendFunction(), (bottom, top) -> Color.calculateHexInt(
        Math.max(bottom.getAlpha(), top.getAlpha()),
        Math.max(bottom.getRed(), top.getRed()),
        Math.max(bottom.getGreen(), top.getGreen()),
        Math.max(bottom.getBlue(), top.getBlue())
      ));
    }
  }

  @Nested
  class LinearDodge {
    @Test
    void shouldMatchColorBasedImplementation() {
      assertMatchesReference(new LinearDodgeBlendFunction(), (bottom, top) -> Color.calculateHexInt(
        Math.min(255, bottom.getRed() + top.getRed()),
        Math.min(255, bottom.getGreen() + top.getGreen()),
        Math.min(255, bottom.getBlue() + top.getBlue())
      ));
    }
  }

  @Nested
  class Multiply {
    @Test
    void shouldMatchColorBasedImplementation() {
      assertMatchesReference(new MultiplyBlendFunction(), (bottom, top) -> Color.calculateHexInt(
        bottom.getAlpha(),
        SolaMath.fastRound(bottom.getRed() * (top.getRed() * Color.ONE_DIV_255)),
        SolaMath.fastRound(bottom.getGreen() * (top.getGreen() * Color.ONE_DIV_255)),
        SolaMath.fastRound(bottom.getBlue() * (top.getBlue() * Color.ONE_DIV_255))
      ));
    }
  }

  @Nested
  class Mask {
    @Test
    void shouldMatchColorBasedImplementation() {
      assertMatchesReference(new MaskBlendFunction(), (bottom, top) -> top.getAlpha() == 255 ? top.hexInt() : bottom.hexInt());
    }
  }

  @Nested
  class NoBlend {
    @Test
    void shouldMatchColorBasedImplementation() {
      assertMatchesReference(new NoBlendFunction(), (bottom, top) -> top.hexInt());
    }
  }

  @Nested
  class Dissolve {
    @Test
    void shouldAlwaysDrawOpaqueAndNeverDrawFullyTransparent() {
      BlendFunction blendFunction = new DissolveBlendFunction();
      int[] pixels = new int[1];

      pixels[0] = 0xff000000;
      blendFunction.set(pixels, 0, 0xff123456);
      assertEquals(0xff123456, pixels[0]);

      pixels[0] = 0xff000000;
      blendFunction.set(pixels, 0, 0x00123456);
      assertEquals(0xff000000, pixels[0]);
    }
  }

  @Nested
  class BlendModeDelegation {
    @Test
    void shouldDelegateIntPathToBlendFunction() {
      Random random = new Random(7);

      for (BlendMode blendMode : BlendMode.values()) {
        if (blendMode == BlendMode.DISSOLVE) {
          continue;
        }

        for (int i = 0; i < 1_000; i++) {
          int bottom = random.nextInt();
          int top = random.nextInt();
          int[] intPixels = {bottom};
          int[] colorPixels = {bottom};

          blendMode.set(intPixels, 0, top);
          blendMode.set(colorPixels, 0, new Color((top >>> 24) & 0xFF, (top >> 16) & 0xFF, (top >> 8) & 0xFF, top & 0xFF));

          assertEquals(colorPixels[0], intPixels[0], blendMode.name());
        }
      }
    }
  }

  @Nested
  class DefaultIntMethod {
    @Test
    void shouldDelegateToColorMethodForCustomBlendFunctions() {
      BlendFunction custom = (pixels, pixelIndex, color) -> pixels[pixelIndex] = color.getRed();
      int[] pixels = new int[1];

      custom.set(pixels, 0, 0xff7f0000);

      assertEquals(0x7f, pixels[0]);
    }
  }

  private interface ReferenceBlend {
    int blend(Color bottom, Color top);
  }

  private static void assertMatchesReference(BlendFunction blendFunction, ReferenceBlend reference) {
    Random random = new Random(42);

    for (int i = 0; i < ITERATIONS; i++) {
      int bottom = random.nextInt();
      // bias toward edge alpha values as well as random ones
      int top = switch (i % 4) {
        case 0 -> random.nextInt() | 0xff000000;
        case 1 -> random.nextInt() & 0x00ffffff;
        default -> random.nextInt();
      };
      int expected = reference.blend(colorOf(bottom), colorOf(top));

      int[] intPixels = {bottom};
      blendFunction.set(intPixels, 0, top);
      assertEquals(expected, intPixels[0], () -> String.format("int path bottom=%08x top=%08x", bottom, top));

      int[] colorPixels = {bottom};
      blendFunction.set(colorPixels, 0, colorOf(top));
      assertEquals(expected, colorPixels[0], () -> String.format("Color path bottom=%08x top=%08x", bottom, top));
    }
  }

  private static Color colorOf(int argb) {
    return new Color((argb >>> 24) & 0xFF, (argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF);
  }
}
