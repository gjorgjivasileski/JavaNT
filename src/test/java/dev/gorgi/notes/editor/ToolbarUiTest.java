package dev.gorgi.notes.editor;

import static org.junit.jupiter.api.Assertions.*;

import dev.gorgi.notes.markdown.TaskLinks;
import dev.gorgi.notes.model.Workspace;
import dev.gorgi.notes.theme.Theme;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.concurrent.Worker;
import javafx.geometry.Pos;
import javafx.event.ActionEvent;
import javafx.scene.AccessibleAction;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.Spinner;
import javafx.scene.control.SplitPane;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.web.WebView;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/** Opt-in checks through real JavaFX/WebKit controls, using no personal notebook. */
@EnabledIfSystemProperty(named = "notes.toolbarUiTest", matches = "true")
class ToolbarUiTest {
  private static final String IMAGE =
      "data:image/png;base64,"
          + "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+ip1sAAAAASUVORK5CYII=";
  private static final List<String> FORMAT_COMMANDS =
      List.of(
          "bold", "italic", "strikethrough", "heading", "link", "image", "bullets",
          "numbered-list", "checklist", "quote", "code-block", "flowchart");
  private final List<NoteEditor> editors = new ArrayList<>();
  private ExecutorService rendering;
  private Stage stage;

  @BeforeAll
  static void startToolkit() throws Exception {
    var ready = new CountDownLatch(1);
    Platform.startup(
        () -> {
          Platform.setImplicitExit(false);
          ready.countDown();
        });
    assertTrue(ready.await(10, TimeUnit.SECONDS));
  }

  @BeforeEach
  void openWindow() throws Exception {
    rendering = Executors.newSingleThreadExecutor();
    stage = fx(Stage::new);
  }

  @AfterEach
  void closeWindow() throws Exception {
    fx(
        () -> {
          editors.forEach(NoteEditor::dispose);
          stage.hide();
          return null;
        });
    rendering.shutdownNow();
  }

  @AfterAll
  static void stopToolkit() {
    Platform.exit();
  }

  @Test
  void defaultsToTextAndCommitsPendingEditsWhenSwitchingViews() throws Exception {
    var note =
        new AtomicReference<>(
            new Workspace.Note("note", "Test", "collection", "First paragraph\n"));
    var editor =
        fx(
            () ->
                show(
                    new NoteEditor(
                        note.get(), List.of(), Theme.fallback(), rendering, note::set, url -> {})));
    awaitText(editor, "First paragraph");
    fx(
        () -> {
          assertEquals(
              List.of("Text", "Markdown", "Split view"),
              more(editor).getItems().stream()
                  .filter(RadioMenuItem.class::isInstance)
                  .map(MenuItem::getText)
                  .toList());
          assertTrue(((RadioMenuItem) menu(editor, "Text")).isSelected());
          for (String name : List.of("Text", "Markdown", "Split view")) {
            assertNotNull(menu(editor, name).getGraphic(), name);
          }
          assertEquals(1, split(editor).getItems().size());
          assertNotNull(editor.lookup("#markdown-preview"));
          assertNull(editor.lookup("#markdown-source"));
          assertTrue(editor.lookupAll(".mode-button").isEmpty());
          selectParagraph(editor);
          preview(editor)
              .getEngine()
              .executeScript(
                  "document.execCommand('insertText',false,'Changed in text"
                      + " view');document.dispatchEvent(new Event('input',{bubbles:true}));");
          menu(editor, "Markdown").fire();
          assertEquals("Changed in text view\n", editor.source().getText());
          assertEquals(editor.markdown(), note.get().markdown());
          assertNull(editor.lookup("#markdown-preview"));
          editor.source().setText("Changed in Markdown\n");
          menu(editor, "Split view").fire();
          assertEquals(2, split(editor).getItems().size());
          assertTrue(((RadioMenuItem) menu(editor, "Split view")).isSelected());
          return null;
        });
    awaitText(editor, "Changed in Markdown");
    fx(
        () -> {
          menu(editor, "Text").fire();
          assertNotNull(editor.lookup("#markdown-preview"));
          assertNull(editor.lookup("#markdown-source"));
          assertEquals("Changed in Markdown\n", note.get().markdown());
          assertThrows(IllegalArgumentException.class, () -> editor.setMode("invalid"));
          assertTrue(((RadioMenuItem) menu(editor, "Text")).isSelected());
          return null;
        });
  }

