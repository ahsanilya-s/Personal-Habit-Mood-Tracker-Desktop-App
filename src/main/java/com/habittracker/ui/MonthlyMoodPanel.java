package com.habittracker.ui;

import com.habittracker.dao.GoalDAO;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.Map;

public class MonthlyMoodPanel extends VBox {

    private final int year;
    private final int month;
    private final GoalDAO goalDAO = new GoalDAO();

    // Mood → emoji mapping
    public static final Map<String, String> MOOD_EMOJIS = Map.of(
        "Happy", "😊",
        "Relaxed", "😌",
        "Neutral", "😐",
        "Sad", "😢",
        "Stress", "😤"
    );

    public static final String[] MOOD_ORDER = {"Happy", "Relaxed", "Neutral", "Sad", "Stress"};

    public MonthlyMoodPanel(int year, int month) {
        this.year = year;
        this.month = month;
        build();
    }

    private void build() {
        setStyle("-fx-background-color: white; -fx-background-radius: 8; " +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 6, 0, 0, 2);");
        setPadding(new Insets(12));
        setSpacing(5);
        setMaxHeight(Double.MAX_VALUE);
        setMaxWidth(Double.MAX_VALUE);

        Label title = new Label("Monthly Mood");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 12));
        title.setTextFill(Color.web("#1a1a1a"));
        getChildren().add(title);

        Map<String, Integer> moodSummary = goalDAO.getMoodSummaryForMonth(year, month);

        for (String mood : MOOD_ORDER) {
            int count = moodSummary.getOrDefault(mood, 0);
            String emoji = MOOD_EMOJIS.getOrDefault(mood, "❓");

            HBox row = new HBox(8);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(2, 4, 2, 4));

            Label emojiLbl = new Label(emoji);
            emojiLbl.setFont(Font.font(16));

            Label moodLbl = new Label(mood);
            moodLbl.setFont(Font.font("Arial", 11));
            moodLbl.setTextFill(Color.web("#333333"));
            moodLbl.setPrefWidth(60);

            Label countLbl = new Label(String.valueOf(count));
            countLbl.setFont(Font.font("Arial", FontWeight.BOLD, 12));
            countLbl.setTextFill(Color.web("#1a1a1a"));

            // Small bar — capped so it never overflows the panel
            Region bar = new Region();
            bar.setPrefHeight(8);
            bar.setMinWidth(0);
            double maxBarW = 50.0;
            bar.setPrefWidth(Math.min(count * 5.0, maxBarW));
            bar.setMaxWidth(Math.min(count * 5.0, maxBarW));
            bar.setStyle("-fx-background-color: #F39C12; -fx-background-radius: 4;");

            row.getChildren().addAll(emojiLbl, moodLbl, countLbl, bar);
            getChildren().add(row);
        }

        // Decorative tree emojis (like original)
        Label trees = new Label("🌳🌲🌴🌵🎋");
        trees.setFont(Font.font(14));
        getChildren().add(trees);
    }
}
