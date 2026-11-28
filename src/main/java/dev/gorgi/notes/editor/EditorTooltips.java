package dev.gorgi.notes.editor;

import javafx.geometry.Pos;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.stage.Window;
import javafx.util.Duration;

/** A toolbar hint anchored below its control, with an optional keyboard shortcut. */
final class EditorTooltips extends Tooltip {
  private final Control control;

  private EditorTooltips(Control control, String label, String shortcut) {
    super(shortcut == null ? label : label + " (" + shortcut + ")");
    this.control = control;
    var caption = new Label(label);
    caption.getStyleClass().add("editor-tip-label");
    var content = new HBox(4, caption);
    content.setAlignment(Pos.CENTER_LEFT);
    if (shortcut != null) {
      var keycap = new Label(shortcut);
      keycap.getStyleClass().add("editor-tip-shortcut");
      content.getChildren().add(keycap);
    }
    setGraphic(content);
    setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
    getStyleClass().add("editor-tool-tooltip");
    setShowDelay(Duration.millis(150));
    setHideDelay(Duration.ZERO);
  }

  static void install(Control control, String label, String shortcut) {
    control.setTooltip(new EditorTooltips(control, label, shortcut));
    if (control.getAccessibleText() == null) {
      control.setAccessibleText(label);
    }
  }

  @Override
  public void show(Window owner, double x, double y) {
    var bounds = control.localToScreen(control.getLayoutBounds());
    if (bounds == null || isShowing()) {
      return;
    }
    // Showing against the control also supplies its theme and hides the tip if it overflows.
    super.show(control, bounds.getCenterX(), bounds.getMaxY() + 4);
    setAnchorX(bounds.getCenterX() - getWidth() / 2);
  }
}
