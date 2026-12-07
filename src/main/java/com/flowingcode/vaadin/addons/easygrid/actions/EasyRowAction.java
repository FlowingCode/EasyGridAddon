/*-
 * #%L
 * Easy Grid Add-on
 * %%
 * Copyright (C) 2020 - 2026 Flowing Code
 * %%
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 * #L%
 */

package com.flowingcode.vaadin.addons.easygrid.actions;

import com.flowingcode.vaadin.addons.easygrid.RuntimeReflectiveOperationException;
import com.vaadin.flow.component.ComponentEventListener;
import com.vaadin.flow.component.HasStyle;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.icon.AbstractIcon;
import com.vaadin.flow.component.shared.HasThemeVariant;
import com.vaadin.flow.dom.Element;
import com.vaadin.flow.function.SerializableConsumer;
import com.vaadin.flow.function.SerializableFunction;
import com.vaadin.flow.function.SerializablePredicate;
import com.vaadin.flow.function.ValueProvider;
import java.io.Serializable;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

/**
 * Represents a row action registered on an {@code EasyGrid}. Row actions are rendered either as
 * inline buttons in a dedicated actions column or as items in a menu, depending on the grid's
 * {@link RowActionsStyle}.
 *
 * <p>Use the fluent methods to configure the label, conditional visibility, conditional
 * enablement, tooltips, and optional confirmation dialogs before the action is executed. The
 * rendered button can also be styled and themed through the inherited {@link HasStyle} and {@link HasThemeVariant} methods.
 *
 * @param <T> the grid bean type
 * @author Javier Godoy / Flowing Code
 */
