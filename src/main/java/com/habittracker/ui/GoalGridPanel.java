package com.habittracker.ui;

import com.habittracker.dao.GoalDAO;
import com.habittracker.model.Goal;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

public class GoalGridPanel extends VBox {

    private final int year;
    private final int month;
    private final GoalDAO goalDAO = new GoalDAO();
    private final Runnable onDataChanged;

    // Color palette for checkboxes (alternating per goal)
    private static final String[] GOAL_COLORS = {
        "#E74C3C", "#27AE60", "#2980B9", "#F39C12", "#8E44AD",
        "#16A085", "#D35400", "#2C3E50", "#C0392B", "#1ABC9C", "#E67E22"
    };

    public GoalGridPanel(int year, int month, Runnable onDataChanged) {
        this.year = year;
        this.month = month;
        this.onDataChanged = onDataChanged;
        buildGrid();
    }

    private void buildGrid() {
        setStyle("-fx-background-color: white; -fx-background-radius: 8; " +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 6, 0, 0, 2);");
        setPadding(new Insets(0));

        YearMonth ym = YearMonth.of(year, month);
        int daysInMonth = ym.lengthOfMonth();

        List<Goal> goals = goalDAO.getAllActiveGoals();
        Map<Integer, List<Integer>> completions = goalDAO.getCompletionsForMonth(year, month);
        Map<Integer, int[]> stats = goalDAO.getGoalStatsForMonth(year, month);

        // ── HEADER ROW ───────────────────────────────────────────────────────
        HBox mainContainer = new HBox(0);

        // Left: Goal names (fixed width)
        VBox goalNamesCol = new VBox(0);
        goalNamesCol.setPrefWidth(200);
        goalNamesCol.setMinWidth(200);
        goalNamesCol.setMaxWidth(200);

        // Header label "Daily Goal"
        Label titleLbl = new Label("Daily Goal");
        titleLbl.setFont(Font.font("Arial", FontWeight.BOLD, 13));
        titleLbl.setTextFill(Color.WHITE);
        titleLbl.setPadding(new Insets(8, 10, 8, 10));
        titleLbl.setMaxWidth(Double.MAX_VALUE);
        titleLbl.setStyle("-fx-background-color: #2C3E50;");

        goalNamesCol.getChildren().add(titleLbl);

        // Center: Days grid (scrollable)
        ScrollPane daysScrollPane = new ScrollPane();
        daysScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        daysScrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        daysScrollPane.setFitToHeight(false);
        daysScrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

        VBox daysContainer = new VBox(0);

        // Week header rows
        HBox weekHeaderRow = buildWeekHeaderRow(daysInMonth);
        HBox dayNumberRow = buildDayNumberRow(daysInMonth);
        HBox dayNameRow = buildDayNameRow(ym);

        daysContainer.getChildren().addAll(weekHeaderRow, dayNumberRow, dayNameRow);

        // Right: Stats panel
        VBox statsPanel = buildStatsHeaderPanel();
        statsPanel.setPrefWidth(280);
        statsPanel.setMinWidth(280);

        // ── GOAL ROWS ────────────────────────────────────────────────────────
        for (int gi = 0; gi < goals.size(); gi++) {
            Goal goal = goals.get(gi);
            String color = GOAL_COLORS[gi % GOAL_COLORS.length];
            List<Integer> completedDays = completions.getOrDefault(goal.getId(), new ArrayList<>());
            boolean isEven = gi % 2 == 0;

            // Goal name label
            Label nameLbl = new Label(goal.getName());
            nameLbl.setWrapText(false);
            nameLbl.setEllipsisString("...");
            nameLbl.setPadding(new Insets(4, 8, 4, 10));
            nameLbl.setMaxWidth(200);
            nameLbl.setPrefWidth(200);
            nameLbl.setPrefHeight(28);
            nameLbl.setFont(Font.font("Arial", 11));
            nameLbl.setTextFill(Color.web("#2C3E50"));
            nameLbl.setStyle("-fx-background-color: " + (isEven ? "#FAFAFA" : "#F0F0EC") + ";");
            nameLbl.setTooltip(new Tooltip(goal.getName()));
            goalNamesCol.getChildren().add(nameLbl);

            // Day checkboxes
            HBox dayRow = new HBox(0);
            dayRow.setStyle("-fx-background-color: " + (isEven ? "#FAFAFA" : "#F0F0EC") + ";");

            for (int d = 1; d <= daysInMonth; d++) {
                final int day = d;
                boolean isCompleted = completedDays.contains(d);

                StackPane cell = buildCheckCell(isCompleted, color, isEven);
                cell.setPrefWidth(26);
                cell.setPrefHeight(28);
                cell.setOnMouseClicked(e -> {
                    boolean newState = goalDAO.toggleCompletion(goal.getId(), year, month, day);
                    onDataChanged.run();
                });
                dayRow.getChildren().add(cell);
            }

            daysContainer.getChildren().add(dayRow);

            // Stats row for this goal
            int[] goalStats = stats.getOrDefault(goal.getId(), new int[]{0, 0, 0, 0});
            HBox statRow = buildGoalStatRow(goalStats, isEven);
            statsPanel.getChildren().add(statRow);
        }

        daysScrollPane.setContent(daysContainer);
        // Do NOT grow — size to content to avoid white gap after last day column
        daysScrollPane.setFitToWidth(false);
        daysScrollPane.setFitToHeight(true);

        mainContainer.getChildren().addAll(goalNamesCol, daysScrollPane, statsPanel);
        HBox.setHgrow(mainContainer, Priority.ALWAYS);

        // Section title bar
        HBox sectionTitle = new HBox();
        sectionTitle.setPadding(new Insets(6, 10, 6, 10));
        sectionTitle.setStyle("-fx-background-color: #3498DB;");
        Label secLbl = new Label("📅  Daily Goal Tracker");
        secLbl.setFont(Font.font("Arial", FontWeight.BOLD, 13));
        secLbl.setTextFill(Color.WHITE);
        sectionTitle.getChildren().add(secLbl);

        getChildren().addAll(sectionTitle, mainContainer);
    }