  @Test
  void formatsTheActiveSurfaceAndCreatesTasksFromText() throws Exception {
    var linked = new AtomicReference<TaskLinks.Change>();
    var editor =
        fx(
            () ->
                show(
                    new NoteEditor(
                        new Workspace.Note("note", "Test", "collection", "Format this paragraph\n"),
                        List.of(),
                        Theme.fallback(),
                        rendering,
                        note -> {},
                        url -> {},
                        linked::set,
                        id -> true)));
    awaitText(editor, "Format this paragraph");
    fx(
        () -> {
          selectParagraph(editor);
          button(editor, "bold").fire();
          menu(editor, "Markdown").fire();
          assertTrue(editor.markdown().contains("**Format this paragraph**"));
          editor.source().setText("Strike this text\n");
          editor.source().selectRange(0, "Strike this text".length());
          button(editor, "strikethrough").fire();
          assertTrue(editor.markdown().contains("~~Strike this text~~"));
          editor.source().setText("Quote this paragraph\n");
          menu(editor, "Text").fire();
          menu(editor, "Split view").fire();
          return null;
        });
    awaitText(editor, "Quote this paragraph");
    fx(
        () -> {
          resizeEditor(editor, 230);
          selectParagraph(editor);
          assertTrue(more(editor).isFocusTraversable());
          more(editor).requestFocus();
          more(editor).show();
          assertTrue(more(editor).isShowing());
          menu(editor, "Quote").getStyleableNode().executeAccessibleAction(AccessibleAction.FIRE);
          more(editor).hide();
          editor.flushPendingEdits();
          assertTrue(
              editor.markdown().contains("> Quote this paragraph"),
              "The overflow action formats the selected preview paragraph");
          menu(editor, "Markdown").fire();
          resizeEditor(editor, 900);
          editor.source().setText("Task from text view\n");
          menu(editor, "Text").fire();
          return null;
        });
    awaitText(editor, "Task from text view");
    fx(
        () -> {
          selectParagraph(editor);
          button(editor, "checklist").fire();
          assertNotNull(linked.get());
          assertEquals("Task from text view", linked.get().text());
          assertTrue(editor.markdown().contains("<!-- task:" + linked.get().id() + " -->"));
          return null;
        });
  }

