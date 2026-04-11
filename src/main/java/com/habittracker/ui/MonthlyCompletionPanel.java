package com.habittracker.ui;

import com.habittracker.dao.GoalDAO;
import com.habittracker.model.Goal;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;

public class MonthlyCompletionPanel extends VBox {

    private final int year;
    private final int month;
    private final GoalDAO goalDAO = new GoalDAO();

    public MonthlyCompletionPanel(int year, int month) {
        this.year = year;
        this.month = month;
        build();
    }

    private void build() {
        setStyle("-fx-background-color: white; -fx-background-radius: 8; " +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 6, 0, 0, 2);");
        setPadding(new Insets(12));
        setAlignment(Pos.TOP_CENTER);
        setSpacing(6);
        setMaxHeight(Double.MAX_VALUE);
        setMaxWidth(Double.MAX_VALUE);

        Label title = new Label("Monthly Completion");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 12));
        title.setTextFill(Color.web("#1a1a1a"));

        // Calculate total completed vs total possible
        YearMonth ym = YearMonth.of(year, month);
        int daysInMonth = ym.lengthOfMonth();
        List<Goal> goals = goalDAO.getAllActiveGoals();
        int totalPossible = goals.size() * daysInMonth;

        Map<Integer, List<Integer>> completions = goalDAO.getCompletionsForMonth(year, month);
        int totalCompleted = 0;
        for (List<Integer> days : completions.values()) {
            totalCompleted += days.size();
        }

        double pct = totalPossible > 0 ? (double) totalCompleted / totalPossible * 100 : 0;

        // Completion number label
        Label numLabel = new Label(totalCompleted + "/" + totalPossible);
        numLabel.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        numLabel.setTextFill(Color.web("#1a1a1a"));
        numLabel.setStyle("-fx-background-color: #F8D7A0; -fx-padding: 4 10; -fx-background-radius: 4;");

        Canvas canvas = new Canvas(160, 120);
        drawDonut(canvas, pct);

        getChildren().addAll(title, numLabel, canvas);
    }

    private void drawDonut(Canvas canvas, double pct) {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        double cx = 80, cy = 60, outer = 50, inner = 30;

        // Background arc (grey)
        gc.setFill(Color.web("#ECF0F1"));
        gc.fillOval(cx - outer, cy - outer, outer * 2, outer * 2);

        // Colored arc
        double angle = 360.0 * pct / 100.0;
        gc.setFill(Color.web("#27AE60"));
        gc.fillArc(cx - outer, cy - outer, outer * 2, outer * 2, 90, -angle, javafx.scene.shape.ArcType.ROUND);

        // Remaining arc (pink/light)
        gc.setFill(Color.web("#F5C6CB"));
        gc.fillArc(cx - outer, cy - outer, outer * 2, outer * 2, 90 - angle, -(360 - angle), javafx.scene.shape.ArcType.ROUND);

        // Inner circle (white hole for donut)
        gc.setFill(Color.WHITE);
        gc.fillOval(cx - inner, cy - inner, inner * 2, inner * 2);

        // Percentage text
        gc.setFill(Color.web("#2C3E50"));
        gc.setFont(Font.font("Arial", FontWeight.BOLD, 12));
        String pctStr = String.format("%.1f%%", pct);
        gc.fillText(pctStr, cx - 20, cy + 5);
    }
}
