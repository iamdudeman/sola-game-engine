package technology.sola.engine.graphics.gui;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import technology.sola.engine.assets.AssetLoaderProvider;
import technology.sola.engine.graphics.gui.event.GuiElementEvents;
import technology.sola.engine.graphics.gui.event.GuiKeyEvent;
import technology.sola.engine.graphics.gui.event.GuiMouseEvent;
import technology.sola.engine.graphics.gui.event.GuiTouchEvent;
import technology.sola.engine.graphics.gui.style.BaseStyles;
import technology.sola.engine.graphics.gui.style.ConditionalStyle;
import technology.sola.engine.graphics.gui.style.DefaultStyleValues;
import technology.sola.engine.graphics.gui.style.StyleContainer;
import technology.sola.engine.graphics.gui.style.property.*;
import technology.sola.engine.graphics.renderer.Renderer;
import technology.sola.engine.input.Key;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * GuiElement is the base class for all elements that can be rendered in a {@link GuiDocument}.
 *
 * @param <Style>       the style type for the element
 * @param <ElementType> this element's type, so it can be used for method chaining
 */
@NullMarked
public abstract class GuiElement<Style extends BaseStyles, ElementType extends GuiElement<Style, ElementType>> {
  /**
   * The {@link StyleContainer} for the element.
   */
  protected final StyleContainer<Style> styleContainer;
  /**
   * Includes only content size. Do not manually update this unless you know what you are doing!
   */
  protected GuiElementBounds contentBounds;
  /**
   * The list of children {@link GuiElement}s. Event listeners are able to add and remove children while an event is being
   * dispatched, so iteration must be safe from concurrent modification.
   */
  final List<GuiElement<?, ?>> children = new CopyOnWriteArrayList<>();
  /**
   * The maximum allowed size an element can be. {@link GuiElement#bounds} may be smaller than this.
   */
  GuiElementBounds boundConstraints;
  /**
   * Includes border, padding and content size.
   */
  GuiElementBounds bounds;
  boolean isLayoutChanged;
  @Nullable
  private GuiElement<?, ?> parent;
  private final GuiElementEvents events = new GuiElementEvents();
  private boolean isHovered = false;
  private boolean isActive = false;
  @Nullable
  private String id;

  /**
   * Creates and initializes a new GuiElement instance.
   */
  protected GuiElement() {
    styleContainer = new StyleContainer<>(this);
    boundConstraints = new GuiElementBounds(0, 0, 0, 0);
    bounds = boundConstraints;
    contentBounds = bounds;
  }

  /**
   * Convenience method that calls {@link StyleContainer#addStyle(ConditionalStyle)} for this
   * element's {@link StyleContainer} wrapping the provided style in a {@link ConditionalStyle#always(BaseStyles)}.
   *
   * @param style the style to add
   * @return this
   */
  public final ElementType addStyle(Style style) {
    return addStyle(ConditionalStyle.always(style));
  }

  /**
   * Convenience method that calls {@link StyleContainer#addStyle(ConditionalStyle)} for this
   * element's {@link StyleContainer}.
   *
   * @param style the style to add
   * @return this
   */
  public final ElementType addStyle(ConditionalStyle<Style> style) {
    styleContainer.addStyle(style);

    return self();
  }

  /**
   * Convenience method that calls {@link StyleContainer#addStyles(List)} for this
   * element's {@link StyleContainer}.
   *
   * @param styles the styles to add
   * @return this
   */
  public final ElementType addStyles(List<ConditionalStyle<Style>> styles) {
    styleContainer.addStyles(styles);

    return self();
  }

  /**
   * Method to render the main content of the gui element (not borders, backgrounds, etc.).
   *
   * @param renderer the {@link Renderer} instance
   */
  public abstract void renderContent(Renderer renderer);

  /**
   * Calculates content dimensions for this element. If its dimensions are derived from only its
   * children then it should return null.
   *
   * @return the dimensions of the content of this element or null if only children dimensions matter
   */
  @Nullable
  public abstract GuiElementDimensions calculateContentDimensions();

  /**
   * @return A correctly typed reference to this {@link GuiElement}
   */
  public abstract ElementType self();

