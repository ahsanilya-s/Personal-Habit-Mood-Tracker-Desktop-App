package com.habittracker.ui;

import com.habittracker.dao.GoalDAO;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;

public class DailyCompletionChart extends VBox {

    private final int year;
    private final int month;
    private final GoalDAO goalDAO = new GoalDAO();

    public DailyCompletionChart(int year, int month) {
        this.year = year;
        this.month = month;
        build();
    }

    private void build() {
        setStyle("-fx-background-color: white; -fx-background-radius: 8; " +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 6, 0, 0, 2);");
        setPadding(new Insets(10, 14, 10, 14));

        Label title = new Label("Daily Completion");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 13));
        title.setTextFill(Color.web("#1a1a1a"));

        // Calculate daily completion percentages
        YearMonth ym = YearMonth.of(year, month);
        int daysInMonth = ym.lengthOfMonth();
        int totalGoals = goalDAO.getTotalGoalCount();
        Map<Integer, List<Integer>> completions = goalDAO.getCompletionsForMonth(year, month);

        double[] percentages = new double[daysInMonth + 1];
        int[] completedCounts = new int[daysInMonth + 1];
        int[] notCompletedCounts = new int[daysInMonth + 1];

        for (int d = 1; d <= daysInMonth; d++) {
            int comp = 0;
            for (Map.Entry<Integer, List<Integer>> entry : completions.entrySet()) {
                if (entry.getValue().contains(d)) comp++;
            }
            completedCounts[d] = comp;
            notCompletedCounts[d] = totalGoals - comp;
            percentages[d] = totalGoals > 0 ? (double) comp / totalGoals * 100 : 0;
        }

        // Canvas width matches stats table: 95px header + 26px per day
        double canvasW = 95 + daysInMonth * 26.0;
        Canvas canvas = new Canvas(canvasW, 110);
        drawChart(canvas, percentages, completedCounts, daysInMonth);

        // Stats row below chart
        HBox statsRow = buildStatsRow(completedCounts, notCompletedCounts, daysInMonth);

        getChildren().addAll(title, canvas, statsRow);
    }

    private void drawChart(Canvas canvas, double[] percentages, int[] completedCounts, int daysInMonth) {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        double padLeft = 30, padRight = 10, padTop = 10, padBottom = 20;
        double chartW = w - padLeft - padRight;
        double chartH = h - padTop - padBottom;

        // Background
        gc.setFill(Color.web("#FAFAFA"));
        gc.fillRect(0, 0, w, h);

        // Grid lines
        gc.setStroke(Color.web("#E8E8E8"));
        gc.setLineWidth(0.8);
        for (int i = 0; i <= 4; i++) {
            double y = padTop + (chartH * i / 4);
            gc.strokeLine(padLeft, y, w - padRight, y);
            gc.setFill(Color.web("#AAAAAA"));
            gc.setFont(Font.font("Arial", 8));
            gc.fillText((100 - i * 25) + "%", 0, y + 4);
        }

        // Draw line and fill only if there is any data
        boolean hasData = false;
        for (int d = 1; d <= daysInMonth; d++) {
            if (percentages[d] > 0) { hasData = true; break; }
        }

        if (!hasData) return;

        double stepX = chartW / (daysInMonth - 1);

        // Fill area under curve
        gc.beginPath();
        for (int d = 1; d <= daysInMonth; d++) {
            double x = padLeft + (d - 1) * stepX;
            double y = padTop + chartH - (percentages[d] / 100.0 * chartH);
            if (d == 1) gc.moveTo(x, y);
            else gc.lineTo(x, y);
        }
        gc.lineTo(padLeft + (daysInMonth - 1) * stepX, padTop + chartH);
        gc.lineTo(padLeft, padTop + chartH);
        gc.closePath();

        LinearGradient gradient = new LinearGradient(0, 0, 0, 1, true, null,
            new Stop(0, Color.web("#E8A0A0", 0.6)),
            new Stop(1, Color.web("#E8A0A0", 0.05)));
        gc.setFill(gradient);
        gc.fill();

        // Draw line
        gc.setStroke(Color.web("#C0392B"));
        gc.setLineWidth(2.0);
        gc.beginPath();
        for (int d = 1; d <= daysInMonth; d++) {
            double x = padLeft + (d - 1) * stepX;
            double y = padTop + chartH - (percentages[d] / 100.0 * chartH);
            if (d == 1) gc.moveTo(x, y);
            else gc.lineTo(x, y);
        }
        gc.stroke();

        // Draw dots only for days with completions
        gc.setFill(Color.web("#C0392B"));
        for (int d = 1; d <= daysInMonth; d++) {
            if (percentages[d] > 0) {
                double x = padLeft + (d - 1) * stepX;
                double y = padTop + chartH - (percentages[d] / 100.0 * chartH);
                gc.fillOval(x - 3, y - 3, 6, 6);
            }
        }

        // Day numbers on X axis
        gc.setFill(Color.web("#888888"));
        gc.setFont(Font.font("Arial", 8));
        for (int d = 1; d <= daysInMonth; d += 2) {
            double x = padLeft + (d - 1) * stepX;
            gc.fillText(String.valueOf(d), x - 3, h - 4);
        }
    }

    private HBox buildStatsRow(int[] completed, int[] notCompleted, int daysInMonth) {
        HBox row = new HBox(0);
        row.setAlignment(Pos.CENTER);

        // Column headers
        Label compHeader = buildStatHeader("Completed");
        compHeader.setStyle("-fx-background-color: #2C3E50; -fx-text-fill: white;");
        Label notCompHeader = buildStatHeader("Not Completed");
        notCompHeader.setStyle("-fx-background-color: #2C3E50; -fx-text-fill: white;");
        Label pctHeader = buildStatHeader("% Completed");
        pctHeader.setStyle("-fx-background-color: #2C3E50; -fx-text-fill: white;");

        HBox compRow = new HBox(0);
        HBox notCompRow = new HBox(0);
        HBox pctRow = new HBox(0);

        for (int d = 1; d <= daysInMonth; d++) {
            compRow.getChildren().add(buildStatCell(String.valueOf(completed[d]), "#F5F5F5"));
            notCompRow.getChildren().add(buildStatCell(String.valueOf(notCompleted[d]), "#FFF5F5"));
            int pct = goalDAO.getTotalGoalCount() > 0 ?
                (int) (completed[d] * 100.0 / goalDAO.getTotalGoalCount()) : 0;
            String color = pct >= 75 ? "#E8F5E9" : pct >= 50 ? "#FFF8E1" : "#FFEBEE";
            pctRow.getChildren().add(buildStatCell(pct + "%", color));
        }

        VBox statsVBox = new VBox(0);
        HBox h1 = new HBox(0);
        h1.getChildren().add(buildStatHeader("Completed"));
        h1.getChildren().addAll(getStatCells(completed, daysInMonth, "#F5F5F5"));

        HBox h2 = new HBox(0);
        h2.getChildren().add(buildStatHeader("Not Completed"));
        h2.getChildren().addAll(getStatCells(notCompleted, daysInMonth, "#FFF5F5"));

        HBox h3 = new HBox(0);
        h3.getChildren().add(buildStatHeader("% Completed"));
        int totalGoals = goalDAO.getTotalGoalCount();
        for (int d = 1; d <= daysInMonth; d++) {
            int pct = totalGoals > 0 ? (int)(completed[d] * 100.0 / totalGoals) : 0;
            String c = pct >= 50 ? "#E8F5E9" : "#FFEBEE";
            h3.getChildren().add(buildStatCell(pct + "%", c));
        }

        statsVBox.getChildren().addAll(h1, h2, h3);
        row.getChildren().add(statsVBox);
        return row;
    }

    private List<Label> getStatCells(int[] data, int days, String bgColor) {
        List<Label> cells = new java.util.ArrayList<>();
        for (int d = 1; d <= days; d++) {
            cells.add(buildStatCell(String.valueOf(data[d]), bgColor));
        }
        return cells;
    }

    private Label buildStatHeader(String text) {
        Label lbl = new Label(text);
        lbl.setPrefWidth(95);
        lbl.setPrefHeight(18);
        lbl.setPadding(new Insets(0, 4, 0, 4));
        lbl.setFont(Font.font("Arial", FontWeight.BOLD, 9));
        lbl.setTextFill(Color.WHITE);
        lbl.setStyle("-fx-background-color: #2C3E50;");
        return lbl;
    }

    private Label buildStatCell(String text, String bgColor) {
        Label lbl = new Label(text);
        lbl.setPrefWidth(26);
        lbl.setPrefHeight(18);
        lbl.setAlignment(Pos.CENTER);
        lbl.setFont(Font.font("Arial", 9));
        lbl.setTextFill(Color.web("#1a1a1a"));
        lbl.setStyle("-fx-background-color: " + bgColor + "; -fx-border-color: #EEEEEE; -fx-border-width: 0 1 0 0;");
        return lbl;
    }
}