    private HBox buildWeekHeaderRow(int daysInMonth) {
        HBox row = new HBox(0);
        row.setStyle("-fx-background-color: #2C3E50;");

        // Calculate weeks
        YearMonth ym = YearMonth.of(year, month);
        int week = 1;
        int startDay = 1;

        while (startDay <= daysInMonth) {
            // Find end of this week block (next Saturday or end of month)
            LocalDate start = LocalDate.of(year, month, startDay);
            int daysInWeek = 0;
            int d = startDay;
            while (d <= daysInMonth) {
                daysInWeek++;
                LocalDate current = LocalDate.of(year, month, d);
                if (current.getDayOfWeek() == DayOfWeek.SATURDAY) break;
                d++;
            }

            Label weekLbl = new Label("Week " + week);
            weekLbl.setPrefWidth((double) daysInWeek * 26);
            weekLbl.setPrefHeight(22);
            weekLbl.setAlignment(Pos.CENTER);
            weekLbl.setFont(Font.font("Arial", FontWeight.BOLD, 10));
            weekLbl.setTextFill(Color.WHITE);
            weekLbl.setStyle("-fx-border-color: #4A5568; -fx-border-width: 0 1 0 0;");

            row.getChildren().add(weekLbl);
            startDay = d + 1;
            week++;
        }
        return row;
    }

    private HBox buildDayNumberRow(int daysInMonth) {
        HBox row = new HBox(0);
        row.setStyle("-fx-background-color: #34495E;");

        for (int d = 1; d <= daysInMonth; d++) {
            Label lbl = new Label(String.valueOf(d));
            lbl.setPrefWidth(26);
            lbl.setPrefHeight(20);
            lbl.setAlignment(Pos.CENTER);
            lbl.setFont(Font.font("Arial", FontWeight.BOLD, 9));
            lbl.setTextFill(Color.WHITE);
            row.getChildren().add(lbl);
        }
        return row;
    }

    private HBox buildDayNameRow(YearMonth ym) {
        HBox row = new HBox(0);
        row.setStyle("-fx-background-color: #4A6FA5;");
        int daysInMonth = ym.lengthOfMonth();

        String[] SHORT_DAYS = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};

