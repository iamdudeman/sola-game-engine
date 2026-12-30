package technology.sola.engine.graphics;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

@NullMarked
class ColorTest {
  @Test
  void of_shouldReuseInstances() {
    var color = Color.of(0xff123456);

    assertEquals(0xff123456, color.hexInt());
    assertSame(color, Color.of(0xff123456));
  }

  @Test
  void of_whenCalledFromMultipleThreads_shouldReturnSameInstances() throws Exception {
    // assets are parsed on separate threads, so colors can be created concurrently
    int threadCount = 8;
    int colorCount = 20_000;
    var barrier = new CyclicBarrier(threadCount);
    var executor = Executors.newFixedThreadPool(threadCount);

    try {
      Callable<List<Color>> createColors = () -> {
        List<Color> colors = new ArrayList<>();

        barrier.await();

        for (int i = 0; i < colorCount; i++) {
          colors.add(Color.of(0x7f000000 + i));
        }

        return colors;
      };
      List<Future<List<Color>>> results = new ArrayList<>();

      for (int i = 0; i < threadCount; i++) {
        results.add(executor.submit(createColors));
      }

      var expected = results.get(0).get();

      for (var result : results) {
        var colors = result.get();

        for (int i = 0; i < colorCount; i++) {
          assertSame(expected.get(i), colors.get(i));
        }
      }
    } finally {
      executor.shutdownNow();
    }
  }
}
