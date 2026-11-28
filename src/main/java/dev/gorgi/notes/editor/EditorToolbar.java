package dev.gorgi.notes.editor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import javafx.geometry.Orientation;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.Separator;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Spinner;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;

/** A single row of editor commands with a shared overflow and view menu. */
final class EditorToolbar extends HBox {
  private record Tool(Region control, MenuItem menuItem) {}

  private final List<Tool> tools = new ArrayList<>();
  private final Map<KeyCombination, Button> shortcuts = new LinkedHashMap<>();
  private final MenuButton more = new MenuButton("More", ToolbarIcon.MORE.graphic());
  private final SeparatorMenuItem viewSeparator = new SeparatorMenuItem();
  private final ToggleGroup modes = new ToggleGroup();
  private final Button image;
  private int visibleCount = -1;

  EditorToolbar(
      Consumer<String> format,
      Runnable checklist,
      Consumer<String> changeMode,
      Spinner<Integer> fontSize,
      CheckBox completion) {
    setId("editor-toolbar");
    getStyleClass().add("format-toolbar");
    setMinWidth(0);

    button("bold", "Bold", ToolbarIcon.BOLD, "Shortcut+B", () -> format.accept("bold"));
    button("italic", "Italic", ToolbarIcon.ITALIC, "Shortcut+I", () -> format.accept("italic"));
    button(
        "strikethrough",
        "Strikethrough",
        ToolbarIcon.STRIKETHROUGH,
        null,
        () -> format.accept("strikeThrough"));
    button("heading", "Heading", ToolbarIcon.HEADING, null, () -> format.accept("heading"));
    divider();
    button("link", "Link", ToolbarIcon.LINK, null, () -> format.accept("link"));
    image = button("image", "Insert image", ToolbarIcon.IMAGE, "Shortcut+Shift+I", () -> {});
    image.setDisable(true);
    divider();
    button(
        "bullets",
        "Unordered list",
        ToolbarIcon.BULLETS,
        "Shortcut+8",
        () -> format.accept("insertUnorderedList"));
    button(
        "numbered-list",
        "Numbered list",
        ToolbarIcon.NUMBERED_LIST,
        "Shortcut+Shift+7",
        () -> format.accept("insertOrderedList"));
    button("checklist", "Task list", ToolbarIcon.CHECKLIST, "Shortcut+Shift+L", checklist);
    divider();
    button(
        "quote", "Quote", ToolbarIcon.QUOTE, "Shortcut+Shift+Period", () -> format.accept("quote"));
    button("code-block", "Code", ToolbarIcon.CODE, "Shortcut+E", () -> format.accept("code"));
    button("flowchart", "Flowchart", ToolbarIcon.FLOWCHART, null, () -> format.accept("flowchart"));
    divider();
    var menuSize = new Spinner<Integer>(fontSize.getValueFactory());
    var sizeItem = new CustomMenuItem(fontControl(menuSize), false);
    sizeItem.setText("Text size");
    sizeItem.setId("overflow-font-size");
    addTool(fontControl(fontSize), sizeItem);
    if (completion != null) {
      var done = new CheckMenuItem(completion.getText());
      done.selectedProperty().bindBidirectional(completion.selectedProperty());
      done.setId("overflow-task-done");
      addTool(completion, done);
      EditorTooltips.install(completion, "Task complete", null);
    }

    more.setId("editor-more");
    more.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
    more.setAccessibleText("More formatting and editor views");
    more.setFocusTraversable(true);
    more.getStyleClass().add("editor-more");
    EditorTooltips.install(more, "More options", null);
    more.getItems()
        .addAll(
            viewSeparator,
            view("Text", "Read", ToolbarIcon.TEXT, changeMode),
            view("Markdown", "Write", ToolbarIcon.MARKDOWN, changeMode),
            view("Split view", "Split", ToolbarIcon.SPLIT, changeMode));
    getChildren().add(more);
    selectMode("Read");
  }