  @Test
  void taskDetailsImagesAndControlsWorkInLightAndDarkThemes() throws Exception {
    var task = new AtomicReference<>(new Workspace.Todo("task", "Task", false));
    var editor =
        fx(
            () ->
                show(
                    NoteEditor.forTask(
                        task.get(),
                        Theme.fallback(),
                        rendering,
                        task::set,
                        url -> {},
                        change -> {},
                        id -> true)));
    awaitText(editor, "");
    fx(
        () -> {
          assertTrue(((RadioMenuItem) menu(editor, "Text")).isSelected());
          preview(editor).requestFocus();
          preview(editor)
              .getEngine()
              .executeScript(
                  "document.body.focus();document.execCommand('insertText',false,'Task"
                      + " details');document.dispatchEvent(new Event('input',{bubbles:true}));");
          menu(editor, "Markdown").fire();
          assertTrue(task.get().markdown().contains("Task details"));
          ((CheckBox) editor.lookup("#task-done")).fire();
          assertTrue(task.get().done());
          menu(editor, "Text").fire();
          editor.setOnInsertImage(
              () -> editor.insertImage(new EmbeddedImage("test.png", IMAGE, 16, 16)));
          button(editor, "image").fire();
          assertTrue(editor.markdown().contains(IMAGE));
          return null;
        });
    awaitText(editor, "Task details");
    fx(
        () -> {
          assertTrue(
              preview(editor).getEngine().getDocument().getElementsByTagName("img").getLength()
                  > 0);
          @SuppressWarnings("unchecked")
          var size = (Spinner<Integer>) editor.lookup("#editor-font-size");
          size.getValueFactory().setValue(20);
          assertEquals(
              20 / Workspace.DEFAULT_EDITOR_FONT_SIZE, preview(editor).getFontScale(), .001);
          assertTrue(editor.source().getStyle().contains("20.0px"));
          saveScreenshot(editor.snapshot(null, null), Path.of("target/toolbar-light.png"));
          var dark =
              new Theme(
                  "#0e1113",
                  "#181c1f",
                  "#30373d",
                  "#d7dadc",
                  "#829098",
                  "#81a2be",
                  "#2a3236",
                  "SansSerif");
          Application.setUserAgentStylesheet(dark.userAgentStylesheet());
          stage.getScene().getRoot().setStyle(dark.fxStyle());
          editor.setTheme(dark);
          stage.getScene().getRoot().applyCss();
          stage.getScene().getRoot().layout();
          return null;
        });
    long until = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
    while (!fx(
        () ->
            Boolean.TRUE.equals(
                preview(editor)
                    .getEngine()
                    .executeScript(
                        "document.body &&"
                            + " getComputedStyle(document.body).backgroundColor==='rgb(14,"
                            + " 17, 19)'")))) {
      if (System.nanoTime() > until) {
        fail("The text view did not adopt the dark theme");
      }
      Thread.sleep(50);
    }
    fx(
        () -> {
          saveScreenshot(editor.snapshot(null, null), Path.of("target/toolbar-dark.png"));
          more(editor).show();
          var popup =
              javafx.stage.Window.getWindows().stream()
                  .filter(ContextMenu.class::isInstance)
                  .map(ContextMenu.class::cast)
                  .filter(ContextMenu::isShowing)
                  .findFirst()
                  .orElseThrow();
          var menu = (Region) popup.getSkin().getNode();
          var snapshot = popup.getScene().snapshot(null);
          assertTrue(
              menu.getBackground().getFills().stream()
                  .anyMatch(fill -> Color.web("#0e1113").equals(fill.getFill())),
              () -> "Unexpected popup colors: " + menu.getBackground().getFills());
          saveScreenshot(snapshot, Path.of("target/toolbar-menu.png"));
          more(editor).hide();
          return null;
        });
  }

  @Test
  void resizingMovesCommandsIntoMoreAndRestoresTheirState() throws Exception {
    var task = new AtomicReference<>(new Workspace.Todo("task", "Resize", false));
    var editor =
        fx(
            () ->
                show(
                    NoteEditor.forTask(
                        task.get(), Theme.fallback(), rendering, task::set, url -> {},
                        change -> {}, id -> true)));
    awaitText(editor, "");
    fx(
        () -> {
          resizeEditor(editor, 900);
          assertEquals(FORMAT_COMMANDS.size(), checkOverflow(editor));
          assertTrue(button(editor, "image").isDisabled());
          var bold = button(editor, "bold");
          var tip = bold.getTooltip();
          assertTrue(tip.getShowDelay().toMillis() <= 250);
          assertNotNull(tip.getGraphic().lookup(".editor-tip-shortcut"));
          tip.show(stage, 0, 0);
          assertTrue(tip.isShowing());
          assertEquals(
              bold.localToScreen(bold.getLayoutBounds()).getMaxY(), tip.getAnchorY(), 8,
              "The hint opens immediately below the button");
          tip.hide();

          resizeEditor(editor, 250);
          int inline = checkOverflow(editor);
          assertTrue(inline > 0 && inline < FORMAT_COMMANDS.size());
          resizeEditor(editor, 42);
          assertEquals(0, checkOverflow(editor));
          var toolbar = (HBox) editor.lookup("#editor-toolbar");
          assertEquals(
              List.of(more(editor)),
              toolbar.getChildren().stream().filter(Node::isVisible).toList());

          more(editor).show();
          var image = menu(editor, "Insert image");
          assertTrue(image.isDisable());
          var inserted = new AtomicInteger();
          editor.setOnInsertImage(inserted::incrementAndGet);
          assertFalse(image.isDisable());
          image.getStyleableNode().executeAccessibleAction(AccessibleAction.FIRE);
          assertEquals(1, inserted.get());
          more(editor).show();
          var fontItem = (CustomMenuItem) menu(editor, "Text size");
          var popupSize = (Spinner<?>) fontItem.getContent().lookup(".spinner");
          popupSize.getEditor().setText("23");
          popupSize.getEditor().fireEvent(new ActionEvent());
          assertEquals(23 / Workspace.DEFAULT_EDITOR_FONT_SIZE, preview(editor).getFontScale(), .001);
          var done = (CheckMenuItem) menu(editor, "Done");
          done.getStyleableNode().executeAccessibleAction(AccessibleAction.FIRE);
          assertTrue(task.get().done());

          resizeEditor(editor, 900);
          assertEquals(FORMAT_COMMANDS.size(), checkOverflow(editor));
          assertFalse(button(editor, "image").isDisabled());
          var size = (Spinner<?>) editor.lookup("#editor-font-size");
          assertTrue(size.getParent().isVisible());
          assertEquals(23, size.getValue());
          var checkbox = (CheckBox) editor.lookup("#task-done");
          assertTrue(checkbox.isVisible());
          assertTrue(checkbox.isSelected());
          return null;
        });
  }

