# JavaNT

**JavaNT** means **Java Notes and Tasks**.

## 1. Prerequisites

| System | Requirements |
| --- | --- |
| Linux | JDK 27 and a graphical desktop with GTK 3 and X11/XWayland libraries. |
| Windows | JDK 27 for Windows and a desktop session. |
| macOS | JDK 27 for your Mac's processor architecture. |

Set `JAVA_HOME` to your JDK installation and make `java` available on `PATH`. To build from source, install **Apache Maven 3.9 or newer** and make `mvn` available on `PATH`. The first build downloads JavaFX 27.0.1.1 and the other dependencies automatically.

## 2. Build and start the app

Open a terminal in the project folder containing `pom.xml`, then run these commands on Linux, Windows, or macOS:

```sh
mvn clean verify
mvn javafx:run
```

## 3. Build a runnable JAR

```sh
mvn -Pfat-jar clean package
```

The output is `target/javafx-notes-1.0.1-all.jar`, including JavaFX and the application's other dependencies. Build separately for each target OS and processor architecture because JavaFX includes native libraries.

## 4. Start the JAR

From the project folder:

```sh
java -jar target/javafx-notes-1.0.1-all.jar
```

You can copy the JAR anywhere and use its new path in the command. Running the JAR requires Java 27 or newer. Maven is only needed to build it.

The shaded JAR can print JavaFX's unsupported-configuration warning because it loads JavaFX from the classpath. `mvn javafx:run` uses the supported module path. [JavaFX 27 launch requirements](https://openjfx.io/javadoc/27/javafx.graphics/javafx/application/Application.html)

## 5. Features

Organize Markdown notes into collections and search their contents. Notes and tasks open in an editable Text view. The formatting toolbar includes lists, quotes, code blocks, and [Mermaid flowcharts](docs/flowcharts.md). When space is tight, commands move into the three-dot menu, where you can also switch to Markdown or Split view. Flowcharts render offline and have editable source. Rename and drag tabs to reorder them. Add images, resize or reposition them, change their layering, and import or export Markdown files.

Create linked tasks from note checkboxes, keep their names and completion states synchronized, and add Markdown details in each task's own editor. Linked tasks appear in the sidebar when their source tab is selected. Changes autosave locally with a previous-save backup. The sidebar and text sizes are adjustable. JavaNT uses the AtlantaFX Primer theme, follows Omarchy's light or dark palette as it changes, and defaults to Primer Light on other desktops.