  /**
   * Method to render the gui element. It handles rendering the background and border before then calling the
   * {@link GuiElement#renderContent(Renderer)} method.
   *
   * @param renderer the {@link Renderer} instance
   */
  public void render(Renderer renderer) {
    if (styleContainer.getPropertyValue(BaseStyles::visibility, DefaultStyleValues.VISIBILITY) != Visibility.VISIBLE) {
      return;
    }

    int x = bounds.x();
    int y = bounds.y();
    int width = bounds.width();
    int height = bounds.height();

    Background background = styleContainer.getPropertyValue(BaseStyles::background);

    if (background != null && background.color() != null) {
      renderer.fillRect(x, y, width, height, background.color());
    }

    // border
    Border border = styleContainer.getPropertyValue(BaseStyles::border, DefaultStyleValues.BORDER);

    // checking any border size for now since they will all be 0 or 1
    if (border.bottom() > 0) {
      renderer.drawRect(x, y, width - border.right(), height - border.bottom(), border.color());
    }

    renderContent(renderer);
  }

  /**
   * @return true if the element is currently hovered
   */
  public boolean isHovered() {
    return isHovered;
  }

  /**
   * The active state is for when an element is being interacted with (space key press or mouse pressed).
   *
   * @return true if this element is currently active
   */
  public boolean isActive() {
    if (!isFocussed()) {
      setActive(false);
    }

    return isActive;
  }

  /**
   * @return true if this element currently has keyboard focus
   */
  public boolean isFocussed() {
    return isAttached() && getGuiDocument().isFocussed(this);
  }

  /**
   * Focuses this element if it is attached and able to have focus.
   */
  public void requestFocus() {
    if (isAttached() && isFocusable()) {
      getGuiDocument().requestFocus(this);
    }
  }

  /**
   * Sets the visibility of the virtual keyboard.
   *
   * @param visible whether the virtual keyboard should be visible or not
   */
  public void setVirtualKeyboardVisible(boolean visible) {
    getGuiDocument().setVirtualKeyboardVisible(visible);
  }

  /**
   * @return true if the element is currently focusable
   */
  public boolean isFocusable() {
    return isVisible();
  }

  /**
   * @return the {@link GuiElementEvents} for the element
   */
  public GuiElementEvents events() {
    return events;
  }

  /**
   * @return the {@link StyleContainer} for the element
   */
  public StyleContainer<Style> styles() {
    return styleContainer;
  }

  /**
   * @return the parent element
   */
  public GuiElement<?, ?> getParent() {
    if (parent == null) {
      throw new IllegalStateException(getClass().getSimpleName() + " has not been attached to a document yet so it has no parent.");
    }

    return parent;
  }

  /**
   * Gets the {@link GuiElementBounds} that contains the top, left and full width and height of the element.
   *
   * @return the bounds of the element
   */
  public GuiElementBounds getBounds() {
    return bounds;
  }

  /**
   * Gets the {@link GuiElementBounds} that contains the top, left of where the content area begins and the width and
   * height of the content area.
   *
   * @return the content bounds of the element
   */
  public GuiElementBounds getContentBounds() {
    return contentBounds;
  }

  /**
   * @return the id of the element
   */
  @Nullable
  public String getId() {
    return id;
  }

  /**
   * Sets the id of the element.
   *
   * @param id the new id
   * @return this
   */
  public ElementType setId(String id) {
    this.id = id;

    return self();
  }

  /**
   * Searches the element tree for an element with the desired id and type. Returns null if not found.
   *
   * @param id           the id of the element to search for
   * @param elementClass the class of the element being searched
   * @param <T>          the element type
   * @return the element with the desired id and type or null if not found
   */
  @Nullable
  public <T extends GuiElement<?, ?>> T findElementById(String id, Class<T> elementClass) {
    if (id.equals(this.id) && elementClass.isInstance(this)) {
      return elementClass.cast(this);
    }

    for (var child : children) {
      T childElement = child.findElementById(id, elementClass);

      if (childElement != null) {
        return childElement;
      }
    }

    return null;
  }

  /**
   * Searches the element tree for elements with the desired type.
   *
   * @param elementClass the class of the elements being searched
   * @param <T>          the element type
   * @return the list of elements with the desired type
   */
  public <T extends GuiElement<?, ?>> List<T> findElementsByType(Class<T> elementClass) {
    List<T> elements = new ArrayList<>();

    if (this.getClass().equals(elementClass)) {
      elements.add(elementClass.cast(this));
    }

    for (var child : children) {
      elements.addAll(child.findElementsByType(elementClass));
    }

    return elements;
  }

  /**
   * Removes all children from this element.
   *
   * @return this
   */
  public ElementType clearChildren() {
    for (var child : children) {
      child.clearInteractionState();
      child.parent = null;
    }

    children.clear();

    invalidateLayout();
    ensureValidFocusAfterRemoval();

    return self();
  }

