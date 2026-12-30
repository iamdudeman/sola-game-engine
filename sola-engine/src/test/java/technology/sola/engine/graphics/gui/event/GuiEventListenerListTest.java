package technology.sola.engine.graphics.gui.event;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.Test;
import technology.sola.engine.input.KeyEvent;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@NullMarked
class GuiEventListenerListTest {
  private final GuiEventListenerList<GuiKeyEvent> listenerList = new GuiEventListenerList<>();
  private final List<String> calls = new ArrayList<>();

  @Test
  void once_shouldFireOnlyOneTime() {
    listenerList.once(event -> calls.add("once"));
    listenerList.on(event -> calls.add("on"));

    assertTrue(listenerList.hasListeners());

    emit();
    emit();

    assertEquals(List.of("once", "on", "on"), calls);
  }

  @Test
  void once_whenEmittingFromListener_shouldFireOnlyOneTime() {
    listenerList.once(event -> {
      calls.add("once");
      emit();
    });

    emit();

    assertEquals(List.of("once"), calls);
  }

  @Test
  void once_whenUnsubscribed_shouldNotFire() {
    listenerList.once(event -> calls.add("once")).unsubscribe();

    emit();

    assertTrue(calls.isEmpty());
    assertFalse(listenerList.hasListeners());
  }

  @Test
  void emit_whenListenersChangeDuringEmit_shouldNotThrow() {
    listenerList.on(event -> {
      calls.add("first");
      listenerList.off();
      listenerList.on(newEvent -> calls.add("added"));
    });
    listenerList.on(event -> calls.add("second"));

    emit();
    assertEquals(List.of("first", "second"), calls);

    emit();
    assertEquals(List.of("first", "second", "added"), calls);
  }

  private void emit() {
    listenerList.emit(new GuiKeyEvent(new KeyEvent(1)));
  }
}