  @Test
  void overflowedCommandsKeepTheirShortcutsInBothEditors() throws Exception {
    var editor =
        fx(
            () ->
                show(
                    new NoteEditor(
                        new Workspace.Note("note", "Keys", "collection", "Quoted row\n"),
                        List.of(), Theme.fallback(), rendering, note -> {}, url -> {})));
    awaitText(editor, "Quoted row");
    fx(
        () -> {
          resizeEditor(editor, 200);
          assertTrue(menu(editor, "Quote").isVisible());
          selectParagraph(editor);
          preview(editor).getEngine().executeScript("document.body.focus()");
          pressShortcut(preview(editor), KeyCode.PERIOD, true);
          editor.flushPendingEdits();
          assertTrue(editor.markdown().contains("> Quoted row"));

          menu(editor, "Markdown").fire();
          assertTrue(menu(editor, "Code").isVisible());
          var source = editor.source();
          source.setText("return value;");
          source.selectAll();
          pressShortcut(source, KeyCode.E, false);
          assertEquals("```\nreturn value;\n```", source.getText());
          return null;
        });
  }

  private static void pressShortcut(Node target, KeyCode key, boolean shift) {
    boolean mac = System.getProperty("os.name").startsWith("Mac");
    target.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, shift, !mac, false, mac));
  }

  /** Checks the on-screen row and the real menu entries form one ordered set of commands. */
  private static int checkOverflow(NoteEditor editor) {
    var bar = (HBox) editor.lookup("#editor-toolbar");
    var more = more(editor);
    var inline = new ArrayList<String>();
    for (var child : bar.getChildren()) {
      assertEquals(child.isManaged(), child.isVisible());
      if (!child.isVisible()) {
        continue;
      }
      var bounds = child.getBoundsInParent();
      assertTrue(bounds.getMinX() >= 0 && bounds.getMaxX() <= bar.getWidth() + 1);
      assertEquals(more.getBoundsInParent().getCenterY(), bounds.getCenterY(), 1);
      if (child.getStyleClass().contains("format-button")) {
        inline.add(child.getId().substring("format-".length()));
      }
    }
    assertEquals(FORMAT_COMMANDS.subList(0, inline.size()), inline);
    more.show();
    assertTrue(more.isShowing());
    var overflow = new ArrayList<String>();
    for (var item : more.getItems()) {
      if (item.isVisible() && item.getId() != null && item.getId().startsWith("overflow-")) {
        assertNotNull(item.getStyleableNode(), item.getId());
        String action = item.getId().substring("overflow-".length());
        if (FORMAT_COMMANDS.contains(action)) {
          assertNotNull(item.getGraphic(), action);
          overflow.add(action);
        }
      }
    }
    more.hide();
    assertEquals(FORMAT_COMMANDS.subList(inline.size(), FORMAT_COMMANDS.size()), overflow);
    return inline.size();
  }

  private static void resizeEditor(NoteEditor editor, double width) {
    // Exercise the requested editor width even when the window manager tiles the test stage.
    editor.setMinWidth(width);
    editor.setMaxWidth(width);
    var root = editor.getScene().getRoot();
    root.applyCss();
    root.layout();
    assertEquals(width, editor.getWidth(), 1);
  }

  private NoteEditor show(NoteEditor editor) {
    editors.add(editor);
    var root = new StackPane(editor);
    root.setAlignment(Pos.TOP_LEFT);
    root.getStyleClass().add("app");
    var theme = Theme.fallback();
    Application.setUserAgentStylesheet(theme.userAgentStylesheet());
    root.setStyle(theme.fxStyle());
    var scene = new Scene(root, 980, 560);
    scene.getStylesheets().add(NoteEditor.class.getResource("../app.css").toExternalForm());
    stage.setScene(scene);
    stage.show();
    return editor;
  }

  private static WebView preview(NoteEditor editor) {
    return (WebView) editor.lookup("#markdown-preview");
  }

  private static SplitPane split(NoteEditor editor) {
    return (SplitPane) editor.lookup(".editor-split");
  }

  private static MenuButton more(NoteEditor editor) {
    return (MenuButton) editor.lookup("#editor-more");
  }

  private static MenuItem menu(NoteEditor editor, String name) {
    return more(editor).getItems().stream()
        .filter(MenuItem::isVisible)
        .filter(item -> name.equals(item.getText()))
        .findFirst()
        .orElseThrow();
  }

  private static Button button(NoteEditor editor, String id) {
    var button = (Button) editor.lookup("#format-" + id);
    assertTrue(button.isVisible(), id + " must be available on the toolbar");
    return button;
  }

  private static void selectParagraph(NoteEditor editor) {
    preview(editor).requestFocus();
    preview(editor)
        .getEngine()
        .executeScript(
            "var range=document.createRange();range.selectNodeContents(document.querySelector('p'));var"
                + " selection=window.getSelection();selection.removeAllRanges();selection.addRange(range);");
  }

  private static void awaitText(NoteEditor editor, String text) throws Exception {
    long until = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
    while (!fx(
        () -> {
          var view = preview(editor);
          return view != null
              && view.getEngine().getLoadWorker().getState() == Worker.State.SUCCEEDED
              && view.getEngine().getDocument() != null
              && view.getEngine()
                  .getDocument()
                  .getElementsByTagName("body")
                  .item(0)
                  .getTextContent()
                  .contains(text);
        })) {
      if (System.nanoTime() > until) {
        fail("The text editor did not render: " + text);
      }
      Thread.sleep(50);
    }
  }

  private static <T> T fx(Callable<T> action) throws Exception {
    var future = new FutureTask<>(action);
    Platform.runLater(future);
    return future.get(15, TimeUnit.SECONDS);
  }

  static void saveScreenshot(Image image, Path path) throws IOException {
    int width = (int) image.getWidth();
    int height = (int) image.getHeight();
    var data = new ByteArrayOutputStream();
    try (var compressed = new DeflaterOutputStream(data)) {
      for (int y = 0; y < height; y++) {
        compressed.write(0);
        for (int x = 0; x < width; x++) {
          int color = image.getPixelReader().getArgb(x, y);
          compressed.write(color >> 16 & 255);
          compressed.write(color >> 8 & 255);
          compressed.write(color & 255);
          compressed.write(color >> 24 & 255);
        }
      }
    }
    try (var out = new DataOutputStream(Files.newOutputStream(path))) {
      out.writeLong(0x89504e470d0a1a0aL);
      var bytes = new ByteArrayOutputStream();
      var header = new DataOutputStream(bytes);
      header.writeInt(width);
      header.writeInt(height);
      header.write(new byte[] {8, 6, 0, 0, 0});
      chunk(out, "IHDR", bytes.toByteArray());
      chunk(out, "IDAT", data.toByteArray());
      chunk(out, "IEND", new byte[0]);
    }
  }

  private static void chunk(DataOutputStream out, String name, byte[] data) throws IOException {
    byte[] type = name.getBytes(StandardCharsets.US_ASCII);
    var crc = new CRC32();
    crc.update(type);
    crc.update(data);
    out.writeInt(data.length);
    out.write(type);
    out.write(data);
    out.writeInt((int) crc.getValue());
  }
}
