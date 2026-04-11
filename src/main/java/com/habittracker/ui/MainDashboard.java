package com.habittracker.ui;

import com.habittracker.dao.GoalDAO;
import com.habittracker.model.Goal;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.*;

public class MainDashboard {

    private final Stage primaryStage;
    private final GoalDAO goalDAO = new GoalDAO();

    private int selectedYear;
    private int selectedMonth;

    // UI Panels (refreshed on month/year change)
    private DailyCompletionChart dailyChart;
    private GoalGridPanel goalGrid;
    private MonthlyCompletionPanel monthlyPanel;
    private MonthlyMoodPanel moodPanel;
    private DailyMoodPanel dailyMoodRow;

    private Label headerLabel;
    private ScrollPane mainScrollPane;
    private VBox rootLayout;

    public MainDashboard(Stage stage) {
        this.primaryStage = stage;
        LocalDate now = LocalDate.now();
        this.selectedYear = now.getYear();
        this.selectedMonth = now.getMonthValue();
    }

    public void show() {
        primaryStage.setTitle("📋 Habit Tracker — Your Personal Progress Notebook");
        primaryStage.setMinWidth(900);
        primaryStage.setMinHeight(600);
        primaryStage.setMaximized(true);

        rootLayout = new VBox(0);
        rootLayout.setStyle("-fx-background-color: #F0F2F5;");

        // ── TOP BAR ─────────────────────────────────────────────────────────
        HBox topBar = buildTopBar();

        // ── MAIN CONTENT ────────────────────────────────────────────────────
        VBox content = buildContent();

        mainScrollPane = new ScrollPane(content);
        mainScrollPane.setFitToWidth(true);
        mainScrollPane.setFitToHeight(false);
        mainScrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        mainScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        VBox.setVgrow(mainScrollPane, Priority.ALWAYS);
        rootLayout.getChildren().addAll(topBar, mainScrollPane);

        Scene scene = new Scene(rootLayout);
        scene.getStylesheets().add(getClass().getResource("/styles.css") != null ?
            getClass().getResource("/styles.css").toExternalForm() : "");
        primaryStage.setScene(scene);
        primaryStage.show();

        primaryStage.setOnCloseRequest(e -> {
            com.habittracker.dao.DatabaseManager.getInstance().closeConnection();
            Platform.exit();
        });
    }