  /**
   * Removes a child element from this element.
   *
   * @param child the child element to remove
   * @return this
   */
  public ElementType removeChild(GuiElement<?, ?> child) {
    if (children.contains(child)) {
      child.clearInteractionState();
      child.parent = null;
      children.remove(child);
      invalidateLayout();
      ensureValidFocusAfterRemoval();
    }

    return self();
  }

  /**
   * Adds child {@link GuiElement}s to this element. How or if they will be rendered depends on the implementing element.
   *
   * @param children the child elements to add
   * @return this
   */
  public ElementType appendChildren(GuiElement<?, ?>... children) {
    for (GuiElement<?, ?> child : children) {
      GuiElement<?, ?> previousParent = child.parent;

      if (previousParent != null) {
        previousParent.children.remove(child);
        previousParent.invalidateLayout();
      }

      child.parent = this;
      child.invalidateLayout();
      this.children.add(child);

      // focus may have moved with the child into a detached or hidden location
      if (previousParent != null) {
        previousParent.ensureValidFocusAfterRemoval();
      }
    }

    this.invalidateLayout();

    return self();
  }

  /**
   * Returns the child element at the desired index.
   *
   * @param index the index of the child element to return
   * @return the child element at the desired index
   */
  public GuiElement<?, ?> getChild(int index) {
    return children.get(index);
  }

  /**
   * Returns a read-only iterator over the child elements of this {@link GuiElement}. Use
   * {@link GuiElement#removeChild(GuiElement)} to remove a child.
   *
   * @return an iterator over the child elements of this {@link GuiElement}
   */
  public Iterator<GuiElement<?, ?>> childrenIterator() {
    return children.iterator();
  }

  /**
   * Returns the number of child elements of this {@link GuiElement}.
   *
   * @return the number of child elements of this {@link GuiElement}
   */
  public int getChildCount() {
    return children.size();
  }

  /**
   * @return true if the layout of this element and has been changed and is attached
   */
  public boolean isLayoutChanged() {
    if (!isAttached()) {
      return false;
    }

    return isLayoutChanged || children.stream().anyMatch(GuiElement::isLayoutChanged);
  }

  /**
   * Invalidates the layout for this element so that it will be recalculated next frame.
   */
  public void invalidateLayout() {
    isLayoutChanged = true;
  }

  /**
   * Checks to see if this {@link GuiElement} is currently attached to the {@link GuiDocument} and is part of rendering.
   *
   * @return true if attached
   */
  public boolean isAttached() {
    if (parent == null) {
      return false;
    }

    return getParent().isAttached();
  }

  /**
   * An element is only visible if both it and all of its ancestors are visible.
   *
   * @return true if this element is visible
   */
  public boolean isVisible() {
    if (styleContainer.getPropertyValue(BaseStyles::visibility, DefaultStyleValues.VISIBILITY) != Visibility.VISIBLE) {
      return false;
    }

    return parent == null || parent.isVisible();
  }

  /**
   * Renders all the element's children.
   *
   * @param renderer the {@link Renderer} instance
   */
  protected void renderChildren(Renderer renderer) {
    for (var child : children) {
      child.render(renderer);
    }
  }

  /**
   * @return the list of child elements that are focusable
   */
  protected List<GuiElement<?, ?>> getFocusableChildren() {
    return children.stream().filter(GuiElement::isFocusable).toList();
  }

  /**
   * @return the {@link AssetLoaderProvider} instance
   */
  protected AssetLoaderProvider getAssetLoaderProvider() {
    return getParent().getAssetLoaderProvider();
  }

  /**
   * Utility method to search an array of elements for which one currently has focus and get its index.
   *
   * @param children the list of elements to search
   * @return the index of the element with focus or -1 if not found
   */
  protected int findFocussedChildIndex(List<GuiElement<?, ?>> children) {
    int focussedIndex = 0;

    for (var child : children) {
      if (child.isFocussed()) {
        return focussedIndex;
      }

      int nestedChildValue = findFocussedChildIndex(child.children);

      if (nestedChildValue > -1) {
        return focussedIndex;
      }

      focussedIndex++;
    }

    return -1;
  }

  void onKeyPressed(GuiKeyEvent event) {
    if (event.getKeyEvent().keyCode() == Key.SPACE.getCode()) {
      setActive(true);
    }

    events.keyPressed().emit(event);

    if (event.isAbleToPropagate() && parent != null) {
      parent.onKeyPressed(event);
    }
  }

