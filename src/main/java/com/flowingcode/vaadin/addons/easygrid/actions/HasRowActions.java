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

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.dependency.CssImport;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.dependency.Uses;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.icon.AbstractIcon;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.IconFactory;
import com.vaadin.flow.function.SerializableConsumer;
import com.vaadin.flow.function.ValueProvider;
import lombok.NonNull;

/**
 * Mixin interface that adds a configurable row-actions column to a {@link Grid}. Implemented by
 * {@code EasyGrid}, it provides fluent {@code default} methods to register per-row actions (the
 * {@code addRowAction} family), choose how they are presented
 * ({@link #setRowActionsStyle(RowActionsStyle)}), and set default theme variants
 * ({@link #setDefaultRowActionVariants(ButtonVariant...)}). Every method delegates to the backing
 * {@link RowActionsManager} returned by {@link #getRowActionsManager()}.
 *
 * @param <T> the grid bean type
 * @author Javier Godoy / Flowing Code
 */
@CssImport(value = "./fc-dynamic-buttons.css")
@JsModule("./fc-icon.ts")
@Uses(Button.class)
@Uses(ConfirmDialog.class)
public interface HasRowActions<T> {

  /**
   * Returns the {@code RowActionsManager} that backs this grid's actions column. Every other method
   * of this interface is a {@code default} method that delegates to it.
   *
   * @return the row actions manager, never {@code null}
   * @apiNote This is a Service Provider Interface (SPI) method: it exists so that classes which
   *          <em>implement</em> {@code HasRowActions} (such as {@code EasyGrid}) can supply the
   *          backing manager. Application code should not call it directly; configure row actions
   *          through the grid's own methods (e.g. {@code addRowAction(...)},
   *          {@code setRowActionsStyle(...)}).
   */
  RowActionsManager<T> getRowActionsManager();

  /**
   * Adds a label-only row action that invokes {@code handler} when clicked.
   *
   * @param label the button label
   * @param handler the action to execute when clicked
   * @return the registered action
   */
  default EasyRowAction<T> addRowAction(@NonNull String label,
      @NonNull SerializableConsumer<T> handler) {
    return addRowAction(label, (ValueProvider<T,Icon>) null, handler);
  }

  /**
   * Adds a row action with a static label and icon that invokes {@code handler} when clicked.
   * Either {@code label} or {@code icon} may be {@code null}, but not both.
   *
   * @param label the button label, or {@code null} for icon-only
   * @param icon the button icon, or {@code null} for label-only
   * @param handler the action to execute when clicked
   * @return the registered action
   */
  default EasyRowAction<T> addRowAction(
      String label,
      Icon icon,
      @NonNull SerializableConsumer<T> handler) {
    return addRowAction(label, Constant.ofNullable(icon), handler);
  }

  /**
   * Adds an icon-only row action that invokes {@code handler} when clicked.
   *
   * @param icon the button icon
   * @param handler the action to execute when clicked
   * @return the registered action
   */
  default EasyRowAction<T> addRowAction(
      @NonNull Icon icon,
      @NonNull SerializableConsumer<T> handler) {
    return addRowAction(null, icon, handler);
  }

  /**
   * Adds a row action with a static label and an icon created from {@code iconFactory} that
   * invokes {@code handler} when clicked. {@code label} may be {@code null} for icon-only.
   *
   * @param label the button label, or {@code null} for icon-only
   * @param iconFactory factory used to create the button icon
   * @param handler the action to execute when clicked
   * @return the registered action
   */
  default EasyRowAction<T> addRowAction(
      String label,
      @NonNull IconFactory iconFactory,
      @NonNull SerializableConsumer<T> handler) {
    return addRowAction(label, iconFactory.create(), handler);
  }

  /**
   * Adds an icon-only row action whose icon is created from {@code iconFactory} that invokes
   * {@code handler} when clicked.
   *
   * @param iconFactory factory used to create the button icon
   * @param handler the action to execute when clicked
   * @return the registered action
   */
  default EasyRowAction<T> addRowAction(
      @NonNull IconFactory iconFactory,
      @NonNull SerializableConsumer<T> handler) {
    return addRowAction(null, iconFactory.create(), handler);
  }

  /**
   * Adds an icon-only row action whose icon is computed per row from {@code iconProvider} that
   * invokes {@code handler} when clicked.
   *
   * @param <ICON> the icon type
   * @param iconProvider per-row provider for the button icon
   * @param handler the action to execute when clicked
   * @return the registered action
   */
  default <ICON extends AbstractIcon<ICON>> EasyRowAction<T> addRowAction(
      @NonNull ValueProvider<T, ICON> iconProvider,
      @NonNull SerializableConsumer<T> handler) {
    return addRowAction(null, iconProvider, handler);
  }

  /**
   * Adds a row action with a static label and a per-row icon that invokes {@code handler} when
   * clicked. Either {@code label} or {@code iconProvider} may be {@code null}, but not both.
   *
   * @param <ICON> the icon type
   * @param label the button label, or {@code null} for icon-only
   * @param iconProvider per-row provider for the button icon, or {@code null} for label-only
   * @param handler the action to execute when clicked
   * @return the registered action
   */
  default <ICON extends AbstractIcon<ICON>> EasyRowAction<T> addRowAction(
      String label,
      ValueProvider<T, ICON> iconProvider,
      @NonNull SerializableConsumer<T> handler) {
    return getRowActionsManager().addRowAction(Constant.ofNullable(label), iconProvider, handler);
  }

  /**
   * Sets the style used to present row actions: inline buttons, a dropdown overflow menu, or a
   * right-click context menu.
   *
   * @param style the row actions style
   */
  default void setRowActionsStyle(@NonNull RowActionsStyle style) {
    getRowActionsManager().setRowActionsStyle(style);
  }

  /**
   * Replaces the active row-actions renderer. The current renderer is cleaned up before the new
   * one is installed, and a rebuild is scheduled for the next {@code beforeClientResponse} cycle.
   *
   * @param renderer the new renderer to use
   */
  default void setRowActionsRenderer(RowActionsRenderer<T> renderer) {
    getRowActionsManager().setRenderer(renderer);
  }

  /**
   * Returns the {@code Grid.Column} that hosts the actions, or {@code null} if the active renderer
   * does not use a column (e.g. a context-menu renderer). For column-based renderers the column is
   * created on demand, hidden when no actions are registered, and made visible automatically when
   * the first action is added.
   *
   * @return the actions column, or {@code null} if the active renderer does not use a column
   */
  default Grid.Column<T> getActionsColumn() {
    return getRowActionsManager().getActionsColumn();
  }

  /**
   * Sets the theme variants that will be applied upon creation to all row actions added after this
   * call. Pass no arguments (or {@code null}) to clear the default variants.
   *
   * @param variants the variants to apply to each new action
   */
  default void setDefaultRowActionVariants(ButtonVariant... variants) {
    getRowActionsManager().setDefaultRowActionVariants(variants);
  }

  /**
   * Schedules a renderer rebuild on the next {@code beforeClientResponse} cycle. The fluent
   * configuration methods of {@link EasyRowAction} ({@code label}, {@code iconOnly},
   * {@code visibleWhen}, {@code enabledWhen}, {@code tooltip}, {@code withConfirmation},
   * {@code withConfirmationCustomizer}) schedule this automatically, so an explicit call is only
   * needed after changing an action's styling or theme variants (e.g. {@code addClassName},
   * {@code getStyle()}, {@code addThemeVariants}), which are not applied automatically. Any
   * previously scheduled rebuild is cancelled and replaced.
   */
  default void refreshRowActions() {
    getRowActionsManager().refresh();
  }

}
