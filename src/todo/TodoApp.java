package todo;

import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.util.Optional;

public class TodoApp extends Application {

    private TaskManager manager = new TaskManager();
    private ObservableList<Task> observableTasks = FXCollections.observableArrayList();
    private ListView<Task> listView;
    private BorderPane root;
    private VBox leftPane, rightPane;
    private Scene scene;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        try {
            manager.loadFromFile();
            observableTasks.setAll(manager.getAll());
            sortTasksByPriority(); // 🔥 sort when loading
        } catch (Exception e) {
            System.out.println("No saved tasks or failed to load: " + e.getMessage());
        }

        // === Title Bar ===
        Label titleLabel = new Label("📝 My TODO List");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        titleLabel.setTextFill(Color.web("#333"));

        HBox titleBar = new HBox(titleLabel);
        titleBar.setAlignment(Pos.CENTER_LEFT);
        titleBar.setPadding(new Insets(15, 20, 10, 20));

        // === List View ===
        listView = new ListView<>(observableTasks);
        listView.setPrefWidth(400);
        listView.setPrefHeight(300);
        listView.setStyle("-fx-font-size: 14px; -fx-background-radius: 10;");

        // === Details Area ===
        Label detailsTitle = new Label("Task Details");
        detailsTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));

        TextArea details = new TextArea();
        details.setEditable(false);
        details.setWrapText(true);
        details.setPrefRowCount(8);
        details.setStyle("-fx-background-color: #fafafa; -fx-font-size: 13px; -fx-background-radius: 8;");

        rightPane = new VBox(10, detailsTitle, details);
        rightPane.setPadding(new Insets(15));
        rightPane.setPrefWidth(300);
        rightPane.setStyle("-fx-background-color: #ffffff; -fx-border-color: #ddd; -fx-border-radius: 8;");

        // === Buttons Row ===
        Button addBtn = styledButton("➕ Add");
        Button editBtn = styledButton("✏️ Edit");
        Button deleteBtn = styledButton("🗑 Delete");
        Button doneBtn = styledButton("✅ Toggle Done");
        Button saveBtn = styledButton("💾 Save");

        ComboBox<String> filterCombo = new ComboBox<>();
        filterCombo.getItems().addAll("All", "HIGH", "MEDIUM", "LOW");
        filterCombo.setValue("All");
        filterCombo.setStyle("-fx-font-size: 13px; -fx-background-radius: 8;");

        HBox topBar = new HBox(10, addBtn, editBtn, deleteBtn, doneBtn, saveBtn, new Label("Filter:"), filterCombo);
        topBar.setPadding(new Insets(10));
        topBar.setAlignment(Pos.CENTER_LEFT);

        leftPane = new VBox(10, titleBar, topBar, listView);
        leftPane.setPadding(new Insets(10));

        // === Main Layout ===
        root = new BorderPane();
        root.setLeft(leftPane);
        root.setCenter(rightPane);
        root.setPadding(new Insets(10));

        scene = new Scene(root, 900, 500);
        applyLightTheme();

        // === Event Bindings ===
        listView.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel != null) {
                StringBuilder sb = new StringBuilder();
                sb.append("Title: ").append(newSel.getTitle()).append("\n");
                sb.append("Priority: ").append(newSel.getPriority()).append("\n");
                sb.append("Due: ").append(newSel.getDueDate() == null ? "None" : newSel.getDueDate()).append("\n");
                sb.append("Completed: ").append(newSel.isCompleted()).append("\n\n");
                sb.append("Description:\n").append(newSel.getDescription());
                details.setText(sb.toString());
            } else {
                details.clear();
            }
        });

        addBtn.setOnAction(e -> {
            Task t = showTaskDialog(null);
            if (t != null) {
                manager.addTask(t);
                observableTasks.add(t);
                sortTasksByPriority(); // 🔥 sort after add
            }
        });

        editBtn.setOnAction(e -> {
            Task sel = listView.getSelectionModel().getSelectedItem();
            if (sel == null) { showAlert("Select a task to edit."); return; }
            Task edited = showTaskDialog(sel);
            if (edited != null) {
                manager.updateTask(edited);
                observableTasks.set(observableTasks.indexOf(sel), edited);
                sortTasksByPriority(); // 🔥 sort after edit
            }
        });

        deleteBtn.setOnAction(e -> {
            Task sel = listView.getSelectionModel().getSelectedItem();
            if (sel == null) { showAlert("Select a task to delete."); return; }
            manager.deleteTask(sel);
            observableTasks.remove(sel);
        });

        doneBtn.setOnAction(e -> {
            Task sel = listView.getSelectionModel().getSelectedItem();
            if (sel == null) { showAlert("Select a task to mark done/undone."); return; }
            sel.setCompleted(!sel.isCompleted());
            manager.updateTask(sel);
            observableTasks.set(observableTasks.indexOf(sel), sel);
            sortTasksByPriority(); // 🔥 re-sort
        });

        saveBtn.setOnAction(e -> {
            try {
                manager.saveToFile();
                showInfo("Tasks saved successfully!");
            } catch (Exception ex) {
                showAlert("Failed to save: " + ex.getMessage());
            }
        });

        filterCombo.setOnAction(ev -> {
            String v = filterCombo.getValue();
            observableTasks.setAll(switch (v) {
                case "HIGH" -> manager.getAll().stream().filter(t -> t.getPriority() == Task.Priority.HIGH).toList();
                case "MEDIUM" -> manager.getAll().stream().filter(t -> t.getPriority() == Task.Priority.MEDIUM).toList();
                case "LOW" -> manager.getAll().stream().filter(t -> t.getPriority() == Task.Priority.LOW).toList();
                default -> manager.getAll();
            });
            sortTasksByPriority();
        });

        stage.setTitle("Modern TODO Application");
        stage.setScene(scene);
        stage.show();

        stage.setOnCloseRequest(ev -> {
            try { manager.saveToFile(); } catch (Exception ex) { System.out.println("Save on close failed: " + ex.getMessage()); }
        });
    }

    // === Sort Tasks by Priority ===
    private void sortTasksByPriority() {
        observableTasks.sort((t1, t2) -> {
            int p1 = switch (t1.getPriority()) {
                case HIGH -> 3;
                case MEDIUM -> 2;
                case LOW -> 1;
            };
            int p2 = switch (t2.getPriority()) {
                case HIGH -> 3;
                case MEDIUM -> 2;
                case LOW -> 1;
            };
            return Integer.compare(p2, p1); // high first
        });
    }

    // === Helper: Style buttons ===
    private Button styledButton(String text) {
        Button btn = new Button(text);
        btn.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 13));
        btn.setStyle("-fx-background-color: #4285f4; -fx-text-fill: white; -fx-background-radius: 8;");
        btn.setPadding(new Insets(5, 12, 5, 12));
        btn.setEffect(new DropShadow(2, Color.GRAY));

        btn.setOnMouseEntered(e -> btn.setStyle("-fx-background-color: #5a9bf7; -fx-text-fill: white; -fx-background-radius: 8;"));
        btn.setOnMouseExited(e -> btn.setStyle("-fx-background-color: #4285f4; -fx-text-fill: white; -fx-background-radius: 8;"));
        return btn;
    }

    // === Apply Light Theme ===
    private void applyLightTheme() {
        root.setStyle("-fx-background-color: #eaeef2;");
        leftPane.setStyle("-fx-background-color: #f5f6fa;");
        rightPane.setStyle("-fx-background-color: #ffffff; -fx-border-color: #ddd; -fx-border-radius: 8;");
        scene.getRoot().setStyle("-fx-text-fill: #000;");
    }

    // === Dialogs ===
    private Task showTaskDialog(Task existing) {
        Dialog<Task> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Add Task" : "Edit Task");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField titleField = new TextField();
        TextArea descField = new TextArea();
        ComboBox<Task.Priority> priorityBox = new ComboBox<>();
        priorityBox.getItems().addAll(Task.Priority.LOW, Task.Priority.MEDIUM, Task.Priority.HIGH);
        DatePicker duePicker = new DatePicker();

        if (existing != null) {
            titleField.setText(existing.getTitle());
            descField.setText(existing.getDescription());
            priorityBox.setValue(existing.getPriority());
            duePicker.setValue(existing.getDueDate());
        } else {
            priorityBox.setValue(Task.Priority.MEDIUM);
        }

        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(10); grid.setPadding(new Insets(15));
        grid.add(new Label("Title:"), 0, 0);
        grid.add(titleField, 1, 0);
        grid.add(new Label("Priority:"), 0, 1);
        grid.add(priorityBox, 1, 1);
        grid.add(new Label("Due Date:"), 0, 2);
        grid.add(duePicker, 1, 2);
        grid.add(new Label("Description:"), 0, 3);
        grid.add(descField, 1, 3);

        dialog.getDialogPane().setContent(grid);
        dialog.setResultConverter(btn -> {
            if (btn == ButtonType.OK) {
                String title = titleField.getText().trim();
                if (title.isEmpty()) { showAlert("Title cannot be empty."); return null; }
                String desc = descField.getText().trim();
                Task.Priority p = priorityBox.getValue();
                LocalDate due = duePicker.getValue();
                if (existing == null) {
                    return new Task(title, desc, p, due);
                } else {
                    existing.setTitle(title);
                    existing.setDescription(desc);
                    existing.setPriority(p);
                    existing.setDueDate(due);
                    return existing;
                }
            }
            return null;
        });

        Optional<Task> res = dialog.showAndWait();
        return res.orElse(null);
    }

    private void showAlert(String msg) {
        Alert a = new Alert(Alert.AlertType.WARNING, msg, ButtonType.OK);
        a.showAndWait();
    }

    private void showInfo(String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        a.showAndWait();
    }
}