  void onKeyReleased(GuiKeyEvent event) {
    events.keyReleased().emit(event);
    setActive(false);

    if (event.isAbleToPropagate() && parent != null) {
      parent.onKeyReleased(event);
    }
  }

  void onMousePressed(GuiMouseEvent event) {
    if (!isVisible()) {
      return;
    }

    for (var child : children) {
      // a listener may have removed this child while the event was being dispatched
      if (child.parent == this) {
        child.onMousePressed(event);
      }
    }

    if (event.isAbleToPropagate() && shouldHandleMousePressedEvents() && bounds.contains(event.getMouseEvent())) {
      events.mousePressed().emit(event);
      setActive(true);
    }
  }

  void onMouseReleased(GuiMouseEvent event) {
    if (!isVisible()) {
      return;
    }

    for (var child : children) {
      // a listener may have removed this child while the event was being dispatched
      if (child.parent == this) {
        child.onMouseReleased(event);
      }
    }

    if (event.isAbleToPropagate() && shouldHandleMouseReleasedEvents() && bounds.contains(event.getMouseEvent())) {
      events.mouseReleased().emit(event);
    }

    setActive(false);
  }

  void onMouseMoved(GuiMouseEvent event) {
    if (!isVisible()) {
      return;
    }

    for (var child : children) {
      // a listener may have removed this child while the event was being dispatched
      if (child.parent == this) {
        child.onMouseMoved(event);
      }
    }

    if (event.isAbleToPropagate()) {
      if (shouldHandleMouseMoveEvents() && bounds.contains(event.getMouseEvent())) {
        events.mouseMoved().emit(event);

        if (!isHovered) {
          setHovered(true);
          events.mouseEntered().emit(event);
        }
      } else if (isHovered) {
        setHovered(false);
        events.mouseExited().emit(event);
      }
    }
  }

  void onTouch(GuiTouchEvent event) {
    if (!isVisible()) {
      return;
    }

    for (var child : children) {
      // a listener may have removed this child while the event was being dispatched
      if (child.parent == this) {
        child.onTouch(event);
      }
    }

    if (event.isAbleToPropagate()) {
      var touch = event.getTouchEvent().touch();

      switch (touch.phase()) {
        case BEGAN -> {
          if (event.isAbleToPropagate() && shouldHandleTouchStartEvents() && bounds.contains(touch.x(), touch.y())) {
            events.touchStart().emit(event);
            setActive(true);
          }
        }
        case ENDED -> {
          if (event.isAbleToPropagate() && shouldHandleTouchEndEvents() && bounds.contains(touch.x(), touch.y())) {
            events.touchEnd().emit(event);
          }

          setActive(false);
        }
        case MOVED -> {
          if (event.isAbleToPropagate()) {
            if (shouldHandleTouchMoveEvents() && bounds.contains(touch.x(), touch.y())) {
              events.touchMove().emit(event);

              if (!isHovered) {
                setHovered(true);
              }
            } else if (isHovered) {
              setHovered(false);
            }
          }
        }
        case CANCELLED -> {
          if (event.isAbleToPropagate() && shouldHandleTouchCancelEvents() && bounds.contains(touch.x(), touch.y())) {
            events.touchCancel().emit(event);
          }

          setActive(false);
        }
      }
    }
  }

  void setBounds(GuiElementBounds bounds) {
    this.bounds = bounds;

    Border border = styleContainer.getPropertyValue(BaseStyles::border, DefaultStyleValues.BORDER);
    Padding padding = styleContainer.getPropertyValue(BaseStyles::padding, DefaultStyleValues.PADDING);

    this.contentBounds = new GuiElementBounds(
      bounds.x() + border.left() + padding.left(),
      bounds.y() + border.top() + padding.top(),
      bounds.width() - (border.left() + border.right() + padding.left() + padding.right()),
      bounds.height() - (border.top() + border.bottom() + padding.top() + padding.bottom())
    );
  }

  void setPosition(int x, int y) {
    int diffX = x - bounds.x();
    int diffY = y - bounds.y();

    if (diffX != 0 || diffY != 0) {
      setBounds(bounds.setPosition(x, y));

      for (var child : children) {
        child.setPosition(child.bounds.x() + diffX, child.bounds.y() + diffY);
      }
    }
  }