    private HBox buildTopBar() {
        HBox bar = new HBox(16);
        bar.setPadding(new Insets(12, 20, 12, 20));
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setStyle("-fx-background-color: #2C3E50; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.3), 8, 0, 0, 2);");

        // App title
        Label title = new Label("📋 HABIT TRACKER");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 20));
        title.setStyle("-fx-text-fill: white;");

        // Spacer
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Month selector
        Label monthLabel = new Label("Month:");
        monthLabel.setStyle("-fx-text-fill: #BDC3C7;");
        monthLabel.setFont(Font.font("Arial", 13));

        ComboBox<String> monthCombo = new ComboBox<>();
        for (int i = 1; i <= 12; i++) {
            monthCombo.getItems().add(Month.of(i).getDisplayName(TextStyle.FULL, Locale.ENGLISH));
        }
        monthCombo.getSelectionModel().select(selectedMonth - 1);
        monthCombo.setStyle("-fx-background-color: #34495E; -fx-text-fill: white; -fx-font-size: 13px;");
        monthCombo.setPrefWidth(130);

        // Year selector
        Label yearLabel = new Label("Year:");
        yearLabel.setStyle("-fx-text-fill: #BDC3C7;");
        yearLabel.setFont(Font.font("Arial", 13));

        Spinner<Integer> yearSpinner = new Spinner<>(2020, 2035, selectedYear);
        yearSpinner.setEditable(true);
        yearSpinner.setPrefWidth(90);
        yearSpinner.setStyle("-fx-background-color: #34495E; -fx-text-fill: white; -fx-font-size: 13px;");

        // Navigate button
        Button goBtn = new Button("▶  Go");
        goBtn.setStyle("-fx-background-color: #27AE60; -fx-text-fill: white; -fx-font-weight: bold; " +
            "-fx-padding: 6 16; -fx-background-radius: 4; -fx-cursor: hand;");
        goBtn.setOnAction(e -> {
            selectedMonth = monthCombo.getSelectionModel().getSelectedIndex() + 1;
            selectedYear = yearSpinner.getValue();
            refreshDashboard();
        });

        // Manage Goals button
        Button manageBtn = new Button("⚙ Manage Goals");
        manageBtn.setStyle("-fx-background-color: #2980B9; -fx-text-fill: white; -fx-font-weight: bold; " +
            "-fx-padding: 6 16; -fx-background-radius: 4; -fx-cursor: hand;");
        manageBtn.setOnAction(e -> openManageGoalsDialog());

        // DB Info button
        Button dbBtn = new Button("🗄 DB Info");
        dbBtn.setStyle("-fx-background-color: #7F8C8D; -fx-text-fill: white; " +
            "-fx-padding: 6 12; -fx-background-radius: 4; -fx-cursor: hand;");
        dbBtn.setOnAction(e -> showDbInfo());

        // Reset Account button
        Button resetBtn = new Button("🗑 Reset Account");
        resetBtn.setStyle("-fx-background-color: #C0392B; -fx-text-fill: white; -fx-font-weight: bold; " +
            "-fx-padding: 6 12; -fx-background-radius: 4; -fx-cursor: hand;");
        resetBtn.setOnAction(e -> confirmAndReset());

        bar.getChildren().addAll(title, spacer, monthLabel, monthCombo, yearLabel, yearSpinner, goBtn, manageBtn, dbBtn, resetBtn);
        return bar;
    }

    private VBox buildContent() {
        VBox content = new VBox(12);
        content.setPadding(new Insets(14, 16, 20, 16));

        HBox row1 = new HBox(12);
        row1.setAlignment(Pos.TOP_LEFT);

        VBox headerBlock = buildHeaderBlock();
        headerBlock.setPrefWidth(170);
        headerBlock.setMinWidth(170);

        dailyChart = new DailyCompletionChart(selectedYear, selectedMonth);
        HBox.setHgrow(dailyChart, Priority.ALWAYS);

        monthlyPanel = new MonthlyCompletionPanel(selectedYear, selectedMonth);
        monthlyPanel.setPrefWidth(200);
        monthlyPanel.setMinWidth(180);

        moodPanel = new MonthlyMoodPanel(selectedYear, selectedMonth);
        moodPanel.setPrefWidth(180);
        moodPanel.setMinWidth(160);

        row1.getChildren().addAll(headerBlock, dailyChart, monthlyPanel, moodPanel);
        VBox.setVgrow(row1, Priority.NEVER);

        goalGrid = new GoalGridPanel(selectedYear, selectedMonth, this::onDataChanged);
        dailyMoodRow = new DailyMoodPanel(selectedYear, selectedMonth, this::onDataChanged);

        content.getChildren().addAll(row1, goalGrid, dailyMoodRow);
        return content;
    }

    private VBox buildHeaderBlock() {
        VBox block = new VBox(8);
        block.setPadding(new Insets(12));
        block.setStyle("-fx-background-color: white; -fx-background-radius: 8; " +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 6, 0, 0, 2);");
        block.setAlignment(Pos.CENTER);

        YearMonth ym = YearMonth.of(selectedYear, selectedMonth);
        String monthName = ym.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH);

        headerLabel = new Label(monthName);
        headerLabel.setFont(Font.font("Arial", FontWeight.BOLD, 22));
        headerLabel.setTextFill(Color.web("#1a1a1a"));

        Label yearLbl = new Label(String.valueOf(selectedYear));
        yearLbl.setFont(Font.font("Arial", FontWeight.NORMAL, 14));
        yearLbl.setTextFill(Color.web("#555555"));

        // Small navigation arrows
        HBox navRow = new HBox(8);
        navRow.setAlignment(Pos.CENTER);
        Button prevBtn = new Button("◀");
        prevBtn.setStyle("-fx-background-color: #ECF0F1; -fx-border-radius: 4; -fx-background-radius: 4; -fx-cursor: hand;");
        prevBtn.setOnAction(e -> navigateMonth(-1));

        Button nextBtn = new Button("▶");
        nextBtn.setStyle("-fx-background-color: #ECF0F1; -fx-border-radius: 4; -fx-background-radius: 4; -fx-cursor: hand;");
        nextBtn.setOnAction(e -> navigateMonth(1));

        navRow.getChildren().addAll(prevBtn, nextBtn);
        block.getChildren().addAll(headerLabel, yearLbl, navRow);
        return block;
    }

    private void navigateMonth(int delta) {
        YearMonth ym = YearMonth.of(selectedYear, selectedMonth).plusMonths(delta);
        selectedYear = ym.getYear();
        selectedMonth = ym.getMonthValue();
        refreshDashboard();
    }

    private void refreshDashboard() {
        // Rebuild entire content area with new month/year
        VBox newContent = buildContent();
        mainScrollPane.setContent(newContent);
    }

    private void onDataChanged() {
        // Refresh summary panels without full rebuild (lighter)
        refreshDashboard();
    }

    private void openManageGoalsDialog() {
        ManageGoalsDialog dialog = new ManageGoalsDialog(primaryStage, goalDAO, this::refreshDashboard);
        dialog.show();
    }

    private void confirmAndReset() {
        // First confirmation
        Alert confirm1 = new Alert(Alert.AlertType.WARNING);
        confirm1.setTitle("Reset Account");
        confirm1.setHeaderText("⚠ This will permanently delete ALL your data!");
        confirm1.setContentText("All goals, completions and mood history will be wiped.\nThis cannot be undone.\n\nAre you sure you want to continue?");
        confirm1.getButtonTypes().setAll(ButtonType.YES, ButtonType.CANCEL);
        confirm1.showAndWait().ifPresent(resp -> {
            if (resp != ButtonType.YES) return;

            // Second confirmation
            Alert confirm2 = new Alert(Alert.AlertType.WARNING);
            confirm2.setTitle("Final Confirmation");
            confirm2.setHeaderText("Last chance — are you absolutely sure?");
            confirm2.setContentText("Type YES to confirm complete data wipe.");
            TextField input = new TextField();
            input.setPromptText("Type YES here");
            confirm2.getDialogPane().setExpandableContent(input);
            confirm2.getDialogPane().setExpanded(true);
            confirm2.getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
            confirm2.showAndWait().ifPresent(resp2 -> {
                if (resp2 == ButtonType.OK && "YES".equals(input.getText().trim())) {
                    com.habittracker.dao.DatabaseManager.getInstance().resetDatabase();
                    com.habittracker.dao.DatabaseManager.getInstance().initializeDatabase();
                    // Rebuild full scene so all GoalDAO instances pick up fresh DB
                    rootLayout.getChildren().clear();
                    rootLayout.getChildren().add(buildTopBar());
                    VBox freshContent = buildContent();
                    mainScrollPane = new ScrollPane(freshContent);
                    mainScrollPane.setFitToWidth(true);
                    mainScrollPane.setFitToHeight(false);
                    mainScrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
                    mainScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
                    VBox.setVgrow(mainScrollPane, Priority.ALWAYS);
                    rootLayout.getChildren().add(mainScrollPane);
                    Alert done = new Alert(Alert.AlertType.INFORMATION);
                    done.setTitle("Reset Complete");
                    done.setHeaderText("Account reset successfully.");
                    done.setContentText("A fresh database with default goals has been created.");
                    done.showAndWait();
                } else if (resp2 == ButtonType.OK) {
                    Alert wrong = new Alert(Alert.AlertType.ERROR);
                    wrong.setTitle("Reset Cancelled");
                    wrong.setContentText("You did not type YES. Reset cancelled.");
                    wrong.showAndWait();
                }
            });
        });
    }

    private void showDbInfo() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Database Info");
        alert.setHeaderText("Your data is stored locally (SQLite)");
        alert.setContentText(
            "📁 Database location:\n" +
            com.habittracker.dao.DatabaseManager.getInstance().getDbPath() +
            "\n\n✅ All your habit history is saved automatically.\n" +
            "💡 To backup: just copy that .db file anywhere.\n" +
            "💡 To restore: replace the .db file with your backup."
        );
        alert.showAndWait();
    }
}