@SuppressWarnings("serial")
public final class EasyRowAction<T>
    implements Serializable, HasStyle, HasThemeVariant<ButtonVariant> {

  // ConfirmDialog.addOpenedChangeListener was introduced in Vaadin 25; it does not exist in Vaadin 24.
  // Resolved once at class load: non-null means Vaadin 25 (use the Java listener); null means
  // Vaadin 24 (fall back to the DOM opened-changed event).
  private static final Method ADD_OPENED_CHANGE_LISTENER;
  static {
    Method addListener = null;
    try {
      addListener = ConfirmDialog.class.getMethod("addOpenedChangeListener", ComponentEventListener.class);
    } catch (NoSuchMethodException ignored) {}
    ADD_OPENED_CHANGE_LISTENER = addListener;
  }

  private RowActionsManager<T> manager;

  private ValueProvider<T, String> labelProvider;
  private final ValueProvider<T, ? extends AbstractIcon<?>> iconProvider;
  private final SerializableConsumer<T> actionHandler;

  // Icon fields copied explicitly (with their known attribute/property dispatch) so they take
  // precedence over, and are excluded from, the generic attribute/property copy. The "." prefix
  // marks a property; the rest are attributes.
  //
  // Keep in sync with the well-known icon fields recognized by fc-icon.ts (see FcIcon.render).
  // The "size" attribute is listed here for explicit dispatch only: it is intentionally absent
  // from the fc-icon render guard, since "size" alone does not identify an icon source.
  private static final String[] PRECEDENCE_ICON_NAMES =
      {"icon", "src", "size", ".symbol", ".ligature", ".char", ".fontFamily", ".iconClass"};

  /**
   * Backing element for this action. It is never attached to the DOM; it carries the attributes,
   * CSS classes/styles ({@link HasStyle}), and theme variants ({@link HasThemeVariant}) that are
   * forwarded onto the rendered {@code <vaadin-button>} when the actions column is built.
   */
  @Getter
  private final Element element = new Element("easy-row-action");

  EasyRowAction(RowActionsManager<T> manager,
      ValueProvider<T, String> labelProvider,
      ValueProvider<T, ? extends AbstractIcon<?>> iconProvider,
      SerializableConsumer<T> actionHandler) {
    if (labelProvider == null && iconProvider == null) {
      throw new IllegalArgumentException("At least one of label or icon must be non-null");
    }
    this.manager = manager;
    this.labelProvider = labelProvider;
    this.iconProvider = iconProvider;
    this.actionHandler = actionHandler;
  }
  
  EasyRowAction(RowActionsManager<T> manager,
      ValueProvider<T, String> labelProvider,
      ValueProvider<T, ? extends AbstractIcon<?>> iconProvider,
      String eventHandler) {
    this(manager, labelProvider, iconProvider, new ClientSideEventHandler<T>(eventHandler));
  }

  @RequiredArgsConstructor
  private final static class ClientSideEventHandler<T> implements SerializableConsumer<T> {

    @NonNull
    final String eventHandler;

    @Override
    public void accept(T t) {
      throw new UnsupportedOperationException();
    }

  }

  private SerializablePredicate<T> visibleWhen;
  private SerializablePredicate<T> enabledWhen;
  private ValueProvider<T, String> tooltipProvider;
  private boolean iconOnly;
  private SerializableFunction<T, ConfirmDialog> confirmDialogFactory;
  private SerializableConsumer<ConfirmDialog> confirmDialogCustomizer;
  private transient boolean confirmPending;

  private void refresh() {
    if (manager != null) {
      manager.refresh();
    }
  }

  /**
   * Sets a predicate that controls whether this action is visible for a given row item.
   *
   * @param predicate a predicate evaluated for each row item; the action is visible when it returns
   *        {@code true}.
   * @return this action, for method chaining
   */
  public EasyRowAction<T> visibleWhen(SerializablePredicate<T> predicate) {
    this.visibleWhen = predicate;
    refresh();
    return this;
  }

  /**
   * Sets a predicate that controls whether this action is enabled for a given row item.
   *
   * @param predicate a predicate evaluated for each row item; the action is enabled when it returns
   *        {@code true}.
   * @return this action, for method chaining
   */
  public EasyRowAction<T> enabledWhen(SerializablePredicate<T> predicate) {
    this.enabledWhen = predicate;
    refresh();
    return this;
  }

  /**
   * Sets a static label for this action, replacing the one given when the action was added.
   *
   * @param label the label text, or {@code null} to remove the label
   * @return this action, for method chaining
   * @throws IllegalArgumentException if {@code label} is {@code null} and the action has no icon
   */
  public EasyRowAction<T> label(String label) {
    return label(Constant.ofNullable(label));
  }

  /**
   * Sets a dynamic label for this action, computed from the row item, replacing the one given when
   * the action was added.
   *
   * @param labelProvider a function that returns the label text for a given row item, or
   *        {@code null} to remove the label
   * @return this action, for method chaining
   * @throws IllegalArgumentException if {@code labelProvider} is {@code null} and the action has no
   *         icon
   */
  public EasyRowAction<T> label(ValueProvider<T, String> labelProvider) {
    if (labelProvider == null && iconProvider == null) {
      throw new IllegalArgumentException("At least one of label or icon must be non-null");
    }
    this.labelProvider = labelProvider;
    refresh();
    return this;
  }

  /**
   * Sets whether the inline button of this action shows only its icon. When {@code true} and the
   * action has an icon, the label is not rendered as button content; it is set as the button's
   * {@code aria-label} instead, and it is still used as the item text in the
   * {@link RowActionsStyle#DROPDOWN DROPDOWN} and {@link RowActionsStyle#CONTEXT_MENU CONTEXT_MENU}
   * styles. It has no effect on actions without an icon. Defaults to {@code false}.
   *
   * @param iconOnly {@code true} to render the inline button with its icon only
   * @return this action, for method chaining
   */
  public EasyRowAction<T> iconOnly(boolean iconOnly) {
    this.iconOnly = iconOnly;
    refresh();
    return this;
  }

  /**
   * Sets a static tooltip for this action.
   *
   * @param tooltip the tooltip text
   * @return this action, for method chaining
   */
  public EasyRowAction<T> tooltip(String tooltip) {
    this.tooltipProvider = Constant.of(tooltip);
    refresh();
    return this;
  }

  /**
   * Sets a dynamic tooltip for this action, computed from the row item.
   *
   * @param tooltipProvider a function that returns the tooltip text for a given row item
   * @return this action, for method chaining
   */
  public EasyRowAction<T> tooltip(ValueProvider<T, String> tooltipProvider) {
    this.tooltipProvider = tooltipProvider;
    refresh();
    return this;
  }

  /**
   * Configures a confirmation dialog with a message (no title) before the action is executed.
   *
   * @param message the confirmation message
   * @return this action, for method chaining
   */
  public EasyRowAction<T> withConfirmation(String message) {
    return withConfirmation(null, message);
  }

  /**
   * Configures a confirmation dialog with both a title and a message before the action is executed.
   *
   * @param title the dialog title
   * @param message the confirmation message
   * @return this action, for method chaining
   */
  public EasyRowAction<T> withConfirmation(String title, String message) {
    return withConfirmation(title, Constant.of(message), "Ok", "Cancel");
  }

  /**
   * Configures a confirmation dialog with a static title, whose message is computed from the row
   * item when the action is clicked.
   *
   * @param title the dialog title, or {@code null} for a dialog without a heading
   * @param messageProvider a function that returns the confirmation message for a given row item
   * @return this action, for method chaining
   */
  public EasyRowAction<T> withConfirmation(String title,
      @NonNull ValueProvider<T, String> messageProvider) {
    return withConfirmation(title, messageProvider, "Ok", "Cancel");
  }

  /**
   * Configures a confirmation dialog with a title, a message and custom texts for the confirm and
   * cancel buttons before the action is executed.
   *
   * @param title the dialog title, or {@code null} for a dialog without a heading
   * @param message the confirmation message
   * @param confirmText the text of the confirm button
   * @param cancelText the text of the cancel button
   * @return this action, for method chaining
   */
  public EasyRowAction<T> withConfirmation(String title, String message,
      @NonNull String confirmText, @NonNull String cancelText) {
    return withConfirmation(title, Constant.of(message), confirmText, cancelText);
  }

  /**
   * Configures a confirmation dialog with a static title and custom texts for the confirm and
   * cancel buttons, whose message is computed from the row item when the action is clicked.
   *
   * @param title the dialog title, or {@code null} for a dialog without a heading
   * @param messageProvider a function that returns the confirmation message for a given row item
   * @param confirmText the text of the confirm button
   * @param cancelText the text of the cancel button
   * @return this action, for method chaining
   */
  public EasyRowAction<T> withConfirmation(String title,
      @NonNull ValueProvider<T, String> messageProvider, @NonNull String confirmText,
      @NonNull String cancelText) {
    confirmDialogFactory = item -> {
      var dialog = new ConfirmDialog();
      dialog.setHeader(title);
      dialog.setText(messageProvider.apply(item));
      dialog.setConfirmText(confirmText);
      dialog.setCancelable(true);
      dialog.setCancelText(cancelText);
      return dialog;
    };
    // Render-neutral (the dialog is built at click time), but refreshed so every fluent setter
    // behaves uniformly. The scheduled rebuild is coalesced with any other pending update.
    refresh();
    return this;
  }

  /**
   * Sets a customizer that is applied to the confirmation dialog each time it is built, after the
   * settings given to {@code withConfirmation}, and before it is opened. Use it to change dialog
   * settings that {@code withConfirmation} does not cover, for example the theme of the confirm
   * button of a destructive action:
   *
   * <pre>{@code
   * action.withConfirmation("Delete person", "Are you sure?", "Delete", "Cancel")
   *     .withConfirmationCustomizer(dialog -> dialog.setConfirmButtonTheme("error primary"));
   * }</pre>
   *
   * <p>The customizer is kept when {@code withConfirmation} is called again, and it can be set
   * before or after it. It has no effect while no confirmation is configured.
   *
   * @param customizer a consumer that receives the confirmation dialog, or {@code null} to remove
   *        the current customizer
   * @return this action, for method chaining
   */
  public EasyRowAction<T> withConfirmationCustomizer(
      SerializableConsumer<ConfirmDialog> customizer) {
    this.confirmDialogCustomizer = customizer;
    // Render-neutral, but refreshed for consistency with the other fluent setters.
    refresh();
    return this;
  }

  /**
   * Removes this action from the grid's actions column. The column is re-rendered on the next
   * {@code beforeClientResponse} cycle; if no actions remain the column is hidden. Calling
   * {@code remove()} on an action that was never registered, or that has already been removed,
   * is a no-op.
   */
  public void remove() {
    if (manager != null) {
      var manager = this.manager;
      this.manager = null;
      manager.removeRowAction(this);
    }
  }

  boolean isVisible(T item) {
    return visibleWhen == null || visibleWhen.test(item);
  }

  boolean isEnabled(T item) {
    return enabledWhen == null || enabledWhen.test(item);
  }

  String getLabel(T item) {
    return labelProvider != null ? labelProvider.apply(item) : null;
  }

  AbstractIcon<?> getIcon(T item) {
    return iconProvider != null ? iconProvider.apply(item) : null;
  }

  /**
   * Builds the confirmation dialog for the given row item, or returns {@code null} when no
   * confirmation is configured. The dialog is created on every call, since its message may be
   * derived from the item. The confirmation customizer, if any, is applied to the new dialog.
   */
  ConfirmDialog getConfirmDialog(T item) {
    if (confirmDialogFactory == null) {
      return null;
    }
    ConfirmDialog dialog = confirmDialogFactory.apply(item);
    if (confirmDialogCustomizer != null) {
      confirmDialogCustomizer.accept(dialog);
    }
    return dialog;
  }

  void execute(T item) {
    // Server-side guard: reject the click if the item no longer satisfies visibleWhen/enabledWhen.
    // The client-side conditional rendering and ?disabled binding prevent most clicks, but this
    // closes the gap for race conditions and devtools manipulation: the per-row server function is
    // registered for every item, so an invisible/disabled action remains reachable via a crafted RPC.
    if (!isVisible(item) || !isEnabled(item)) {
      return;
    }
    if (confirmDialogFactory != null) {
      // Prevent multiple dialogs from stacking on rapid clicks.
      if (confirmPending) {
        return;
      }
      confirmPending = true;
      // Reset the flag if building, wiring, or opening the dialog fails; otherwise the action
      // would stay blocked for the rest of the session.
      try {
        ConfirmDialog dialog = getConfirmDialog(item);
        dialog.addConfirmListener(e -> {
          if (isVisible(item) && isEnabled(item)) {
            actionHandler.accept(item);
          }
        });
        // Reset on any close path: confirm, cancel, or programmatic dialog.close()
        if (ADD_OPENED_CHANGE_LISTENER != null) {
          @SuppressWarnings({"rawtypes"})
          ComponentEventListener l = e -> {
            if (!dialog.isOpened()) {
              confirmPending = false;
            }
          };
          try {
            ADD_OPENED_CHANGE_LISTENER.invoke(dialog, l);
          } catch (ReflectiveOperationException ex) {
            throw new RuntimeReflectiveOperationException(ex);
          }
        } else {
          dialog.getElement().addEventListener("opened-changed", e -> confirmPending = false)
              .setFilter("event.detail.value === false");
        }
        dialog.open();
      } catch (RuntimeException ex) {
        confirmPending = false;
        throw ex;
      }
    } else {
      actionHandler.accept(item);
    }
  }

  void updateRenderer(LitRendererBuilder<T> renderer) {

    // Wrap the entire button in a visibility guard; renders nothing when visibleWhen returns false
    renderer.withCondition(visibleWhen, () -> {

      // Open the <vaadin-button> element that represents this action in the row
      renderer.tag("vaadin-button", () -> {
        if (enabledWhen != null) {
          // Bind disabled to the inverse of enabledWhen so the button grays out when the predicate is false
          renderer.bindBoolean("disabled", t -> !enabledWhen.test(t));
        }

        // Forward all attributes/properties set on this action's element (e.g. CSS classes) except the two handled below.
        // Only exclude "title" if there's a tooltip provider; otherwise preserve manually-set title attributes.
        // Likewise, only exclude "aria-label" when it is bound from the label of an icon-only button.
        boolean labelAsAriaLabel = isRenderedIconOnly() && labelProvider != null;
        List<String> excluded = new ArrayList<>(List.of("theme"));
        if (tooltipProvider != null) {
          excluded.add("title");
        }
        if (labelAsAriaLabel) {
          excluded.add("aria-label");
        }
        renderer.copyAllAttributesAndPropertiesExcept(this, excluded.toArray(String[]::new));
        // Bind the title attribute per-item so tooltip text can vary by row (only if a provider is set)
        if (tooltipProvider != null) {
          renderer.bind("title", tooltipProvider);
        }
        // Expose the label as the accessible name when it is not rendered as button content
        if (labelAsAriaLabel) {
          renderer.bind("aria-label", labelProvider);
        }
        // Set the theme attribute statically; getTheme() appends "icon" when the button is icon-only
        renderer.set("theme", getTheme());

        if (actionHandler instanceof ClientSideEventHandler c) {
          renderer.event("click", c.eventHandler);
        } else if (actionHandler != null) {
          // Wire the DOM click event to the server-side function
          int fn = renderer.withFunction((item, args) -> execute(item));
          renderer.event("click", fn);
        }

        if (iconProvider instanceof Constant) {
          var icon = iconProvider.apply(null);
          if (icon != null) {
            renderer.tag("vaadin-icon", () -> {
              renderer.copyAttributes(icon, PRECEDENCE_ICON_NAMES);
              renderer.copyAllAttributesAndPropertiesExcept(icon, PRECEDENCE_ICON_NAMES);
            });
          }
        } else if (iconProvider != null) {
          // Open an <fc-icon> child to render the icon; the icon element is evaluated per item
          renderer.tag("fc-icon", () -> {
            // Spread the icon's relevant attributes/properties (src, ligature, etc.) onto the element
            renderer.spreadAllAttributesAndProperties(iconProvider);
          });
        }

        // Render the label text as button content, unless the button is icon-only
        if (!isRenderedIconOnly()) {
          renderer.addContent(labelProvider);
        }
      });
    });
  }

  /**
   * Returns whether the inline button shows only its icon: an icon is configured and either there
   * is no label or {@link #iconOnly(boolean)} is enabled.
   */
  private boolean isRenderedIconOnly() {
    return iconProvider != null && (labelProvider == null || iconOnly);
  }

  /**
   * Returns the {@code theme} attribute value for this action's {@code <vaadin-button>}, combining
   * any user-set theme variants (e.g. {@code "primary"}) with {@code "icon"} when the button is
   * icon-only (see {@link #isRenderedIconOnly()}). Returns {@code null} when no theme variant
   * applies.
   */
  String getTheme() {
    String theme = getElement().getAttribute("theme");
    if (isRenderedIconOnly()) {
      theme = theme == null || theme.isEmpty() ? "icon" : theme + " icon";
    }
    return theme == null || theme.isEmpty() ? null : theme;
  }

}