  void resizeBounds(int width, int height) {
    if (bounds.width() != width || bounds.height() != height) {
      setBounds(bounds.setDimensions(width, height));
    }
  }

  void resizeContent(int width, int height) {
    setContentBounds(contentBounds.setDimensions(width, height));
  }

  GuiDocument getGuiDocument() {
    return getParent().getGuiDocument();
  }

  void recalculateLayout() {
    if (isLayoutChanged()) {
      Visibility visibility = styles().getPropertyValue(BaseStyles::visibility, DefaultStyleValues.VISIBILITY);

      if (visibility != Visibility.VISIBLE) {
        clearInteractionState();
      }

      // If no visibility, then clear out all bounds so no layout space is taken
      if (visibility == Visibility.NONE) {
        boundConstraints = new GuiElementBounds(0, 0, 0, 0);
        bounds = boundConstraints;
        contentBounds = bounds;
        LayoutUtil.clearChildLayoutChanged(this);
      } else {
        // layouts must be built first before absolute positioning or alignment is applied
        LayoutUtil.rebuildLayout(this);
        LayoutUtil.updateAbsolute(this);
        LayoutUtil.updateAlignment(this);
        isLayoutChanged = false;
      }
    }
  }

  /**
   * Clears the hovered and active states of this element and all of its descendants. Elements that are not visible (or
   * are detached) no longer receive the input events that would normally clear these states, so they must be reset
   * explicitly, or they will persist until the element is shown again.
   */
  void clearInteractionState() {
    if (isHovered) {
      setHovered(false);

      // a simulated mouse exit event can only be created while attached to a document
      if (isAttached()) {
        GuiMouseEvent mouseExitedEvent = getGuiDocument().createCurrentMousePositionEvent();

        // only emit if there is a mouse position since touch based hovering does not emit mouseEntered
        if (mouseExitedEvent != null) {
          events.mouseExited().emit(mouseExitedEvent);
        }
      }
    }

    setActive(false);

    for (var child : children) {
      child.clearInteractionState();
    }
  }

  /**
   * If the focussed element was within a removed child, then focus is relocated starting from this element (its former
   * parent) so that a detached element does not continue receiving key events.
   */
  private void ensureValidFocusAfterRemoval() {
    if (isAttached()) {
      getGuiDocument().ensureValidFocus(this);
    }
  }

  private void setContentBounds(GuiElementBounds contentBounds) {
    this.contentBounds = contentBounds;

    Border border = styleContainer.getPropertyValue(BaseStyles::border, DefaultStyleValues.BORDER);
    Padding padding = styleContainer.getPropertyValue(BaseStyles::padding, DefaultStyleValues.PADDING);

    this.bounds = new GuiElementBounds(
      contentBounds.x() - border.left() - padding.left(),
      contentBounds.y() - border.top() - padding.top(),
      contentBounds.width() + border.left() + border.right() + padding.left() + padding.right(),
      contentBounds.height() + border.top() + border.bottom() + padding.top() + padding.bottom()
    );
  }

  private void setActive(boolean isActive) {
    if (this.isActive != isActive) {
      this.isActive = isActive;

      styleContainer.invalidate();
    }
  }

  private void setHovered(boolean isHovered) {
    if (this.isHovered != isHovered) {
      this.isHovered = isHovered;

      styleContainer.invalidate();
    }
  }

  private boolean shouldHandleMouseMoveEvents() {
    return styleContainer.hasHoverCondition() || events.mouseMoved().hasListeners()
      || events.mouseEntered().hasListeners() || events.mouseExited().hasListeners();
  }

  private boolean shouldHandleMousePressedEvents() {
    return styleContainer.hasActiveCondition() || events().mousePressed().hasListeners();
  }

  private boolean shouldHandleMouseReleasedEvents() {
    return styleContainer.hasActiveCondition() || events().mouseReleased().hasListeners();
  }

  private boolean shouldHandleTouchMoveEvents() {
    return styleContainer.hasHoverCondition() || events.touchMove().hasListeners()
      || events.touchStart().hasListeners() || events.touchEnd().hasListeners();
  }

  private boolean shouldHandleTouchStartEvents() {
    return styleContainer.hasActiveCondition() || events().touchStart().hasListeners();
  }

  private boolean shouldHandleTouchEndEvents() {
    return styleContainer.hasActiveCondition() || events().touchEnd().hasListeners();
  }

  private boolean shouldHandleTouchCancelEvents() {
    return styleContainer.hasActiveCondition() || events().touchCancel().hasListeners();
  }
}
