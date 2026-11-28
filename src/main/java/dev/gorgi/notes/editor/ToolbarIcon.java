package dev.gorgi.notes.editor;

import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;

/**
 * Vector graphics shared by formatting buttons and their overflow menu entries. The Material
 * artwork is attributed in the adjacent packaged resource {@code material-icons-LICENSE.txt}.
 */
enum ToolbarIcon {
  BOLD(
      "M15.6 10.79c.97-.67 1.65-1.77 1.65-2.79 0-2.26-1.75-4-4-4H7v14h7.04"
          + "c2.09 0 3.71-1.7 3.71-3.79 0-1.52-.86-2.82-2.15-3.42zM10 6.5h3"
          + "c.83 0 1.5.67 1.5 1.5s-.67 1.5-1.5 1.5h-3v-3zm3.5 9H10v-3h3.5"
          + "c.83 0 1.5.67 1.5 1.5s-.67 1.5-1.5 1.5z"),
  ITALIC("M10 4v3h2.21l-3.42 8H6v3h8v-3h-2.21l3.42-8H18V4z"),
  STRIKETHROUGH(
      "M6.85 7.08C6.85 4.37 9.45 3 12.24 3c1.64 0 3 .49 3.9 1.28"
          + "c.77 .65 1.46 1.73 1.46 3.24h-3.01c0-.31-.05-.59-.15-.85"
          + "c-.29-.86-1.2-1.28-2.25-1.28c-1.86 0-2.34 1.02-2.34 1.7"
          + "c0 .48 .25 .88 .74 1.21C10.97 8.55 11.36 8.78 12 9H7.39"
          + "C7.18 8.66 6.85 8.11 6.85 7.08zM21 12v-2H3v2h9.62"
          + "c1.15 .45 1.96 .75 1.96 1.97c0 1-.81 1.67-2.28 1.67"
          + "c-1.54 0-2.93-.54-2.93-2.51H6.4c0 .55 .08 1.13 .24 1.58"
          + "c.81 2.29 3.29 3.3 5.67 3.3c2.27 0 5.3-.89 5.3-4.05"
          + "c0-.3-.01-1.16-.48-1.94H21V12z"),
  HEADING("M10 19h4v-3h-4v3zM5 4v3h5v3h4V7h5V4H5zM3 14h18v-2H3v2z"),
  LINK("M6 10L10 6M5 7L3 9a2.8 2.8 0 0 0 4 4l2-2M7 5l2-2a2.8 2.8 0 0 1 4 4l-2 2", false),
  IMAGE("M2 3H14V13H2ZM2 11L6 7L10 11L12 9L14 11M11 5H11.01", false),
  BULLETS("M2 4H2.01M2 8H2.01M2 12H2.01M6 4H14M6 8H14M6 12H14", false),
  NUMBERED_LIST("M1 2H2V6M1 6H3M1 10C1 8 4 8 3 10L1 13H4M7 4H14M7 11H14", false),
  CHECKLIST("M2 3H12V13H2ZM5 7L7 9L14 2", false),
  QUOTE("M6 17h3l2-4V7H5v6h3zm8 0h3l2-4V7h-6v6h3z"),
  CODE(
      "M9.4 16.6L4.8 12l4.6-4.6L8 6l-6 6 6 6 1.4-1.4zm5.2 0l4.6-4.6-4.6-4.6"
          + "L16 6l6 6-6 6-1.4-1.4z"),
  FLOWCHART(
      "M6 9.99h2v7H6zm8 3h2v4h-2zm-4-6h2v10h-2zM20 7V4h-2v3h-3v2h3v3h2V9h3V7z"
          + "m-2 12H4V5h12V3H4c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2v-5h-2v5z"),
  TEXT(
      "M14.17 5L19 9.83V19H5V5L14.17 5L14.17 5M14.17 3H5C3.9 3 3 3.9 3 5v14"
          + "c0 1.1 .9 2 2 2h14c1.1 0 2-.9 2-2V9.83c0-.53-.21-1.04-.59-1.41l-4.83-4.83"
          + "C15.21 3.21 14.7 3 14.17 3L14.17 3zM7 15h10v2H7V15z"
          + "M7 11h10v2H7V11zM7 7h7v2H7V7z"),
  MARKDOWN("M1 13V3l3.2 5.5L7.4 3v10M10.3 3h1.3c2.5 0 3.8 1.8 3.8 5s-1.3 5-3.8 5h-1.3z", false),
  SPLIT("M3 15h8v-2H3v2zm0 4h8v-2H3v2zm0-8h8V9H3v2zm0-6v2h8V5H3zm10 0h8v14h-8V5z"),
  MORE(
      "M4 10.5a1.5 1.5 0 1 0 0 3a1.5 1.5 0 1 0 0-3z"
          + "m8 0a1.5 1.5 0 1 0 0 3a1.5 1.5 0 1 0 0-3z"
          + "m8 0a1.5 1.5 0 1 0 0 3a1.5 1.5 0 1 0 0-3z");

  private final String path;
  private final boolean filled;

  ToolbarIcon(String path) {
    this(path, true);
  }

  ToolbarIcon(String path, boolean filled) {
    this.path = path;
    this.filled = filled;
  }

  Node graphic() {
    var shape = new SVGPath();
    shape.setContent(path);
    shape.getStyleClass().add("editor-tool-icon");
    if (filled) {
      shape.getStyleClass().add("editor-tool-filled");
      // The Material paths use a 24-unit grid. The original line icons use a 16-unit grid.
      shape.setScaleX(20.0 / 24);
      shape.setScaleY(20.0 / 24);
    }
    var box = new StackPane(shape);
    box.setMinSize(18, 18);
    box.setPrefSize(18, 18);
    box.setMaxSize(18, 18);
    box.setMouseTransparent(true);
    return box;
  }
}