        for (int d = 1; d <= daysInMonth; d++) {
            LocalDate date = LocalDate.of(ym.getYear(), ym.getMonthValue(), d);
            String dayName = SHORT_DAYS[date.getDayOfWeek().getValue() % 7];

            Label lbl = new Label(dayName);
            lbl.setPrefWidth(26);
            lbl.setPrefHeight(18);
            lbl.setAlignment(Pos.CENTER);
            lbl.setFont(Font.font("Arial", 8));
            lbl.setTextFill(Color.WHITE);
            row.getChildren().add(lbl);
        }
        return row;
    }

    private StackPane buildCheckCell(boolean isCompleted, String color, boolean isEven) {
        StackPane cell = new StackPane();
        cell.setStyle("-fx-background-color: " + (isEven ? "#FAFAFA" : "#F0F0EC") +
            "; -fx-border-color: #E0E0E0; -fx-border-width: 0 1 1 0; -fx-cursor: hand;");

        if (isCompleted) {
            Rectangle bg = new Rectangle(22, 22);
            bg.setFill(Color.web(color));
            bg.setArcWidth(4);
            bg.setArcHeight(4);
            Label check = new Label("✓");
            check.setTextFill(Color.WHITE);
            check.setFont(Font.font("Arial", FontWeight.BOLD, 11));
            cell.getChildren().addAll(bg, check);
        } else {
            Rectangle bg = new Rectangle(22, 22);
            bg.setFill(Color.web("#EEEEEE"));
            bg.setArcWidth(4);
            bg.setArcHeight(4);
            bg.setStroke(Color.web("#CCCCCC"));
            cell.getChildren().add(bg);
        }

        // Hover effect
        cell.setOnMouseEntered(e -> cell.setOpacity(0.75));
        cell.setOnMouseExited(e -> cell.setOpacity(1.0));

        return cell;
    }

    private VBox buildStatsHeaderPanel() {
        VBox panel = new VBox(0);
        panel.setStyle("-fx-background-color: #F8F9FA; -fx-border-color: #DEE2E6; -fx-border-width: 0 0 0 2;");

        // Header
        HBox header = new HBox(0);
        header.setStyle("-fx-background-color: #2C3E50;");
        String[] cols = {"Current\nStreak", "Best\nStreak", "Completed", "%Completed"};
        for (String col : cols) {
            Label lbl = new Label(col);
            lbl.setPrefWidth(70);
            lbl.setPrefHeight(42);
            lbl.setAlignment(Pos.CENTER);
            lbl.setFont(Font.font("Arial", FontWeight.BOLD, 9));
            lbl.setTextFill(Color.WHITE);
            lbl.setWrapText(true);
            header.getChildren().add(lbl);
        }

        // Add "Goal Progress" label above
        Label gpLabel = new Label("Goal Progress");
        gpLabel.setFont(Font.font("Arial", FontWeight.BOLD, 12));
        gpLabel.setTextFill(Color.WHITE);
        gpLabel.setMaxWidth(Double.MAX_VALUE);
        gpLabel.setAlignment(Pos.CENTER);
        gpLabel.setPadding(new Insets(6, 0, 2, 0));
        gpLabel.setStyle("-fx-background-color: #1A252F;");

        panel.getChildren().addAll(gpLabel, header);
        return panel;
    }

    private HBox buildGoalStatRow(int[] stats, boolean isEven) {
        // stats: [currentStreak, bestStreak, completed, pct]
        HBox row = new HBox(0);
        row.setStyle("-fx-background-color: " + (isEven ? "#FAFAFA" : "#F0F0EC") + ";");
        row.setPrefHeight(28);

        // Current Streak
        Label cs = new Label(String.valueOf(stats[0]));
        cs.setPrefWidth(70); cs.setPrefHeight(28); cs.setAlignment(Pos.CENTER);
        cs.setFont(Font.font("Arial", 11));
        cs.setTextFill(Color.web("#2C3E50"));

        // Best Streak
        Label bs = new Label(String.valueOf(stats[1]));
        bs.setPrefWidth(70); bs.setPrefHeight(28); bs.setAlignment(Pos.CENTER);
        bs.setFont(Font.font("Arial", 11));
        bs.setTextFill(Color.web("#2C3E50"));

        // Completed
        Label comp = new Label(String.valueOf(stats[2]));
        comp.setPrefWidth(70); comp.setPrefHeight(28); comp.setAlignment(Pos.CENTER);
        comp.setFont(Font.font("Arial", 11));
        comp.setTextFill(Color.web("#2C3E50"));

        // % Completed with bar
        int pct = stats[3];
        StackPane pctCell = new StackPane();
        pctCell.setPrefWidth(70);
        pctCell.setPrefHeight(28);
        pctCell.setPadding(new Insets(4));

        // Background bar
        Rectangle bgBar = new Rectangle(60, 16);
        bgBar.setFill(Color.web("#E8E8E8"));
        bgBar.setArcWidth(4); bgBar.setArcHeight(4);

        Rectangle fillBar = new Rectangle(Math.max(2, 60.0 * pct / 100), 16);
        String barColor = pct >= 75 ? "#27AE60" : pct >= 50 ? "#F39C12" : "#E74C3C";
        fillBar.setFill(Color.web(barColor));
        fillBar.setArcWidth(4); fillBar.setArcHeight(4);
        StackPane.setAlignment(fillBar, Pos.CENTER_LEFT);

        Label pctLbl = new Label(pct + "%");
        pctLbl.setFont(Font.font("Arial", FontWeight.BOLD, 9));
        pctLbl.setTextFill(Color.web("#2C3E50"));

        pctCell.getChildren().addAll(bgBar, fillBar, pctLbl);

        row.getChildren().addAll(cs, bs, comp, pctCell);
        return row;
    }
}