  private Button button(
      String id, String label, ToolbarIcon icon, String shortcut, Runnable action) {
    var button = new Button(label, icon.graphic());
    button.setId("format-" + id);
    button.getStyleClass().add("format-button");
    button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
    button.setAccessibleText(label);
    button.setFocusTraversable(false);
    button.setOnAction(event -> action.run());
    var keys = shortcut == null ? null : KeyCombination.valueOf(shortcut);
    if (keys != null) {
      shortcuts.put(keys, button);
    }
    EditorTooltips.install(button, label, keys == null ? null : keys.getDisplayText());

    var item = new MenuItem(label, icon.graphic());
    item.setId("overflow-" + id);
    item.disableProperty().bind(button.disableProperty());
    item.setOnAction(event -> button.fire());
    addTool(button, item);
    return button;
  }

  private void addTool(Region control, MenuItem item) {
    tools.add(new Tool(control, item));
    getChildren().add(control);
    more.getItems().add(item);
  }

  private void divider() {
    var divider = new Separator(Orientation.VERTICAL);
    divider.getStyleClass().add("format-divider");
    tools.add(new Tool(divider, null));
    getChildren().add(divider);
  }

  private static HBox fontControl(Spinner<Integer> size) {
    size.setEditable(true);
    size.getStyleClass().add("editor-font-size");
    size.setAccessibleText("Writing and preview text size in pixels");
    size.setPrefWidth(76);
    size.setMinWidth(70);
    size.getEditor().setOnAction(event -> commitSize(size));
    size.getEditor()
        .focusedProperty()
        .addListener(
            (obs, old, focused) -> {
              if (!focused) {
                commitSize(size);
              }
            });
    EditorTooltips.install(size, "Text size", null);
    var label = new Label("Text size");
    label.setLabelFor(size);
    var control = new HBox(4, label, size);
    control.getStyleClass().add("editor-font-control");
    return control;
  }

  private static void commitSize(Spinner<Integer> size) {
    size.commitValue();
    // Restore a normalized value even when the user entered invalid text.
    size.cancelEdit();
  }

  void handleShortcut(KeyEvent event, BooleanSupplier editingText) {
    if (!event.isShortcutDown()) {
      return;
    }
    for (var shortcut : shortcuts.entrySet()) {
      var button = shortcut.getValue();
      if (shortcut.getKey().match(event) && !button.isDisabled() && editingText.getAsBoolean()) {
        button.fire();
        event.consume();
        return;
      }
    }
  }

  @Override
  protected void layoutChildren() {
    // Measure the themed controls at their current font size and reserve the ellipsis first.
    double remaining =
        getWidth() - snappedLeftInset() - snappedRightInset() - snapSizeX(more.prefWidth(-1));
    int count = 0;
    for (var tool : tools) {
      remaining -= snapSpaceX(getSpacing()) + snapSizeX(tool.control().prefWidth(-1));
      if (remaining < 0) {
        break;
      }
      count++;
    }
    if (count > 0 && tools.get(count - 1).menuItem() == null) {
      count--;
    }
    if (count != visibleCount) {
      for (int i = 0; i < tools.size(); i++) {
        var tool = tools.get(i);
        boolean inline = i < count;
        tool.control().setVisible(inline);
        tool.control().setManaged(inline);
        if (tool.menuItem() != null) {
          tool.menuItem().setVisible(!inline);
        }
      }
      viewSeparator.setVisible(count < tools.size());
      visibleCount = count;
    }
    super.layoutChildren();
  }

  void setOnInsertImage(Runnable action) {
    image.setDisable(action == null);
    image.setOnAction(action == null ? null : event -> action.run());
  }

  void selectMode(String mode) {
    modes.getToggles().stream()
        .filter(toggle -> mode.equals(toggle.getUserData()))
        .findFirst()
        .ifPresent(modes::selectToggle);
  }

  private RadioMenuItem view(String label, String mode, ToolbarIcon icon, Consumer<String> action) {
    var item = new RadioMenuItem(label, icon.graphic());
    item.setId("editor-view-" + mode.toLowerCase(Locale.ROOT));
    item.setUserData(mode);
    item.setToggleGroup(modes);
    item.setOnAction(event -> action.accept(mode));
    return item;
  }
}
