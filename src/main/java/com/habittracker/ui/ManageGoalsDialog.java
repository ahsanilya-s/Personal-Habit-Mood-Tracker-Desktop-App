package com.habittracker.ui;

import com.habittracker.dao.GoalDAO;
import com.habittracker.model.Goal;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.List;

public class ManageGoalsDialog {

    private final Stage owner;
    private final GoalDAO goalDAO;
    private final Runnable onChanged;
    private Stage dialog;
    private VBox goalListContainer;

    public ManageGoalsDialog(Stage owner, GoalDAO goalDAO, Runnable onChanged) {
        this.owner = owner;
        this.goalDAO = goalDAO;
        this.onChanged = onChanged;
    }

    public void show() {
        dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initOwner(owner);
        dialog.setTitle("⚙ Manage Habit Goals");
        dialog.setWidth(500);
        dialog.setHeight(520);

        VBox root = new VBox(0);
        root.setStyle("-fx-background-color: #F5F5F0;");

        // Header
        HBox header = new HBox();
        header.setPadding(new Insets(14, 16, 14, 16));
        header.setStyle("-fx-background-color: #2C3E50;");
        Label title = new Label("⚙  Manage Habit Goals");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        title.setTextFill(Color.WHITE);
        header.getChildren().add(title);

        // Add new goal section
        HBox addRow = new HBox(8);
        addRow.setPadding(new Insets(12, 16, 8, 16));
        addRow.setAlignment(Pos.CENTER_LEFT);
        addRow.setStyle("-fx-background-color: #ECF0F1; -fx-border-color: #DEE2E6; -fx-border-width: 0 0 1 0;");

        TextField newGoalField = new TextField();
        newGoalField.setPromptText("Enter new habit goal name...");
        newGoalField.setPrefWidth(300);
        newGoalField.setFont(Font.font("Arial", 12));
        HBox.setHgrow(newGoalField, Priority.ALWAYS);

        Button addBtn = new Button("➕ Add Goal");
        addBtn.setStyle("-fx-background-color: #27AE60; -fx-text-fill: white; -fx-font-weight: bold; " +
            "-fx-padding: 6 14; -fx-background-radius: 4; -fx-cursor: hand;");
        addBtn.setOnAction(e -> {
            String name = newGoalField.getText().trim();
            if (!name.isEmpty()) {
                goalDAO.addGoal(name);
                newGoalField.clear();
                refreshGoalList();
                onChanged.run();
            }
        });
        newGoalField.setOnAction(e -> addBtn.fire());

        Label newGoalLbl = new Label("New Goal:");
        newGoalLbl.setTextFill(Color.web("#1a1a1a"));
        addRow.getChildren().addAll(newGoalLbl, newGoalField, addBtn);

        // Goals list
        ScrollPane scroll = new ScrollPane();
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

        goalListContainer = new VBox(4);
        goalListContainer.setPadding(new Insets(10, 16, 10, 16));
        scroll.setContent(goalListContainer);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        refreshGoalList();

        // Footer
        HBox footer = new HBox();
        footer.setPadding(new Insets(10, 16, 10, 16));
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setStyle("-fx-background-color: #ECF0F1; -fx-border-color: #DEE2E6; -fx-border-width: 1 0 0 0;");

        Label hintLbl = new Label("💡 Deleted goals keep historical data. Only hidden from new entries.");
        hintLbl.setFont(Font.font("Arial", 10));
        hintLbl.setTextFill(Color.web("#888888"));
        HBox.setHgrow(hintLbl, Priority.ALWAYS);

        Button closeBtn = new Button("✅  Done");
        closeBtn.setStyle("-fx-background-color: #2980B9; -fx-text-fill: white; -fx-font-weight: bold; " +
            "-fx-padding: 6 20; -fx-background-radius: 4; -fx-cursor: hand;");
        closeBtn.setOnAction(e -> dialog.close());

        footer.getChildren().addAll(hintLbl, closeBtn);

        root.getChildren().addAll(header, addRow, scroll, footer);

        Scene scene = new Scene(root);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    private void refreshGoalList() {
        goalListContainer.getChildren().clear();
        List<Goal> goals = goalDAO.getAllActiveGoals();

        if (goals.isEmpty()) {
            Label empty = new Label("No goals yet. Add one above!");
            empty.setFont(Font.font("Arial", 12));
            empty.setTextFill(Color.web("#999999"));
            goalListContainer.getChildren().add(empty);
            return;
        }

        for (Goal goal : goals) {
            HBox row = new HBox(8);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(6, 10, 6, 10));
            row.setStyle("-fx-background-color: white; -fx-background-radius: 6; " +
                "-fx-border-color: #E0E0E0; -fx-border-radius: 6;");

            Label numLbl = new Label("●");
            numLbl.setTextFill(Color.web("#3498DB"));
            numLbl.setFont(Font.font(14));

            TextField nameField = new TextField(goal.getName());
            nameField.setFont(Font.font("Arial", 12));
            nameField.setStyle("-fx-background-color: transparent; -fx-border-color: transparent;");
            HBox.setHgrow(nameField, Priority.ALWAYS);

            Button saveBtn = new Button("💾");
            saveBtn.setStyle("-fx-background-color: #ECF0F1; -fx-cursor: hand; -fx-background-radius: 4;");
            saveBtn.setTooltip(new Tooltip("Save name change"));
            saveBtn.setOnAction(e -> {
                String newName = nameField.getText().trim();
                if (!newName.isEmpty()) {
                    goalDAO.renameGoal(goal.getId(), newName);
                    onChanged.run();
                    showSavedFeedback(row);
                }
            });

            Button deleteBtn = new Button("🗑");
            deleteBtn.setStyle("-fx-background-color: #FADBD8; -fx-cursor: hand; -fx-background-radius: 4;");
            deleteBtn.setTooltip(new Tooltip("Delete this goal (data preserved)"));
            deleteBtn.setOnAction(e -> {
                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                confirm.setTitle("Delete Goal");
                confirm.setHeaderText("Delete \"" + goal.getName() + "\"?");
                confirm.setContentText("Historical data will be preserved. The goal won't appear in new months.");
                confirm.showAndWait().ifPresent(resp -> {
                    if (resp == ButtonType.OK) {
                        goalDAO.deleteGoal(goal.getId());
                        refreshGoalList();
                        onChanged.run();
                    }
                });
            });

            row.getChildren().addAll(numLbl, nameField, saveBtn, deleteBtn);
            goalListContainer.getChildren().add(row);
        }
    }

    private void showSavedFeedback(HBox row) {
        String original = row.getStyle();
        row.setStyle(original + " -fx-border-color: #27AE60; -fx-border-width: 2;");
        new Thread(() -> {
            try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
            javafx.application.Platform.runLater(() -> row.setStyle(original));
        }).start();
    }
}
